package com.dermaaline.backend.controller;

import com.dermaaline.backend.entity.StaffInvitation;
import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.EmailVerificationOtpRepository;
import com.dermaaline.backend.repository.StaffInvitationRepository;
import com.dermaaline.backend.repository.UserRepository;
import com.dermaaline.backend.security.SecuritySanitizer;
import com.dermaaline.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/staff")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class StaffManagementController {

    private static final Logger logger = LoggerFactory.getLogger(StaffManagementController.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String TEMP_UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String TEMP_LOWER = "abcdefghjkmnpqrstuvwxyz";
    private static final String TEMP_DIGITS = "23456789";
    private static final String TEMP_SYMBOLS = "@#$%!";
    private static final String TEMP_ALL = TEMP_UPPER + TEMP_LOWER + TEMP_DIGITS + TEMP_SYMBOLS;

    private String getActorEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getName() != null) ? auth.getName() : "admin";
    }

    @Autowired
    private StaffInvitationRepository staffInvitationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired(required = false)
    private EmailVerificationOtpRepository emailVerificationOtpRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private com.dermaaline.backend.service.AuditLogService auditLogService;

    @Value("${app.frontend.url:https://derma-aline.vercel.app}")
    private String frontendUrl;

    @GetMapping("/invitations")
    public ResponseEntity<List<StaffInvitation>> getAllInvitations() {
        return ResponseEntity.ok(staffInvitationRepository.findAll());
    }

    @GetMapping("/members")
    public ResponseEntity<?> getAllStaffMembers() {
        List<Map<String, Object>> staffList = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.STAFF)
                .map(u -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", u.getId());
                    map.put("fullName", u.getFullName());
                    map.put("email", u.getEmail());
                    map.put("phone", u.getPhone());
                    map.put("role", u.getRole().name());
                    map.put("status", u.getStatus() != null ? u.getStatus().name() : "PENDING_VERIFICATION");
                    map.put("createdAt", u.getCreatedAt());
                    return map;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(staffList);
    }

    @PostMapping("/invitations")
    @Transactional
    public ResponseEntity<?> sendStaffInvitation(@RequestBody Map<String, String> payload) {
        if (payload == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Request payload is required."));
        }
        try {
            String cleanEmail = SecuritySanitizer.sanitizeEmail(payload.get("email"));
            String fullName = SecuritySanitizer.sanitizeText(payload.get("fullName"), 100);
            String designation = SecuritySanitizer.sanitizeText(payload.get("designation"), 100);
            String phone = SecuritySanitizer.sanitizePhone(payload.get("phone"));

            if (cleanEmail == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "A valid staff email is required."));
            }

            Optional<User> existingOpt = userRepository.findByEmail(cleanEmail);
            if (existingOpt.isPresent()) {
                User existing = existingOpt.get();
                if (existing.getRole() == User.Role.SUPER_ADMIN || existing.getRole() == User.Role.ADMIN) {
                    return ResponseEntity.status(403).body(Map.of("success", false, "message", "Cannot modify administrator privileges through staff onboarding."));
                }
                if (existing.getRole() == User.Role.STAFF && existing.getStatus() == User.AccountStatus.ACTIVE) {
                    return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "This staff account is already active. Use Send Temp Password in the team table below if they need a new temporary password."
                    ));
                }
            }

            // Generate a strong single-purpose temporary password via SecureRandom so staff can sign in right away
            String temporaryPassword = generateTemporaryPassword();

            User staffUser = existingOpt.orElseGet(User::new);
            staffUser.setEmail(cleanEmail);
            staffUser.setFullName(fullName != null && !fullName.isEmpty() ? fullName : "Clinic Staff");
            staffUser.setPhone(phone != null && !phone.isEmpty() ? phone : staffUser.getPhone());
            staffUser.setRole(User.Role.STAFF);
            staffUser.setStatus(User.AccountStatus.ACTIVE);
            staffUser.setPassword(passwordEncoder.encode(temporaryPassword));
            staffUser.incrementTokenVersion();
            userRepository.save(staffUser);

            StaffInvitation invitation = staffInvitationRepository.findByEmail(cleanEmail)
                    .orElseGet(StaffInvitation::new);
            invitation.setEmail(cleanEmail);
            invitation.setFullName(staffUser.getFullName());
            invitation.setDesignation(designation != null && !designation.isEmpty() ? designation : "Skin Therapist");
            invitation.setPhone(staffUser.getPhone());
            invitation.setToken(null);
            invitation.setStatus(StaffInvitation.InvitationStatus.ACTIVE);
            invitation.setExpiresAt(LocalDateTime.now().plusHours(24));
            invitation.setCreatedAt(LocalDateTime.now());
            staffInvitationRepository.save(invitation);

            String subject = "Staff Workspace Credentials | Derma Aline Aesthétics Clinic";
            String body = "Dear " + staffUser.getFullName() + ",\n\n"
                    + "Welcome to the clinical team at Derma Aline Aesthétics Skin Clinic as "
                    + invitation.getDesignation() + ".\n\n"
                    + "Your Staff Workspace account is now active. Use the temporary login credentials below to sign in:\n\n"
                    + "Work Email: " + cleanEmail + "\n"
                    + "Temporary Password: " + temporaryPassword + "\n\n"
                    + "How to change your password later:\n"
                    + "1. Sign in at the Derma Aline Staff Workspace using the temporary password above.\n"
                    + "2. Click \"Change Password\" inside your Staff Dashboard (or use \"Forgot Password?\" on the login page) whenever you wish to set your own personal password.\n\n"
                    + "For your security, keep this temporary password private until you update it.\n\n"
                    + "Warm regards,\n"
                    + "Derma Aline Clinic Administration";

            boolean sent = emailService.sendEmail(cleanEmail, subject, body);
            auditLogService.record(
                "STAFF_INVITED",
                getActorEmail(),
                "ADMIN",
                "STAFF_INVITATION",
                cleanEmail,
                "Staff account provisioned with temporary password for " + staffUser.getFullName() + " (emailDispatched=" + sent + ")"
            );

            if (!sent) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "success", false,
                    "inviteSaved", true,
                    "status", "ACTIVE",
                    "email", cleanEmail,
                    "message", "Staff account created, but the credential email could not be delivered right now. Please check email settings and click Send Temp Password in the table below."
                ));
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "status", "ACTIVE",
                "message", "Staff account created and temporary password emailed to " + cleanEmail + ". They can sign in right away and change it later.",
                "email", cleanEmail,
                "fullName", staffUser.getFullName(),
                "designation", invitation.getDesignation()
            ));
        } catch (Exception e) {
            logger.error("Failed to invite staff member", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Failed to send staff invitation."));
        }
    }

    @PostMapping({"/members/{id}/reset-invite", "/members/{id}/resend-invite"})
    @Transactional
    public ResponseEntity<?> sendStaffActivationOrResetLink(@PathVariable Long id) {
        return userRepository.findById(id).map(user -> {
            if (user.getRole() != User.Role.STAFF) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Can only manage staff credentials."));
            }
            if (user.getStatus() == User.AccountStatus.DISABLED) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "This staff account is currently disabled. Enable the account first."));
            }

            String temporaryPassword = generateTemporaryPassword();
            user.setPassword(passwordEncoder.encode(temporaryPassword));
            user.setStatus(User.AccountStatus.ACTIVE);
            user.incrementTokenVersion();
            userRepository.save(user);

            StaffInvitation invitation = staffInvitationRepository.findByEmail(user.getEmail())
                    .orElseGet(StaffInvitation::new);
            invitation.setEmail(user.getEmail());
            invitation.setFullName(user.getFullName());
            invitation.setPhone(user.getPhone());
            if (invitation.getDesignation() == null || invitation.getDesignation().isBlank()) {
                invitation.setDesignation("Skin Therapist");
            }
            invitation.setToken(null);
            invitation.setStatus(StaffInvitation.InvitationStatus.ACTIVE);
            invitation.setExpiresAt(LocalDateTime.now().plusHours(24));
            if (invitation.getCreatedAt() == null) {
                invitation.setCreatedAt(LocalDateTime.now());
            }
            staffInvitationRepository.save(invitation);

            String subject = "Your New Staff Workspace Temporary Password | Derma Aline Aesthétics Clinic";
            String body = "Dear " + user.getFullName() + ",\n\n"
                    + "The clinic administrator has issued a new temporary password for your Derma Aline Staff Workspace account.\n\n"
                    + "Work Email: " + user.getEmail() + "\n"
                    + "Temporary Password: " + temporaryPassword + "\n\n"
                    + "Please sign in using this temporary password and click \"Change Password\" inside your Staff Dashboard (or use \"Forgot Password?\" on the login page) anytime to set your own personal password.\n\n"
                    + "Any previous staff portal sessions have been signed out for security.\n\n"
                    + "Warm regards,\n"
                    + "Derma Aline Clinic Administration";

            boolean sent = emailService.sendEmail(user.getEmail(), subject, body);
            auditLogService.record(
                "STAFF_TEMP_PASSWORD_ISSUED",
                getActorEmail(),
                "ADMIN",
                "STAFF_INVITATION",
                user.getEmail(),
                "New temporary password issued and prior sessions revoked (emailDispatched=" + sent + ")"
            );

            if (!sent) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "success", false,
                    "message", "Temporary password generated, but email delivery failed right now. Please try again shortly."
                ));
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "A new temporary password has been emailed to " + user.getEmail() + ". Prior sessions have been signed out."
            ));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Staff account not found.")));
    }

    @PutMapping("/members/{id}/password")
    @Transactional
    public ResponseEntity<?> updateStaffPassword(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        String newPassword = payload != null ? payload.get("newPassword") : null;
        if (newPassword == null || newPassword.trim().length() < 10 || newPassword.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Staff password must be between 10 and 72 characters long."));
        }
        return userRepository.findById(id).map(user -> {
            if (user.getRole() != User.Role.STAFF) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Can only modify staff accounts."));
            }
            user.setPassword(passwordEncoder.encode(newPassword.trim()));
            user.setStatus(User.AccountStatus.ACTIVE);
            user.incrementTokenVersion();
            userRepository.save(user);

            try {
                String subject = "Staff Password Security Alert | Derma Aline Aesthétics Clinic";
                String body = "Dear " + user.getFullName() + ",\n\n"
                        + "Your staff portal password was updated by the clinic administrator.\n"
                        + "For your security, passwords are never transmitted by email. Active prior sessions have been signed out.\n\n"
                        + "• Staff Portal Login: " + frontendUrl.replaceAll("/+$", "") + "/staff/login\n\n"
                        + "If this change was unexpected, please contact the clinic owner immediately.\n\n"
                        + "Warm regards,\n"
                        + "Derma Aline Clinic Administration";
                emailService.sendEmail(user.getEmail(), subject, body);
            } catch (Exception ignored) {}

            auditLogService.record("STAFF_PASSWORD_UPDATED", getActorEmail(), "ADMIN", "STAFF_USER", user.getEmail(), "Password updated by admin (active sessions revoked)");
            return ResponseEntity.ok(Map.of("success", true, "message", "Password for " + user.getFullName() + " updated securely and prior sessions revoked."));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Staff account not found.")));
    }

    @PostMapping("/invitations/{id}/resend")
    @Transactional
    public ResponseEntity<?> resendInvitation(@PathVariable Long id) {
        return staffInvitationRepository.findById(id).map(invitation -> {
            if (invitation.getStatus() == StaffInvitation.InvitationStatus.REVOKED) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Cannot resend credentials for a revoked invitation."
                ));
            }
            String cleanEmail = SecuritySanitizer.sanitizeEmail(invitation.getEmail());
            if (cleanEmail == null) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid invitation email."));
            }

            String temporaryPassword = generateTemporaryPassword();
            User staffUser = userRepository.findByEmail(cleanEmail).orElseGet(User::new);
            staffUser.setEmail(cleanEmail);
            staffUser.setFullName(invitation.getFullName() != null ? invitation.getFullName() : "Clinic Staff");
            staffUser.setPhone(invitation.getPhone());
            staffUser.setRole(User.Role.STAFF);
            staffUser.setStatus(User.AccountStatus.ACTIVE);
            staffUser.setPassword(passwordEncoder.encode(temporaryPassword));
            staffUser.incrementTokenVersion();
            userRepository.save(staffUser);

            invitation.setToken(null);
            invitation.setStatus(StaffInvitation.InvitationStatus.ACTIVE);
            invitation.setExpiresAt(LocalDateTime.now().plusHours(24));
            staffInvitationRepository.save(invitation);

            String subject = "Staff Workspace Credentials | Derma Aline Aesthétics Clinic";
            String body = "Dear " + staffUser.getFullName() + ",\n\n"
                    + "Here is a temporary password to sign in to your Derma Aline Aesthétics Staff Workspace:\n\n"
                    + "Work Email: " + cleanEmail + "\n"
                    + "Temporary Password: " + temporaryPassword + "\n\n"
                    + "Once signed in, click \"Change Password\" inside your Staff Dashboard (or use \"Forgot Password?\" on the login page) anytime to set your own personal password.\n\n"
                    + "Warm regards,\n"
                    + "Derma Aline Clinic Administration";

            boolean sent = emailService.sendEmail(cleanEmail, subject, body);
            auditLogService.record("STAFF_INVITATION_RESENT", getActorEmail(), "ADMIN", "STAFF_INVITATION", cleanEmail, "Temporary password re-issued (emailDispatched=" + sent + ")");

            if (!sent) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "success", false,
                    "message", "Temporary password generated, but email delivery failed right now. Please check email settings."
                ));
            }
            return ResponseEntity.ok(Map.of("success", true, "message", "Temporary password emailed to " + cleanEmail));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Invitation not found.")));
    }

    @RequestMapping(value = "/members/{id}/status", method = {RequestMethod.PATCH, RequestMethod.POST})
    public ResponseEntity<?> toggleMemberStatus(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        return userRepository.findById(id).map(user -> {
            if (user.getRole() != User.Role.STAFF) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Can only modify staff account status."));
            }
            String newStatusStr = payload != null ? payload.get("status") : null;
            if (newStatusStr != null) {
                try {
                    User.AccountStatus nextStatus = User.AccountStatus.valueOf(newStatusStr.trim().toUpperCase());
                    user.setStatus(nextStatus);
                    if (nextStatus != User.AccountStatus.ACTIVE) {
                        user.incrementTokenVersion();
                    }
                    userRepository.save(user);

                    if (user.getEmail() != null) {
                        String cleanStaffEmail = user.getEmail().trim().toLowerCase();
                        try {
                            staffInvitationRepository.findByEmail(cleanStaffEmail).ifPresent(inv -> {
                                inv.setStatus(nextStatus == User.AccountStatus.DISABLED
                                        ? StaffInvitation.InvitationStatus.DISABLED
                                        : (nextStatus == User.AccountStatus.ACTIVE
                                            ? StaffInvitation.InvitationStatus.ACTIVE
                                            : StaffInvitation.InvitationStatus.INVITED));
                                staffInvitationRepository.save(inv);
                            });
                        } catch (Exception invEx) {
                            logger.warn("Notice syncing staff invitation status for {}: {}", SecuritySanitizer.maskEmail(cleanStaffEmail), invEx.getMessage());
                        }
                    }

                    auditLogService.record("STAFF_STATUS_CHANGED", getActorEmail(), "ADMIN", "USER", user.getEmail(), "Account status updated to " + user.getStatus());
                    String staffLabel = user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getEmail();
                    String statusMsg = nextStatus == User.AccountStatus.ACTIVE
                            ? "Portal access enabled for " + staffLabel + ". They can now sign in."
                            : "Portal access disabled for " + staffLabel + ". Active sessions have been signed out.";
                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", statusMsg,
                        "status", user.getStatus().name()
                    ));
                } catch (IllegalArgumentException e) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid status value."));
                }
            }
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Status parameter is required."));
        }).orElse(ResponseEntity.status(404).body(Map.of("success", false, "message", "Staff member not found.")));
    }

    @DeleteMapping("/invitations/{id}")
    @Transactional
    public ResponseEntity<?> deleteInvitation(@PathVariable Long id) {
        Optional<StaffInvitation> invitationOpt = staffInvitationRepository.findById(id);
        if (invitationOpt.isPresent()) {
            StaffInvitation invitation = invitationOpt.get();
            String email = invitation.getEmail();
            staffInvitationRepository.delete(invitation);
            if (email != null && !email.trim().isEmpty()) {
                String cleanEmail = email.trim().toLowerCase();
                userRepository.findByEmail(cleanEmail).ifPresent(user -> {
                    if (user.getRole() == User.Role.STAFF) {
                        userRepository.delete(user);
                    }
                });
                if (emailVerificationOtpRepository != null) {
                    emailVerificationOtpRepository.deleteByEmail(cleanEmail);
                }
            }
            auditLogService.record("STAFF_INVITATION_DELETED", getActorEmail(), "ADMIN", "STAFF_INVITATION", email != null ? email : id.toString(), "Staff invitation revoked and removed");
            return ResponseEntity.ok(Map.of("success", true, "message", "Staff invitation removed successfully."));
        }

        // Fallback: If passed ID is actually a user ID for a staff member
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getRole() == User.Role.STAFF) {
                String email = user.getEmail();
                userRepository.delete(user);
                if (email != null && !email.trim().isEmpty()) {
                    String cleanEmail = email.trim().toLowerCase();
                    staffInvitationRepository.findByEmail(cleanEmail).ifPresent(staffInvitationRepository::delete);
                    if (emailVerificationOtpRepository != null) {
                        emailVerificationOtpRepository.deleteByEmail(cleanEmail);
                    }
                }
                auditLogService.record("STAFF_DELETED", getActorEmail(), "ADMIN", "USER", email != null ? email : id.toString(), "Staff account removed permanently from salon");
                return ResponseEntity.ok(Map.of("success", true, "message", "Staff account removed from salon successfully."));
            }
        }

        return ResponseEntity.status(404).body(Map.of("success", false, "message", "Staff invitation or account not found."));
    }

    @DeleteMapping("/members/{id}")
    @Transactional
    public ResponseEntity<?> revokeStaffAccount(@PathVariable Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getRole() == User.Role.SUPER_ADMIN || user.getRole() == User.Role.ADMIN) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Cannot delete clinic administrator accounts."));
            }
            String email = user.getEmail();
            userRepository.delete(user);
            if (email != null && !email.trim().isEmpty()) {
                String cleanEmail = email.trim().toLowerCase();
                staffInvitationRepository.findByEmail(cleanEmail).ifPresent(staffInvitationRepository::delete);
                if (emailVerificationOtpRepository != null) {
                    emailVerificationOtpRepository.deleteByEmail(cleanEmail);
                }
            }
            auditLogService.record("STAFF_DELETED", getActorEmail(), "ADMIN", "USER", email != null ? email : id.toString(), "Staff account removed permanently from salon");
            return ResponseEntity.ok(Map.of("success", true, "message", "Staff account removed from salon successfully."));
        }

        // Fallback: If passed ID is actually an invitation ID
        Optional<StaffInvitation> invitationOpt = staffInvitationRepository.findById(id);
        if (invitationOpt.isPresent()) {
            StaffInvitation invitation = invitationOpt.get();
            String email = invitation.getEmail();
            staffInvitationRepository.delete(invitation);
            if (email != null && !email.trim().isEmpty()) {
                String cleanEmail = email.trim().toLowerCase();
                userRepository.findByEmail(cleanEmail).ifPresent(user -> {
                    if (user.getRole() == User.Role.STAFF) {
                        userRepository.delete(user);
                    }
                });
                if (emailVerificationOtpRepository != null) {
                    emailVerificationOtpRepository.deleteByEmail(cleanEmail);
                }
            }
            auditLogService.record("STAFF_INVITATION_DELETED", getActorEmail(), "ADMIN", "STAFF_INVITATION", email != null ? email : id.toString(), "Staff invitation revoked and removed");
            return ResponseEntity.ok(Map.of("success", true, "message", "Staff invitation removed successfully."));
        }

        return ResponseEntity.status(404).body(Map.of("success", false, "message", "Staff member not found."));
    }

    private String generateTemporaryPassword() {
        List<Character> chars = new ArrayList<>(12);
        for (int i = 0; i < 2; i++) chars.add(TEMP_UPPER.charAt(SECURE_RANDOM.nextInt(TEMP_UPPER.length())));
        for (int i = 0; i < 5; i++) chars.add(TEMP_LOWER.charAt(SECURE_RANDOM.nextInt(TEMP_LOWER.length())));
        for (int i = 0; i < 3; i++) chars.add(TEMP_DIGITS.charAt(SECURE_RANDOM.nextInt(TEMP_DIGITS.length())));
        for (int i = 0; i < 2; i++) chars.add(TEMP_SYMBOLS.charAt(SECURE_RANDOM.nextInt(TEMP_SYMBOLS.length())));
        Collections.shuffle(chars, SECURE_RANDOM);
        StringBuilder sb = new StringBuilder(chars.size());
        for (Character c : chars) {
            sb.append(c);
        }
        return sb.toString();
    }
}
