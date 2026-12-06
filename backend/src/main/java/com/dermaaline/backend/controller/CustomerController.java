package com.dermaaline.backend.controller;

import com.dermaaline.backend.entity.Customer;
import com.dermaaline.backend.repository.CustomerRepository;
import com.dermaaline.backend.repository.TreatmentRecordRepository;
import com.dermaaline.backend.security.SecuritySanitizer;
import com.dermaaline.backend.service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping({"/api/admin/clients", "/api/customers"})
@PreAuthorize("hasAnyRole('STAFF', 'SUPER_ADMIN', 'ADMIN')")
public class CustomerController {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TreatmentRecordRepository treatmentRecordRepository;

    @Autowired(required = false)
    private AuditLogService auditLogService;

    private String getActorEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getName() != null) ? auth.getName() : "system";
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllCustomers(@RequestParam(required = false) String search) {
        List<Customer> list = customerRepository.findAll();
        if (search != null && !search.trim().isEmpty()) {
            String q = search.trim().toLowerCase();
            list = list.stream()
                    .filter(c -> (c.getFullName() != null && c.getFullName().toLowerCase().contains(q)) ||
                                 (c.getEmail() != null && c.getEmail().toLowerCase().contains(q)) ||
                                 (c.getPhone() != null && c.getPhone().contains(q)))
                    .toList();
        }

        List<Map<String, Object>> response = new ArrayList<>();
        for (Customer c : list) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("fullName", c.getFullName());
            map.put("email", c.getEmail());
            map.put("phone", c.getPhone());
            map.put("notes", c.getNotes());
            map.put("createdAt", c.getCreatedAt());

            long count = 0;
            if (c.getEmail() != null && !c.getEmail().trim().isEmpty()) {
                try {
                    count = treatmentRecordRepository.findByCustomerEmailIgnoreCaseOrderByTreatmentDateDesc(c.getEmail().trim()).size();
                } catch (Exception ignored) {}
            }
            map.put("treatmentCount", count);
            response.add(map);
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getCustomerById(@PathVariable Long id) {
        Optional<Customer> customerOpt = customerRepository.findById(id);
        if (customerOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Customer not found"));
        }
        Customer c = customerOpt.get();
        Map<String, Object> customerDto = new HashMap<>();
        customerDto.put("id", c.getId());
        customerDto.put("fullName", c.getFullName());
        customerDto.put("email", c.getEmail());
        customerDto.put("phone", c.getPhone());
        customerDto.put("notes", c.getNotes());
        customerDto.put("createdAt", c.getCreatedAt());

        Map<String, Object> res = new HashMap<>();
        res.put("customer", customerDto);
        res.put("treatments", c.getEmail() != null
                ? treatmentRecordRepository.findByCustomerEmailIgnoreCaseOrderByTreatmentDateDesc(c.getEmail().trim())
                : Collections.emptyList());
        return ResponseEntity.ok(res);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCustomer(@PathVariable Long id, @RequestBody Customer details) {
        if (details == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Request body cannot be empty."));
        }
        Optional<Customer> opt = customerRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Customer not found"));
        }
        Customer c = opt.get();
        if (details.getFullName() != null) {
            String cleanName = SecuritySanitizer.sanitizeText(details.getFullName(), 100);
            if (cleanName == null || cleanName.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Customer name cannot be blank."));
            }
            c.setFullName(cleanName);
        }
        if (details.getPhone() != null) {
            if (details.getPhone().trim().isEmpty()) {
                c.setPhone("");
            } else {
                String cleanPhone = SecuritySanitizer.sanitizePhone(details.getPhone());
                if (cleanPhone == null) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid phone number format."));
                }
                c.setPhone(cleanPhone);
            }
        }
        if (details.getNotes() != null) {
            c.setNotes(SecuritySanitizer.sanitizeText(details.getNotes(), 2000));
        }

        customerRepository.save(c);
        if (auditLogService != null) {
            auditLogService.record("CUSTOMER_UPDATED", getActorEmail(), "STAFF_OR_ADMIN", "CUSTOMER", id.toString(), "Updated CRM profile for " + c.getEmail());
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Customer profile updated successfully"));
    }

    /**
     * Delete Individual Client from CRM: DELETE /api/admin/clients/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> deleteCustomer(@PathVariable Long id) {
        Optional<Customer> opt = customerRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Client profile not found."));
        }
        Customer c = opt.get();
        String email = c.getEmail();
        customerRepository.delete(c);
        if (auditLogService != null) {
            auditLogService.record("CUSTOMER_DELETED", getActorEmail(), "ADMIN", "CUSTOMER", id.toString(), "Deleted CRM profile: " + (email != null ? email : id));
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Client profile deleted from CRM successfully.", "email", email != null ? email : ""));
    }

    /**
     * Delete All Client CRM Data: DELETE /api/admin/clients
     */
    @DeleteMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<?> deleteAllCustomers(@RequestParam(value = "confirm", required = false) String confirm) {
        if (!"DELETE_ALL_CLIENTS".equals(confirm)) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Explicit confirmation token is required to delete all client profiles."
            ));
        }
        customerRepository.deleteAll();
        if (auditLogService != null) {
            auditLogService.record("CUSTOMER_ALL_DELETED", getActorEmail(), "ADMIN", "CUSTOMER", "ALL", "Purged all CRM customer profiles");
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "All client CRM profiles have been deleted successfully."));
    }
}
