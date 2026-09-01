package com.erpscm.validation;

import com.erpscm.dto.pr.CreatePrRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AtLeastOneLineValidator implements ConstraintValidator<AtLeastOneLine, CreatePrRequest> {

    @Override
    public boolean isValid(CreatePrRequest value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.lines() != null && !value.lines().isEmpty();
    }
}
