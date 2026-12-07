package com.dermaaline.backend.dto;

import com.dermaaline.backend.entity.Appointment;
import java.time.LocalDateTime;

public class AppointmentResponse {
    private Long id;
    private String customerName;
    private String patientName;
    private String customerEmail;
    private String customerPhone;
    private String treatmentName;
    private LocalDateTime appointmentDate;
    private String appointmentTime;
    private String notes;
    private String status;
    private LocalDateTime createdAt;

    public static AppointmentResponse fromEntity(Appointment a) {
        if (a == null) {
            return null;
        }
        AppointmentResponse dto = new AppointmentResponse();
        dto.id = a.getId();
        dto.customerName = a.getCustomerName();
        dto.patientName = a.getPatientName();
        dto.customerEmail = a.getCustomerEmail();
        dto.customerPhone = a.getCustomerPhone();
        dto.treatmentName = a.getTreatmentName();
        dto.appointmentDate = a.getAppointmentDate();
        dto.appointmentTime = a.getAppointmentTime();
        dto.notes = a.getNotes();
        dto.status = a.getStatus();
        dto.createdAt = a.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getPatientName() { return patientName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public String getTreatmentName() { return treatmentName; }
    public LocalDateTime getAppointmentDate() { return appointmentDate; }
    public String getAppointmentTime() { return appointmentTime; }
    public String getNotes() { return notes; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
