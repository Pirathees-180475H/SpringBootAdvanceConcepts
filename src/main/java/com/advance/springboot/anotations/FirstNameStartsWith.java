package com.advance.springboot.anotations;

import com.advance.springboot.utils.FirstNameStartsWithValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = FirstNameStartsWithValidator.class)
@Target({ElementType.METHOD,ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface FirstNameStartsWith {

    char value() default 'p';

    String message() default "Invalid first name starts with";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
