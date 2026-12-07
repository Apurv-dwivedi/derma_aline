package com.dermaaline.backend.controller;

import com.dermaaline.backend.entity.Appointment;
import com.dermaaline.backend.repository.AppointmentRepository;
import com.dermaaline.backend.service.AppointmentBookingService;
import com.dermaaline.backend.service.AppointmentBookingService.BookingConflictException;
import com.dermaaline.backend.service.AppointmentBookingService.BookingValidationException;
import com.dermaaline.backend.service.OtpService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class AppointmentControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private AppointmentBookingService appointmentBookingService;

    @Mock
    private OtpService otpService;

    @InjectMocks
    private AppointmentController appointmentController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(appointmentController).build();
    }

    @Test
    void testGetAllAppointments() throws Exception {
        Appointment apt = new Appointment();
        apt.setId(10L);
        apt.setCustomerName("Alice Smith");
        apt.setTreatmentName("HydraFacial");
        apt.setStatus("PENDING");

        when(appointmentRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(apt)));

        mockMvc.perform(get("/api/appointments?page=0&size=500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").value("Alice Smith"))
                .andExpect(jsonPath("$[0].treatmentName").value("HydraFacial"));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(appointmentRepository).findAll(pageableCaptor.capture());
        assertEquals(100, pageableCaptor.getValue().getPageSize(), "Oversized page request must clamp to MAX_PAGE_SIZE=100");
    }

    @Test
    void testRequestGuestBookingOtp() throws Exception {
        when(otpService.generateAndSendGuestBookingOtp("bob@example.com", "Bob Jones")).thenReturn(true);

        mockMvc.perform(post("/api/appointments/request-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "patientName", "Bob Jones",
                        "email", "bob@example.com"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.emailSent").value(true));
    }

    @Test
    void testGuestCreateAppointmentRequiresOtp() throws Exception {
        LocalDateTime futureSlot = LocalDateTime.now().plusDays(2).withHour(11).withMinute(0).withSecond(0).withNano(0);
        Map<String, Object> payload = Map.of(
                "customerName", "Bob Jones",
                "customerEmail", "bob@example.com",
                "customerPhone", "9876543210",
                "treatmentName", "Chemical Peel",
                "appointmentDate", futureSlot.toLocalDate().toString(),
                "appointmentTime", "11:00 AM"
        );

        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.requiresOtp").value(true));

        verify(appointmentBookingService, never()).createBooking(any(), any(), any(), any(), any(), any(), any(), anyBoolean());
    }

    @Test
    void testCreateAppointment() throws Exception {
        LocalDateTime futureSlot = LocalDateTime.now().plusDays(2).withHour(11).withMinute(0).withSecond(0).withNano(0);
        Map<String, Object> payload = Map.of(
                "customerName", "Bob Jones",
                "customerEmail", "bob@example.com",
                "customerPhone", "9876543210",
                "treatmentName", "Chemical Peel",
                "appointmentDate", futureSlot.toLocalDate().toString(),
                "appointmentTime", "11:00 AM",
                "otp", "123456"
        );

        Appointment saved = new Appointment();
        saved.setId(101L);
        saved.setCustomerName("Bob Jones");

        when(otpService.verifyOtpForPurpose("bob@example.com", "123456", OtpService.PURPOSE_GUEST_BOOKING))
                .thenReturn(true);
        when(appointmentBookingService.createBooking(
                any(), any(), any(), any(), any(), any(), any(), eq(true)))
                .thenReturn(saved);

        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.appointmentId").value(101));
    }

    @Test
    void testCreateAppointmentRejectsPastOrInvalidInput() throws Exception {
        when(otpService.verifyOtpForPurpose("bob@example.com", "123456", OtpService.PURPOSE_GUEST_BOOKING))
                .thenReturn(true);
        when(appointmentBookingService.createBooking(
                any(), any(), any(), any(), any(), any(), any(), eq(true)))
                .thenThrow(new BookingValidationException("Appointments must be scheduled for a future date and time."));

        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "patientName", "Bob",
                        "email", "bob@example.com",
                        "phone", "9876543210",
                        "treatmentName", "Chemical Peel",
                        "appointmentDate", "2020-01-01",
                        "appointmentTime", "10:00 AM",
                        "otp", "123456"
                ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testCreateAppointmentReturnsConflictOnSlotCollision() throws Exception {
        when(otpService.verifyOtpForPurpose("bob@example.com", "123456", OtpService.PURPOSE_GUEST_BOOKING))
                .thenReturn(true);
        when(appointmentBookingService.createBooking(
                any(), any(), any(), any(), any(), any(), any(), eq(true)))
                .thenThrow(new BookingConflictException("This time slot is fully booked. Please select another available time."));

        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "patientName", "Bob",
                        "email", "bob@example.com",
                        "phone", "9876543210",
                        "treatmentName", "Chemical Peel",
                        "appointmentDate", "2027-01-15",
                        "appointmentTime", "10:00 AM",
                        "otp", "123456"
                ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testUpdateAppointmentStatus() throws Exception {
        Appointment updated = new Appointment();
        updated.setId(5L);
        updated.setStatus("CONFIRMED");

        when(appointmentBookingService.transitionStatus(5L, "CONFIRMED", "Derma Aline Specialist")).thenReturn(updated);

        mockMvc.perform(patch("/api/appointments/5/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "CONFIRMED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void testUpdateAppointmentStatusRejectsInvalidTransition() throws Exception {
        when(appointmentBookingService.transitionStatus(5L, "PENDING", "Derma Aline Specialist"))
                .thenThrow(new BookingConflictException("Cannot transition appointment from COMPLETED to PENDING."));

        mockMvc.perform(patch("/api/appointments/5/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "PENDING"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testCreateAppointmentRejectsFilledBotHoneypot() throws Exception {
        mockMvc.perform(post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "patientName", "Bot",
                        "email", "bot@example.com",
                        "phone", "9876543210",
                        "treatmentName", "HydraFacial",
                        "appointmentDate", "2027-01-15",
                        "appointmentTime", "10:00 AM",
                        "website", "https://spam.example.com"
                ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verify(appointmentBookingService, never()).createBooking(any(), any(), any(), any(), any(), any(), any(), anyBoolean());
    }
}
