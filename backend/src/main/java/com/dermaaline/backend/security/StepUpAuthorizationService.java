package com.dermaaline.backend.security;

import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.UserRepository;
import com.dermaaline.backend.service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

/**
 * Shared short-lived step-up authorization & password re-verification service
 * protecting irreversible administrative destructive operations.
 */
@Service
public class StepUpAuthorizationService {

    public static final String ACTION_DELETE_ALL_CLIENTS = "DELETE_ALL_CLIENTS";
    public static final String ACTION_PURGE_ALL_PORTAL_DATA = "PURGE_ALL_PORTAL_DATA";
    private static final Set<String> SUPPORTED_ACTIONS = Set.of(
            ACTION_DELETE_ALL_CLIENTS,
            ACTION_PURGE_ALL_PORTAL_DATA
    );

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired(required = false)
    private AuditLogService auditLogService;

    public boolean isSupportedAction(String action) {
        return action != null && SUPPORTED_ACTIONS.contains(action.trim());
    }

    /**
     * Re-verifies the authenticated administrator's password and issues a 2-minute action-bound step-up token.
     */
    public Optional<String> issueStepUpToken(String actorEmail, String rawPassword, String action) {
        if (actorEmail == null || rawPassword == null || rawPassword.isBlank() || !isSupportedAction(action)) {
            return Optional.empty();
        }
        String cleanEmail = SecuritySanitizer.sanitizeEmail(actorEmail);
        if (cleanEmail == null) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmail(cleanEmail);
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        User admin = userOpt.get();
        boolean isAdminRole = admin.getRole() == User.Role.SUPER_ADMIN || admin.getRole() == User.Role.ADMIN;
        if (!isAdminRole || admin.getStatus() != User.AccountStatus.ACTIVE) {
            return Optional.empty();
        }
        if (admin.getPassword() == null || !passwordEncoder.matches(rawPassword, admin.getPassword())) {
            if (auditLogService != null) {
                auditLogService.record("ADMIN_STEP_UP_FAILED", cleanEmail, admin.getRole().name(), "SYSTEM", action,
                        "Failed password re-verification for destructive operation");
            }
            return Optional.empty();
        }

        String token = jwtTokenProvider.generateStepUpToken(cleanEmail, admin.getTokenVersion(), action.trim());
        if (auditLogService != null) {
            auditLogService.record("ADMIN_STEP_UP_GRANTED", cleanEmail, admin.getRole().name(), "SYSTEM", action,
                    "Short-lived step-up authorization issued");
        }
        return Optional.of(token);
    }

    /**
     * Authorizes a destructive operation via either a short-lived step-up token or direct password re-verification.
     */
    public boolean verifyDestructiveAuthorization(String actorEmail, String action, String stepUpToken, String rawPassword) {
        if (actorEmail == null || !isSupportedAction(action)) {
            return false;
        }
        String cleanEmail = SecuritySanitizer.sanitizeEmail(actorEmail);
        if (cleanEmail == null) {
            return false;
        }
        Optional<User> userOpt = userRepository.findByEmail(cleanEmail);
        if (userOpt.isEmpty()) {
            return false;
        }
        User admin = userOpt.get();
        boolean isAdminRole = admin.getRole() == User.Role.SUPER_ADMIN || admin.getRole() == User.Role.ADMIN;
        if (!isAdminRole || admin.getStatus() != User.AccountStatus.ACTIVE) {
            return false;
        }

        if (stepUpToken != null && !stepUpToken.isBlank()) {
            return jwtTokenProvider.validateStepUpToken(stepUpToken.trim(), cleanEmail, admin.getTokenVersion(), action.trim());
        }
        if (rawPassword != null && !rawPassword.isBlank() && admin.getPassword() != null) {
            return passwordEncoder.matches(rawPassword, admin.getPassword());
        }
        return false;
    }
}
