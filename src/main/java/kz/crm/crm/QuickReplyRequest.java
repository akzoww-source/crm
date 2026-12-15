package kz.crm.crm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuickReplyRequest(
        @NotBlank @Size(max = 60) String title,
        @NotBlank @Size(max = 2000) String body
) {
}