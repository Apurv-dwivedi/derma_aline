package com.dermaaline.backend.controller;

import com.dermaaline.backend.entity.Treatment;
import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.TreatmentRepository;
import com.dermaaline.backend.repository.UserRepository;
import com.dermaaline.backend.security.JwtTokenProvider;
import derma_aline.BackendApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class TreatmentPersistenceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TreatmentRepository treatmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setUp() {
        treatmentRepository.deleteAll();
        User admin = userRepository.findByEmail("owner.test@dermaaline.com").orElseGet(() -> {
            User u = new User();
            u.setEmail("owner.test@dermaaline.com");
            u.setFullName("Clinic Owner");
            u.setPassword(passwordEncoder.encode("OwnerSecret#2026"));
            u.setRole(User.Role.SUPER_ADMIN);
            u.setStatus(User.AccountStatus.ACTIVE);
            return userRepository.save(u);
        });
        adminToken = jwtTokenProvider.generateToken(
                new UsernamePasswordAuthenticationToken(admin.getEmail(), null, Collections.emptyList()),
                admin.getTokenVersion()
        );
    }

    @Test
    void testDeactivateMasterTreatmentPersistsAndUpdatesEndToEnd() throws Exception {
        String payload = """
            {
              "name": "Hair GFC + PRP",
              "category": "Hair & Scalp Treatments",
              "description": "Synergistic autologous growth factor concentrate (GFC) combined with platelet-rich plasma therapy.",
              "price": 7000,
              "durationMinutes": 45,
              "active": false,
              "imageUrl": "/Hair_GFC_PRP_treatment.webp"
            }
            """;

        mockMvc.perform(post("/api/treatments")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.active").value(false));

        Treatment saved = treatmentRepository.findByNameIgnoreCase("Hair GFC + PRP").orElseThrow();
        assertFalse(saved.isActive());

        mockMvc.perform(get("/api/treatments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Hair GFC + PRP"))
                .andExpect(jsonPath("$[0].active").value(false));

        mockMvc.perform(patch("/api/treatments/" + saved.getId() + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        assertTrue(treatmentRepository.findByNameIgnoreCase("Hair GFC + PRP").orElseThrow().isActive());
    }
}
