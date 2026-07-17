package vn.eduone.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class CreateOrganizationAccountRequest {
    @NotBlank
    private String username;

    @NotBlank
    private String password;

    @NotBlank
    private String organizationName;

    @Email
    private String email;

    private String phoneNumber;
}
