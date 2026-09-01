package com.erpscm.dto.pr;

import jakarta.validation.constraints.NotBlank;

public record RejectPrRequest(
        @NotBlank String reason
) {
}
