package com.festdescans.api.adapter.in.web.notification;

import com.festdescans.api.adapter.in.web.common.Validation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddRecipientRequest(@NotNull @Size(max = 254) @Pattern(regexp = Validation.EMAIL) String email) {
}
