package com.dermaaline.backend.controller;

import com.dermaaline.backend.dto.RegisterRequest;
import com.dermaaline.backend.entity.Customer;
import com.dermaaline.backend.entity.User;
import com.dermaaline.backend.repository.CustomerRepository;
import com.dermaaline.backend.repository.StaffInvitationRepository;
import com.dermaaline.backend.repository.UserRepository;
import com.dermaaline.backend.security.JwtTokenProvider;
import com.dermaaline.backend.service.AuditLogService;
import com.dermaaline.backend.service.EmailService;
import com.dermaaline.backend.service.OtpService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class AuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private StaffInvitationRepository staffInvitationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private EmailService emailService;

    @Mock
    private OtpService otpService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthController authController;

    private ObjectMapper objectMapper = new ObjectMapper();

    private static final String TEST_SUPABASE_JWT_SECRET = "SyntheticSupabaseTestJwtSecretKeyAtLeast32BytesLongForJUnit!";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authController, "supabaseJwtSecret", TEST_SUPABASE_JWT_SECRET);
        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
    }

    private String createSignedSupabaseTestToken(String email) {
        return Jwts.builder()
                .setSubject("sub-" + email)
                .claim("email", email)
                .setAudience("authenticated")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 300_000L))
                .signWith(Keys.hmacShaKeyFor(TEST_SUPABASE_JWT_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void testRegisterSuccess() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("newuser@derma.com");
        request.setPassword("Secret123");
        request.setFullName("John Doe");

        User savedUser = new User();
        savedUser.setId(1L);
        savedUser.setEmail("newuser@derma.com");
        savedUser.setFullName("John Doe");
        savedUser.setRole(User.Role.CUSTOMER);

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(otpService.generateAndSendOtp(eq("newuser@derma.com"), eq("John Doe"))).thenReturn(true);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.emailSent").value(true))
                .andExpect(jsonPath("$.email").value("newuser@derma.com"));

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void testRegisterReturns503WhenOtpDeliveryFailsWithoutFalselyReportingDispatch() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("mailfail@derma.com");
        request.setPassword("Secret123");
        request.setFullName("Mail Fail User");

        User savedUser = new User();
        savedUser.setId(22L);
        savedUser.setEmail("mailfail@derma.com");
        savedUser.setFullName("Mail Fail User");
        savedUser.setRole(User.Role.CUSTOMER);
        savedUser.setStatus(User.AccountStatus.PENDING_VERIFICATION);

        when(userRepository.findByEmail("mailfail@derma.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(otpService.generateAndSendOtp("mailfail@derma.com", "Mail Fail User")).thenReturn(false);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.emailSent").value(false))
                .andExpect(jsonPath("$.requiresVerification").value(true));
    }

    @Test
    void testPublicLoginRejectsAdmin() throws Exception {
        User adminUser = new User();
        adminUser.setEmail("admin@dermaaline.com");
        adminUser.setPassword("encodedPassword");
        adminUser.setRole(User.Role.SUPER_ADMIN);

        when(userRepository.findByEmail("admin@dermaaline.com")).thenReturn(Optional.of(adminUser));
        when(passwordEncoder.matches("Password123", "encodedPassword")).thenReturn(true);

        Map<String, String> credentials = Map.of(
                "email", "admin@dermaaline.com",
                "password", "Password123",
                "portal", "public");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Salon Portal")));
    }

    @Test
    void testPublicLoginRejectsStaff() throws Exception {
        User staffUser = new User();
        staffUser.setEmail("staff@dermaaline.com");
        staffUser.setPassword("encodedPassword");
        staffUser.setRole(User.Role.STAFF);

        when(userRepository.findByEmail("staff@dermaaline.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("Password123", "encodedPassword")).thenReturn(true);

        Map<String, String> credentials = Map.of(
                "email", "staff@dermaaline.com",
                "password", "Password123",
                "portal", "public");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Salon Portal")));
    }

    @Test
    void testPublicLoginPermitsCustomer() throws Exception {
        User customer = new User();
        customer.setId(2L);
        customer.setEmail("patient@example.com");
        customer.setPassword("encodedPassword");
        customer.setFullName("Jane Patient");
        customer.setRole(User.Role.CUSTOMER);
        customer.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("patient@example.com")).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("Password123", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("mock-patient-jwt");

        Map<String, String> credentials = Map.of(
                "email", "patient@example.com",
                "password", "Password123",
                "portal", "client");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").value("mock-patient-jwt"));
    }

    @Test
    void testInternalLoginPermitsStaff() throws Exception {
        User staffUser = new User();
        staffUser.setId(3L);
        staffUser.setEmail("staff@dermaaline.com");
        staffUser.setPassword("encodedPassword");
        staffUser.setFullName("Salon Therapist");
        staffUser.setRole(User.Role.STAFF);
        staffUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("staff@dermaaline.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("MockStaffPass123", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("mock-staff-jwt");

        Map<String, String> credentials = Map.of(
                "email", "staff@dermaaline.com",
                "password", "MockStaffPass123");

        mockMvc.perform(post("/api/auth/internal-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value("STAFF"))
                .andExpect(jsonPath("$.token").value("mock-staff-jwt"));
    }

    @Test
    void testInternalLoginPermitsAdmin() throws Exception {
        User adminUser = new User();
        adminUser.setId(4L);
        adminUser.setEmail("admin@dermaaline.com");
        adminUser.setPassword("encodedPassword");
        adminUser.setFullName("Salon Admin");
        adminUser.setRole(User.Role.SUPER_ADMIN);
        adminUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("admin@dermaaline.com")).thenReturn(Optional.of(adminUser));
        when(passwordEncoder.matches("Admin@2026", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("mock-admin-jwt");

        Map<String, String> credentials = Map.of(
                "email", "admin@dermaaline.com",
                "password", "Admin@2026");

        mockMvc.perform(post("/api/auth/internal-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").value("mock-admin-jwt"));
    }

    @Test
    void testInternalLoginRejectsCustomer() throws Exception {
        User customer = new User();
        customer.setEmail("patient@example.com");
        customer.setPassword("encodedPassword");
        customer.setRole(User.Role.CUSTOMER);
        customer.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("patient@example.com")).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("Password123", "encodedPassword")).thenReturn(true);

        Map<String, String> credentials = Map.of(
                "email", "patient@example.com",
                "password", "Password123");

        mockMvc.perform(post("/api/auth/internal-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Access Denied")));
    }

    @Test
    void testForgotPasswordSuccess() throws Exception {
        User user = new User();
        user.setEmail("user@example.com");
        user.setFullName("User Test");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(otpService.generateAndSendPasswordResetOtp("user@example.com", "User Test")).thenReturn(true);

        Map<String, String> payload = Map.of("email", "user@example.com");

        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsStringIgnoringCase("password reset")));

        verify(otpService, times(1)).generateAndSendPasswordResetOtp(eq("user@example.com"), eq("User Test"));
    }

    @Test
    void testVerifyRegistrationOtpActivatesCustomer() throws Exception {
        User user = new User();
        user.setId(9L);
        user.setEmail("newclient@example.com");
        user.setFullName("New Client");
        user.setRole(User.Role.CUSTOMER);
        user.setStatus(User.AccountStatus.PENDING_VERIFICATION);

        when(userRepository.findByEmail("newclient@example.com")).thenReturn(Optional.of(user));
        when(otpService.verifyOtpForPurpose("newclient@example.com", "654321", OtpService.PURPOSE_REGISTRATION)).thenReturn(true);
        when(customerRepository.findByEmail("newclient@example.com")).thenReturn(Optional.empty());
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("verified-jwt");

        Map<String, String> payload = Map.of("email", "newclient@example.com", "otp", "654321");

        mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("verified-jwt"));

        assertEquals(User.AccountStatus.ACTIVE, user.getStatus());
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    void testForgotPasswordDoesNotAutoProvisionUnknownEmail() throws Exception {
        when(userRepository.findByEmail("stranger@example.com")).thenReturn(Optional.empty());
        when(customerRepository.findByEmail("stranger@example.com")).thenReturn(Optional.empty());

        Map<String, String> payload = Map.of("email", "stranger@example.com");

        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(userRepository, never()).save(any(User.class));
        verify(otpService, never()).generateAndSendPasswordResetOtp(anyString(), anyString());
    }

    @Test
    void testForgotPasswordBlocksInternalAdminOtpDispatch() throws Exception {
        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@dermaaline.com");
        admin.setRole(User.Role.SUPER_ADMIN);
        admin.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("admin@dermaaline.com")).thenReturn(Optional.of(admin));

        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "admin@dermaaline.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(otpService, never()).generateAndSendPasswordResetOtp(anyString(), anyString());
        verify(auditLogService, times(1)).record(eq("PASSWORD_RESET_BLOCKED_INTERNAL"), eq("admin@dermaaline.com"), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void testResetPasswordViaOtpSuccess() throws Exception {
        User user = new User();
        user.setId(10L);
        user.setEmail("user@example.com");
        user.setRole(User.Role.CUSTOMER);
        user.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(otpService.verifyOtpForPurpose("user@example.com", "123456", OtpService.PURPOSE_PASSWORD_RESET)).thenReturn(true);
        when(passwordEncoder.encode("NewSecret123")).thenReturn("encodedNewSecret");

        Map<String, String> payload = Map.of(
                "email", "user@example.com",
                "otp", "123456",
                "newPassword", "NewSecret123");

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("reset successfully")));

        verify(userRepository, times(1)).save(user);
    }

    @Test
    void testResetPasswordRejectsLegacyLinkToken() throws Exception {
        Map<String, String> payload = Map.of(
                "token", "valid-token-123",
                "newPassword", "NewSecret123");

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/auth/verify-reset-token").param("token", "valid-token-123"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.valid").value(false));

        verify(userRepository, never()).save(any());
    }

    @Test
    void testChangePasswordRejectsUnauthenticatedCaller() throws Exception {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        Map<String, String> payload = Map.of(
                "email", "user@example.com",
                "oldPassword", "OldSecret123",
                "newPassword", "NewSecret123");

        mockMvc.perform(post("/api/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ==========================================
    // SUPABASE HYBRID AUTH & GOOGLE SSO TESTS
    // ==========================================

    @Test
    void testSyncSupabaseUserRejectsMissingAccessToken() throws Exception {
        Map<String, String> payload = Map.of(
                "email", "attacker@example.com",
                "provider", "google");

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testSyncSupabaseUserRejectsForgedToken() throws Exception {
        Map<String, String> payload = Map.of(
                "accessToken", "eyJhbGciOiJIUzI1NiJ9.eyJlbWFpbCI6ImFkbWluQGRlcm1hYWxpbmUuY29tIn0.forgedsignature",
                "provider", "google");

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testSyncSupabaseUserNewCustomer() throws Exception {
        String validToken = createSignedSupabaseTestToken("googleclient@example.com");
        Map<String, String> payload = Map.of(
                "accessToken", validToken,
                "fullName", "Google Client",
                "phone", "+919988776655",
                "provider", "google");

        User savedUser = new User();
        savedUser.setId(101L);
        savedUser.setEmail("googleclient@example.com");
        savedUser.setFullName("Google Client");
        savedUser.setRole(User.Role.CUSTOMER);
        savedUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("googleclient@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("randomSecurePasswordHash");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(customerRepository.findByEmail("googleclient@example.com")).thenReturn(Optional.empty());
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("supabase-synced-jwt");

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("supabase-synced-jwt"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.email").value("googleclient@example.com"));

        verify(userRepository, times(1)).save(any(User.class));
        verify(customerRepository, times(1)).save(any(Customer.class));
        verify(auditLogService, times(1)).record(eq("SUPABASE_AUTH_SYNC"), eq("googleclient@example.com"), anyString(),
                anyString(), anyString(), anyString());
    }

    @Test
    void testSyncSupabaseUserExistingPendingCustomerActivates() throws Exception {
        String validToken = createSignedSupabaseTestToken("pendingclient@example.com");
        Map<String, String> payload = Map.of(
                "accessToken", validToken,
                "fullName", "Pending Client",
                "provider", "supabase_email_otp");

        User existingUser = new User();
        existingUser.setId(102L);
        existingUser.setEmail("pendingclient@example.com");
        existingUser.setFullName("Pending Client");
        existingUser.setRole(User.Role.CUSTOMER);
        existingUser.setStatus(User.AccountStatus.PENDING_VERIFICATION);

        when(userRepository.findByEmail("pendingclient@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(existingUser);
        when(customerRepository.findByEmail("pendingclient@example.com")).thenReturn(Optional.of(new Customer()));
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("activated-customer-jwt");

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("activated-customer-jwt"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));

        assertEquals(User.AccountStatus.ACTIVE, existingUser.getStatus(),
                "Customer status should be updated to ACTIVE upon Supabase sync");
        verify(userRepository, times(1)).save(existingUser);
    }

    @Test
    void testSyncSupabaseUserBlocksAdminAndStaffSso() throws Exception {
        String validAdminToken = createSignedSupabaseTestToken("admin@dermaaline.com");
        Map<String, String> payload = Map.of(
                "accessToken", validAdminToken,
                "provider", "google");

        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setEmail("admin@dermaaline.com");
        adminUser.setRole(User.Role.SUPER_ADMIN);
        adminUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("admin@dermaaline.com")).thenReturn(Optional.of(adminUser));

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Restricted")));
    }

    @Test
    void testSyncSupabaseUserRejectsDisabledAccount() throws Exception {
        String validToken = createSignedSupabaseTestToken("deactivated@example.com");
        Map<String, String> payload = Map.of(
                "accessToken", validToken,
                "provider", "google");

        User deactivatedUser = new User();
        deactivatedUser.setEmail("deactivated@example.com");
        deactivatedUser.setRole(User.Role.CUSTOMER);
        deactivatedUser.setStatus(User.AccountStatus.DISABLED);

        when(userRepository.findByEmail("deactivated@example.com")).thenReturn(Optional.of(deactivatedUser));

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("deactivated")));
    }

    @Test
    void testSyncPasswordDisabledForSecurity() throws Exception {
        Map<String, String> payload = Map.of(
                "email", "user@example.com",
                "newPassword", "NewSecret2026");

        mockMvc.perform(post("/api/auth/sync-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.success").value(false));

        verify(userRepository, never()).save(any());
    }

    @Test
    void testLoginBlocksUnactivatedStaffBeforeOnboardingCompletion() throws Exception {
        User invitedStaff = new User();
        invitedStaff.setId(55L);
        invitedStaff.setEmail("invited@dermaaline.com");
        invitedStaff.setPassword("randomPlaceholderHash");
        invitedStaff.setRole(User.Role.STAFF);
        invitedStaff.setStatus(User.AccountStatus.PENDING_VERIFICATION);

        when(userRepository.findByEmail("invited@dermaaline.com")).thenReturn(Optional.of(invitedStaff));
        when(passwordEncoder.matches("AttemptPass123", "randomPlaceholderHash")).thenReturn(true);

        mockMvc.perform(post("/api/auth/internal-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "invited@dermaaline.com",
                        "password", "AttemptPass123"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.requiresStaffActivation").value(true));

        verify(userRepository, never()).save(invitedStaff);
    }

    @Test
    void testLogoutIncrementsTokenVersionAndRevokesSession() throws Exception {
        User activeUser = new User();
        activeUser.setId(77L);
        activeUser.setEmail("client.logout@example.com");
        activeUser.setRole(User.Role.CUSTOMER);
        activeUser.setStatus(User.AccountStatus.ACTIVE);
        activeUser.setTokenVersion(0L);

        when(userRepository.findByEmail("client.logout@example.com")).thenReturn(Optional.of(activeUser));

        Authentication auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "client.logout@example.com", null, java.util.Collections.emptyList());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);

        try {
            mockMvc.perform(post("/api/auth/logout"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            assertEquals(1L, activeUser.getTokenVersion());
            verify(userRepository, times(1)).save(activeUser);
            verify(auditLogService, times(1)).record(eq("LOGOUT"), eq("client.logout@example.com"), anyString(), anyString(), anyString(), anyString());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    void testSyncSupabaseUserVerifiesEs256JwksTokenAndAudClaims() throws Exception {
        java.security.KeyPairGenerator kpg = java.security.KeyPairGenerator.getInstance("EC");
        kpg.initialize(new java.security.spec.ECGenParameterSpec("secp256r1"));
        java.security.KeyPair ecPair = kpg.generateKeyPair();

        @SuppressWarnings("unchecked")
        Map<String, java.security.PublicKey> cache = (Map<String, java.security.PublicKey>) ReflectionTestUtils.getField(
                authController, "supabaseJwksCache");
        cache.put("test-es256-kid", ecPair.getPublic());
        ReflectionTestUtils.setField(authController, "jwksCacheLastFetchedMs", System.currentTimeMillis());
        ReflectionTestUtils.setField(authController, "supabaseUrl", "https://mockproject.supabase.co");
        ReflectionTestUtils.setField(authController, "supabaseJwtSecret", "");

        String es256Token = Jwts.builder()
                .setHeaderParam("kid", "test-es256-kid")
                .setSubject("sub-es256")
                .setIssuer("https://mockproject.supabase.co/auth/v1")
                .claim("email", "googlesso@gmail.com")
                .claim("email_verified", true)
                .setAudience("authenticated")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 300_000L))
                .signWith(ecPair.getPrivate(), SignatureAlgorithm.ES256)
                .compact();

        User savedUser = new User();
        savedUser.setId(205L);
        savedUser.setEmail("googlesso@gmail.com");
        savedUser.setFullName("Google User");
        savedUser.setRole(User.Role.CUSTOMER);
        savedUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("googlesso@gmail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encodedSecret");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(customerRepository.findByEmail("googlesso@gmail.com")).thenReturn(Optional.empty());
        when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("es256-clinic-jwt");

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "accessToken", es256Token,
                        "fullName", "Google User",
                        "provider", "google"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("es256-clinic-jwt"))
                .andExpect(jsonPath("$.email").value("googlesso@gmail.com"));
    }

    @Test
    void testSyncSupabaseUserRejectsMissingAudienceAndWrongIssuer() throws Exception {
        ReflectionTestUtils.setField(authController, "supabaseUrl", "https://mockproject.supabase.co");

        String missingAudToken = Jwts.builder()
                .setSubject("sub-no-aud")
                .setIssuer("https://mockproject.supabase.co/auth/v1")
                .claim("email", "client@example.com")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 300_000L))
                .signWith(Keys.hmacShaKeyFor(TEST_SUPABASE_JWT_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("accessToken", missingAudToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        String wrongIssToken = Jwts.builder()
                .setSubject("sub-wrong-iss")
                .setIssuer("https://evil.supabase.co/auth/v1")
                .claim("email", "client@example.com")
                .setAudience("authenticated")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 300_000L))
                .signWith(Keys.hmacShaKeyFor(TEST_SUPABASE_JWT_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        mockMvc.perform(post("/api/auth/sync-supabase-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("accessToken", wrongIssToken))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testRequestPasswordChangeOtpRequiresMatchingAuthenticatedUser() throws Exception {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        mockMvc.perform(post("/api/auth/admin-password/request-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "admin@dermaaline.com"))))
                .andExpect(status().isUnauthorized());

        Authentication otherUser = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "other@dermaaline.com", null, java.util.Collections.emptyList());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(otherUser);
        try {
            mockMvc.perform(post("/api/auth/admin-password/request-otp")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("email", "admin@dermaaline.com"))))
                    .andExpect(status().isForbidden());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
        verify(otpService, never()).generateAndSendPasswordChangeOtp(anyString(), anyString());
    }

    @Test
    void testLoginLocksAccountAfterRepeatedFailedAttempts() throws Exception {
        com.dermaaline.backend.service.RateLimitService rateLimitService = new com.dermaaline.backend.service.RateLimitService();
        ReflectionTestUtils.setField(authController, "rateLimitService", rateLimitService);

        User staffUser = new User();
        staffUser.setId(88L);
        staffUser.setEmail("locked.staff@dermaaline.com");
        staffUser.setPassword("encodedHash");
        staffUser.setRole(User.Role.STAFF);
        staffUser.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("locked.staff@dermaaline.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("WrongPass123", "encodedHash")).thenReturn(false);

        String body = objectMapper.writeValueAsString(Map.of(
                "email", "locked.staff@dermaaline.com",
                "password", "WrongPass123"));

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/internal-login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/internal-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void testInternalForgotPasswordIsNonEnumeratingAndDispatchesOnlyForActiveInternalUsers() throws Exception {
        User customer = new User();
        customer.setEmail("client@example.com");
        customer.setRole(User.Role.CUSTOMER);
        customer.setStatus(User.AccountStatus.ACTIVE);

        User owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@dermaaline.com");
        owner.setFullName("Clinic Owner");
        owner.setRole(User.Role.SUPER_ADMIN);
        owner.setStatus(User.AccountStatus.ACTIVE);

        when(userRepository.findByEmail("unknown@dermaaline.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("client@example.com")).thenReturn(Optional.of(customer));
        when(userRepository.findByEmail("owner@dermaaline.com")).thenReturn(Optional.of(owner));
        when(otpService.generateAndSendPasswordResetOtp("owner@dermaaline.com", "Clinic Owner")).thenReturn(true);

        mockMvc.perform(post("/api/auth/internal-forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "unknown@dermaaline.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/auth/internal-forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "client@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(otpService, never()).generateAndSendPasswordResetOtp(anyString(), anyString());

        mockMvc.perform(post("/api/auth/internal-forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", "owner@dermaaline.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(otpService, times(1)).generateAndSendPasswordResetOtp("owner@dermaaline.com", "Clinic Owner");
    }

    @Test
    void testInternalResetPasswordEnforcesPolicyOtpAndRevokesSessions() throws Exception {
        User owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@dermaaline.com");
        owner.setRole(User.Role.SUPER_ADMIN);
        owner.setStatus(User.AccountStatus.ACTIVE);
        owner.setTokenVersion(3L);

        when(userRepository.findByEmail("owner@dermaaline.com")).thenReturn(Optional.of(owner));
        when(otpService.verifyOtpForPurpose("owner@dermaaline.com", "654321", OtpService.PURPOSE_PASSWORD_RESET)).thenReturn(true);
        when(passwordEncoder.encode("StrongOwnerPass2026")).thenReturn("encodedStrongHash");

        // Reject < 10 char password
        mockMvc.perform(post("/api/auth/internal-reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "owner@dermaaline.com",
                        "otp", "654321",
                        "newPassword", "short123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Succeed with valid OTP & strong password
        mockMvc.perform(post("/api/auth/internal-reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "email", "owner@dermaaline.com",
                        "otp", "654321",
                        "newPassword", "StrongOwnerPass2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertEquals(4L, owner.getTokenVersion());
        verify(userRepository, times(1)).save(owner);
        verify(auditLogService, times(1)).record(eq("INTERNAL_PASSWORD_RESET_OTP"), eq("owner@dermaaline.com"), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void testAccountStatusCheckReportsReenabledAndRejectsForgedTokens() throws Exception {
        // Forged / invalid token must be rejected with 400
        when(jwtTokenProvider.validateToken("forged-token")).thenReturn(false);
        mockMvc.perform(post("/api/auth/account-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", "forged-token"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Valid signed status token reports DISABLED, then ACTIVE once re-enabled
        User staff = new User();
        staff.setEmail("staff@dermaaline.com");
        staff.setRole(User.Role.STAFF);
        staff.setStatus(User.AccountStatus.DISABLED);

        when(jwtTokenProvider.validateToken("valid-status-token")).thenReturn(true);
        when(jwtTokenProvider.getUsername("valid-status-token")).thenReturn("staff@dermaaline.com");
        when(userRepository.findByEmail("staff@dermaaline.com")).thenReturn(Optional.of(staff));

        mockMvc.perform(post("/api/auth/account-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", "valid-status-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"))
                .andExpect(jsonPath("$.enabled").value(false));

        staff.setStatus(User.AccountStatus.ACTIVE);
        mockMvc.perform(post("/api/auth/account-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", "valid-status-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.enabled").value(true));
    }
}
