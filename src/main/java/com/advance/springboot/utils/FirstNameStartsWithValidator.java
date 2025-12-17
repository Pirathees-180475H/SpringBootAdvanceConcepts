package com.advance.springboot.utils;

import com.advance.springboot.anotations.FirstNameStartsWith;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.stereotype.Component;

@Component
public class FirstNameStartsWithValidator
        implements ConstraintValidator<FirstNameStartsWith, Object> {

    private char startsWith;

    @Override
    public void initialize(FirstNameStartsWith annotation) {
        this.startsWith = annotation.value();
    }

    @Override
    public boolean isValid(Object value,
                           ConstraintValidatorContext context) {

        if (value == null) {
            return true;
        }

        // Field-level validation
        if (value instanceof String str) {
            return str.isBlank() || str.charAt(0) == startsWith;
        }

        // Method-level validation (parameters array)
        if (value instanceof Object[] params) {
            for (Object param : params) {
                if (param instanceof String str) {
                    if (!str.isBlank() && str.charAt(0) != startsWith) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}
