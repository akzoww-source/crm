package kz.crm.crm;

import jakarta.validation.constraints.NotBlank;

public record LeadRequest(
        @NotBlank String name,
        String phone,
        String message,
        String source
) {
}