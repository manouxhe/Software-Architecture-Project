package com.ecam.clickup.dto;

import java.util.List;

import com.ecam.clickup.models.IdeeValidee;

public record TransfertTopResponse(
        List<IdeeValidee> ideesTransferees,
        boolean rapportEnvoye,
        String erreurEmail) {
}