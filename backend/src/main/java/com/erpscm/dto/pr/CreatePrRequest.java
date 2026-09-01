package com.erpscm.dto.pr;

import com.erpscm.validation.AtLeastOneLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

@AtLeastOneLine
public record CreatePrRequest(
        String justification,
        @NotEmpty @Valid List<CreatePrLineRequest> lines
) {
}
