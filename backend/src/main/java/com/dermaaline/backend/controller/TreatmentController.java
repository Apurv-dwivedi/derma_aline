package com.dermaaline.backend.controller;

import com.dermaaline.backend.dto.TreatmentRequest;
import com.dermaaline.backend.entity.Treatment;
import com.dermaaline.backend.repository.TreatmentRepository;
import com.dermaaline.backend.security.SecuritySanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/treatments")
public class TreatmentController {

    private static final Logger logger = LoggerFactory.getLogger(TreatmentController.class);

    @Autowired
    private TreatmentRepository treatmentRepository;

    @Autowired
    private com.dermaaline.backend.service.AuditLogService auditLogService;

    private String getActorEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getName() != null) ? auth.getName() : "admin";
    }

    @GetMapping
    public ResponseEntity<List<Treatment>> getAllTreatments() {
        return ResponseEntity.ok()
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .body(treatmentRepository.findAll());
    }

    @GetMapping("/active")
    public ResponseEntity<List<Treatment>> getActiveTreatments() {
        return ResponseEntity.ok()
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .body(treatmentRepository.findByActiveTrue());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> createTreatment(@RequestBody(required = false) TreatmentRequest treatment) {
        if (treatment == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Treatment payload is required."));
        }
        String name = SecuritySanitizer.sanitizeText(treatment.getName(), 150);
        if (name == null || name.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Treatment name is required."));
        }
        String category = SecuritySanitizer.sanitizeText(treatment.getCategory(), 100);
        String description = SecuritySanitizer.sanitizeText(treatment.getDescription(), 2000);
        Double price = treatment.getPrice();
        if (price != null && (Double.isNaN(price) || Double.isInfinite(price) || price < 0)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Price must be a non-negative number."));
        }
        String imageUrl = treatment.getImageUrl() != null ? SecuritySanitizer.sanitizeImageUrl(treatment.getImageUrl(), 200000) : null;
        if (treatment.getImageUrl() != null && !treatment.getImageUrl().trim().isEmpty() && imageUrl == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid image URL format."));
        }
        Integer durationObj = treatment.getDurationMinutes();
        int duration = durationObj != null ? durationObj : 45;
        if (duration < 5 || duration > 480) {
            duration = 45;
        }
        try {
            Optional<Treatment> existingOpt = treatmentRepository.findByNameIgnoreCase(name);
            Treatment target = existingOpt.orElseGet(Treatment::new);
            boolean isNew = existingOpt.isEmpty();

            target.setName(name);
            target.setCategory(category != null && !category.isEmpty() ? category : (target.getCategory() != null ? target.getCategory() : "Clinical Treatment"));
            if (description != null) {
                target.setDescription(description);
            }
            if (price != null || isNew) {
                target.setPrice(price);
            }
            target.setDurationMinutes(duration);
            target.setActive(treatment.isActive());
            if (imageUrl != null) {
                target.setImageUrl(imageUrl);
            }
            Treatment saved = treatmentRepository.save(target);
            if (auditLogService != null) {
                auditLogService.record(
                    isNew ? "TREATMENT_CREATED" : "TREATMENT_UPDATED",
                    getActorEmail(),
                    "ADMIN",
                    "TREATMENT",
                    saved.getId() != null ? saved.getId().toString() : "N/A",
                    (isNew ? "Created" : "Updated") + " treatment section entry: " + saved.getName() + " (active=" + saved.isActive() + ")"
                );
            }
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", isNew ? "Treatment created successfully" : "Treatment updated successfully",
                "id", saved.getId(),
                "active", saved.isActive()
            ));
        } catch (Exception e) {
            logger.error("Failed to create treatment", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Failed to create treatment."));
        }
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> updateTreatmentStatus(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> payload) {
        if (payload == null || !payload.containsKey("active")) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Active status boolean is required."));
        }
        Object activeObj = payload.get("active");
        boolean active = activeObj instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(activeObj));
        Optional<Treatment> opt = treatmentRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Treatment not found"));
        }
        Treatment t = opt.get();
        t.setActive(active);
        Treatment saved = treatmentRepository.save(t);
        if (auditLogService != null) {
            auditLogService.record("TREATMENT_STATUS_UPDATED", getActorEmail(), "ADMIN", "TREATMENT", id.toString(),
                    "Set treatment '" + saved.getName() + "' active=" + saved.isActive());
        }
        return ResponseEntity.ok(Map.of(
            "success", true,
            "message", "Treatment status updated successfully",
            "id", saved.getId(),
            "active", saved.isActive()
        ));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> updateTreatment(@PathVariable Long id, @RequestBody(required = false) TreatmentRequest details) {
        if (details == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Treatment details are required."));
        }
        Optional<Treatment> opt = treatmentRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Treatment not found"));
        }
        String name = SecuritySanitizer.sanitizeText(details.getName(), 150);
        if (name == null || name.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Treatment name is required."));
        }
        Double price = details.getPrice();
        if (price != null && (Double.isNaN(price) || Double.isInfinite(price) || price < 0)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Price must be a non-negative number."));
        }
        Treatment t = opt.get();
        t.setName(name);
        t.setCategory(SecuritySanitizer.sanitizeText(details.getCategory(), 100));
        t.setDescription(SecuritySanitizer.sanitizeText(details.getDescription(), 2000));
        t.setPrice(price);
        Integer duration = details.getDurationMinutes();
        t.setDurationMinutes((duration != null && duration >= 5 && duration <= 480) ? duration : t.getDurationMinutes());
        t.setActive(details.isActive());
        if (details.getImageUrl() != null) {
            String safeImg = SecuritySanitizer.sanitizeImageUrl(details.getImageUrl(), 200000);
            if (safeImg == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid image URL format."));
            }
            t.setImageUrl(safeImg);
        }

        treatmentRepository.save(t);
        if (auditLogService != null) {
            auditLogService.record("TREATMENT_UPDATED", getActorEmail(), "ADMIN", "TREATMENT", id.toString(), "Updated treatment details for: " + t.getName());
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Treatment updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> deleteTreatment(@PathVariable Long id) {
        if (!treatmentRepository.existsById(id)) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Treatment not found"));
        }
        treatmentRepository.deleteById(id);
        if (auditLogService != null) {
            auditLogService.record("TREATMENT_DELETED", getActorEmail(), "ADMIN", "TREATMENT", id.toString(), "Deleted treatment ID: " + id);
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Treatment deleted successfully"));
    }
}