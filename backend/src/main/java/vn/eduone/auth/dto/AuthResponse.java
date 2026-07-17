package vn.eduone.auth.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.auth.entity.AuthStatus;
import vn.eduone.auth.entity.UserType;

import java.util.UUID;

@Data
@Builder
public class AuthResponse {
    private UUID id;
    private String username;
    private String name;
    private String email;
    private AuthStatus status;
    private Boolean newUser;
    private UserType userType;
    private String accessToken;
    private String refreshToken;
    private Integer leafBalance;
}
