package org.example.lmsservice.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EgyptianMobileValidator implements ConstraintValidator<EgyptianMobile, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isBlank() || value.matches("01[0125]\\d{8}");
    }
}