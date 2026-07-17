package vn.eduone.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.auth.dto.AuthResponse;
import vn.eduone.auth.dto.GoogleAuthRequest;
import vn.eduone.auth.dto.OrganizationAccountResponse;
import vn.eduone.auth.entity.AuthStatus;
import vn.eduone.auth.entity.SurveyInformation;
import vn.eduone.auth.entity.User;
import vn.eduone.auth.entity.UserType;
import vn.eduone.auth.repository.UserRepository;
import vn.eduone.examgeneration.service.UserLeafService;

import java.util.List;
import java.util.Comparator;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserLeafService userLeafService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse authenticate(String username, String password) {
        User user = resolveUserByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        refreshTokenService.revokeAll(user.getId());

        return AuthResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .name(user.getName())
                .email(resolveUserEmail(user))
                .status(user.getAuthStatus())
                .newUser(false)
                .userType(user.getUserType())
                .accessToken(jwtService.generateAccessToken(user))
                .refreshToken(refreshTokenService.createRefreshToken(user))
                .leafBalance(userLeafService.getBalance(user.getId()).getTotalLeaves())
                .build();
    }

    @Transactional
    public AuthResponse authenticateWithGoogle(GoogleAuthRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String displayName = request.getName().trim();

        User user = resolveUserByUsername(email).orElse(null);
        boolean isNewUser = false;

        if (user == null) {
            User created = new User();
            created.setUsername(email);
            created.setName(displayName.isBlank() ? email : displayName);
            created.setPasswordHash(passwordEncoder.encode("google-auth-" + UUID.randomUUID()));
            created.setAuthStatus(AuthStatus.GUEST);
            created.setUserType(UserType.STUDENT);
            created.setSurveyInformation(SurveyInformation.builder()
                    .email(email)
                    .fullName(displayName)
                    .build());
            user = userRepository.save(created);
            isNewUser = true;
        } else {
            if (user.getName() == null || user.getName().isBlank()) {
                user.setName(displayName.isBlank() ? email : displayName);
            }
            SurveyInformation survey = user.getSurveyInformation();
            if (survey == null) {
                survey = SurveyInformation.builder().build();
            }
            if (survey.getEmail() == null || survey.getEmail().isBlank()) {
                survey.setEmail(email);
            }
            user.setSurveyInformation(survey);
            user = userRepository.save(user);
        }

        refreshTokenService.revokeAll(user.getId());
        return AuthResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .name(user.getName())
                .email(resolveUserEmail(user))
                .status(user.getAuthStatus())
                .newUser(isNewUser)
                .userType(user.getUserType())
                .accessToken(jwtService.generateAccessToken(user))
                .refreshToken(refreshTokenService.createRefreshToken(user))
                .leafBalance(userLeafService.getBalance(user.getId()).getTotalLeaves())
                .build();
    }

    @Transactional
    public OrganizationAccountResponse createOrganizationAccount(
            String username,
            String rawPassword,
            String organizationName,
            String email,
            String phoneNumber) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists");
        }

        User newUser = new User();
        newUser.setUsername(username.trim());
        newUser.setPasswordHash(passwordEncoder.encode(rawPassword));
        newUser.setName(organizationName.trim());
        newUser.setAuthStatus(AuthStatus.REGISTERED);
        newUser.setUserType(UserType.ORGANIZATION);
        newUser.setSurveyInformation(SurveyInformation.builder()
                .email(email)
                .phoneNumber(phoneNumber)
                .build());
        User created = userRepository.save(newUser);

        return OrganizationAccountResponse.builder()
                .id(created.getId())
                .username(created.getUsername())
                .organizationName(created.getName())
                .build();
    }

    @Transactional(readOnly = true)
    public List<OrganizationAccountResponse> listOrganizationAccounts() {
        return userRepository.findAll().stream()
                .map(user -> OrganizationAccountResponse.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .organizationName(user.getName())
                        .build())
                .toList();
    }

    private java.util.Optional<User> resolveUserByUsername(String username) {
        List<User> users = userRepository.findAllByUsername(username);
        if (users.isEmpty()) {
            return java.util.Optional.empty();
        }
        return users.stream()
                .sorted(Comparator
                        .comparing((User u) -> u.getUserType() == UserType.ADMIN ? 0 : 1)
                        .thenComparing(User::getId))
                .findFirst();
    }

    private String resolveUserEmail(User user) {
        if (user.getSurveyInformation() != null && user.getSurveyInformation().getEmail() != null
                && !user.getSurveyInformation().getEmail().isBlank()) {
            return user.getSurveyInformation().getEmail();
        }
        return user.getUsername();
    }

    // ─── Onboarding ───────────────────────────────────────────────────────────

    @Transactional
    public void onboardUser(SurveyInformation survey) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null &&
                authentication.getPrincipal() instanceof CustomUserDetails details) {
            User user = details.getUser();
            user.setSurveyInformation(survey);
            if (survey != null && survey.getRole() != null) {
                String role = survey.getRole().trim().toUpperCase();
                if ("TEACHER".equals(role)) {
                    user.setUserType(UserType.TEACHER);
                } else if ("STUDENT".equals(role)) {
                    user.setUserType(UserType.STUDENT);
                }
            }
            userRepository.save(user);
        } else {
            throw new RuntimeException("No authenticated user found for onboarding");
        }
    }
}
