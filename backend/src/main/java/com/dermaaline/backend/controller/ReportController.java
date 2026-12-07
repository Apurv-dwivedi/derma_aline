package com.dermaaline.backend.controller;

import com.dermaaline.backend.entity.ContactStatus;
import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.ContactRepository;
import com.dermaaline.backend.repository.CustomerRepository;
import com.dermaaline.backend.repository.TreatmentRecordRepository;
import com.dermaaline.backend.repository.TreatmentRepository;
import com.dermaaline.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TreatmentRepository treatmentRepository;

    @Autowired
    private TreatmentRecordRepository treatmentRecordRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Operational Clinic Analytics (Excludes all financial/revenue records per clinic specifications)
     */
    @GetMapping("/overview")
    public ResponseEntity<?> getOverviewReports() {
        try {
            long totalCustomers = customerRepository.count();
            long totalTreatmentsRecorded = treatmentRecordRepository.count();
            long totalActiveServices = treatmentRepository.count();
            long totalStaff = userRepository.countByRole(User.Role.STAFF);

            Map<String, Long> treatmentCounts = new HashMap<>();
            List<Object[]> groupedRows = treatmentRecordRepository.countGroupedByTreatmentName();
            if (groupedRows != null) {
                for (Object[] row : groupedRows) {
                    if (row != null && row.length >= 2) {
                        String tName = (row[0] != null && !row[0].toString().trim().isEmpty())
                                ? row[0].toString().trim()
                                : "General Consultation";
                        long count = row[1] instanceof Number n ? n.longValue() : 0L;
                        treatmentCounts.put(tName, treatmentCounts.getOrDefault(tName, 0L) + count);
                    }
                }
            }

            long totalEnquiries = contactRepository.count();
            long unreadEnquiries = contactRepository.countByStatus(ContactStatus.UNREAD);
            long resolvedEnquiries = contactRepository.countByStatusIn(List.of(ContactStatus.RESOLVED, ContactStatus.READ));

            Map<String, Object> report = new HashMap<>();
            report.put("success", true);
            report.put("totalCustomers", totalCustomers);
            report.put("totalTreatmentsRecorded", totalTreatmentsRecorded);
            report.put("totalActiveServices", totalActiveServices);
            report.put("totalStaff", totalStaff);
            report.put("treatmentCounts", treatmentCounts);
            report.put("totalEnquiries", totalEnquiries);
            report.put("unreadEnquiries", unreadEnquiries);
            report.put("resolvedEnquiries", resolvedEnquiries);

            return ResponseEntity.ok(report);
        } catch (Exception e) {
            logger.error("Failed to compile operational report", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Failed to compile operational report."));
        }
    }
}
