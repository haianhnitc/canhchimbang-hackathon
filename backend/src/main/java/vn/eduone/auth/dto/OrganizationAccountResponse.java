package vn.eduone.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class OrganizationAccountResponse {
    private UUID id;
    private String username;
    private String organizationName;
}
