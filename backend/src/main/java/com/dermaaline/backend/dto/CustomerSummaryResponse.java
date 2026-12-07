package com.dermaaline.backend.dto;

import com.dermaaline.backend.entity.Customer;
import java.time.LocalDateTime;

public class CustomerSummaryResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String notes;
    private LocalDateTime createdAt;
    private Long treatmentCount;

    public static CustomerSummaryResponse fromEntity(Customer c, Long treatmentCount) {
        if (c == null) {
            return null;
        }
        CustomerSummaryResponse dto = new CustomerSummaryResponse();
        dto.id = c.getId();
        dto.fullName = c.getFullName();
        dto.email = c.getEmail();
        dto.phone = c.getPhone();
        dto.notes = c.getNotes();
        dto.createdAt = c.getCreatedAt();
        dto.treatmentCount = treatmentCount;
        return dto;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getNotes() { return notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getTreatmentCount() { return treatmentCount; }
}
