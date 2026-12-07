package com.dermaaline.backend.dto;

import com.dermaaline.backend.entity.ContactMessage;
import com.dermaaline.backend.entity.ContactStatus;
import java.time.LocalDateTime;

public class ContactMessageResponse {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String message;
    private ContactStatus status;
    private LocalDateTime createdAt;

    public static ContactMessageResponse fromEntity(ContactMessage m) {
        if (m == null) {
            return null;
        }
        ContactMessageResponse dto = new ContactMessageResponse();
        dto.id = m.getId();
        dto.name = m.getName();
        dto.email = m.getEmail();
        dto.phone = m.getPhone();
        dto.message = m.getMessage();
        dto.status = m.getStatus();
        dto.createdAt = m.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getMessage() { return message; }
    public ContactStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
