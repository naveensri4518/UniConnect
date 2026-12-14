package com.uniconnect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body for PUT /api/cases/{caseId}/context. A case has exactly three bullets, so at most three can be sent. */
public record UpdateContextRequest(
        @NotEmpty(message = "Send at least one bullet.")
        @Size(max = 3, message = "A case has three context bullets.")
        List<@Valid BulletUpdate> bullets) {
}
