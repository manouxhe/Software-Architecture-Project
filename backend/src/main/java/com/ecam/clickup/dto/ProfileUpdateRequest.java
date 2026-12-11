package com.ecam.clickup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 30) String pseudo,
        String anneeEtudes
) {
}
