package com.dermaaline.backend.controller;

import com.dermaaline.backend.dto.ContactMessageResponse;
import com.dermaaline.backend.dto.PaginationUtils;
import com.dermaaline.backend.entity.ContactMessage;
import com.dermaaline.backend.repository.ContactRepository;
import com.dermaaline.backend.security.SecuritySanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    @Autowired
    private ContactRepository contactRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF', 'SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> getAllContactMessages(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "false") boolean paged) {
        Pageable pageable = PaginationUtils.createPageable(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ContactMessage> msgPage = contactRepository.findAllByOrderByCreatedAtDesc(pageable);
        List<ContactMessageResponse> dtos = msgPage != null
                ? msgPage.getContent().stream().map(ContactMessageResponse::fromEntity).toList()
                : Collections.emptyList();
        return PaginationUtils.toResponse(msgPage, dtos, paged);
    }

    @PostMapping
    public ResponseEntity<?> submitContactMessage(@RequestBody Map<String, Object> payload) {
        try {
            if (payload == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Request body cannot be empty."));
            }
            Object honeypotObj = payload.getOrDefault("website", payload.get("honeypot"));
            if (honeypotObj != null && !honeypotObj.toString().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Unable to process automated submission."));
            }

            String rawName = payload.get("name") != null ? payload.get("name").toString() : null;
            String rawEmail = payload.get("email") != null ? payload.get("email").toString() : null;
            String rawPhone = payload.get("phone") != null ? payload.get("phone").toString() : null;
            String rawMessage = payload.get("message") != null ? payload.get("message").toString() : null;

            // Input Sanitization & Validation to prevent Stored XSS and injection
            String sanitizedName = SecuritySanitizer.sanitizeText(rawName, 100);
            String sanitizedEmail = SecuritySanitizer.sanitizeEmail(rawEmail);
            String sanitizedPhone = SecuritySanitizer.sanitizePhone(rawPhone);
            String sanitizedMessage = SecuritySanitizer.sanitizeText(rawMessage, 2000);

            if (sanitizedName == null || sanitizedName.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "A valid name is required."));
            }
            if (sanitizedEmail == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "A valid email address is required."));
            }
            if (sanitizedPhone == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "A valid phone number is required."));
            }
            if (sanitizedMessage == null || sanitizedMessage.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Message content cannot be blank."));
            }

            ContactMessage cleanEntity = new ContactMessage();
            cleanEntity.setName(sanitizedName);
            cleanEntity.setEmail(sanitizedEmail);
            cleanEntity.setPhone(sanitizedPhone);
            cleanEntity.setMessage(sanitizedMessage);
            cleanEntity.setStatus(com.dermaaline.backend.entity.ContactStatus.UNREAD);

            contactRepository.save(cleanEntity);
            return ResponseEntity.ok(Map.of("success", true, "message", "Message received successfully!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to submit message."));
        }
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('STAFF', 'SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> updateContactStatus(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        return contactRepository.findById(id).map(msg -> {
            String statusStr = payload != null ? payload.get("status") : null;
            if (statusStr != null) {
                try {
                    msg.setStatus(com.dermaaline.backend.entity.ContactStatus.valueOf(statusStr.trim().toUpperCase()));
                    contactRepository.save(msg);
                    return ResponseEntity.ok(Map.of("success", true, "message", "Message status updated successfully"));
                } catch (IllegalArgumentException e) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid status value"));
                }
            }
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Status is required"));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Message not found")));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> deleteContactMessage(@PathVariable Long id) {
        return contactRepository.findById(id).map(msg -> {
            contactRepository.delete(msg);
            return ResponseEntity.ok(Map.of("success", true, "message", "Message deleted successfully"));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Message not found")));
    }
}
