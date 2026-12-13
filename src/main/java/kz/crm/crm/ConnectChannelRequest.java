package kz.crm.crm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnectChannelRequest(@NotBlank @Size(max = 200) String token) {
}