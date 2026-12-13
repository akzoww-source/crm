package kz.crm.crm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LeadRequest(
        @NotBlank @Size(max = 64) String companyKey,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 30) String phone,
        @Size(max = 2000) String message
) {
}