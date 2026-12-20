package com.classroom.christmastree.validation;

import com.classroom.christmastree.model.OrnamentOptions;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;

public class OneOfValidator implements ConstraintValidator<OneOf, String> {

    private List<String> allowed;
    private String field;

    @Override
    public void initialize(OneOf annotation) {
        this.allowed = OrnamentOptions.codes(annotation.value());
        this.field = annotation.field();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || allowed.contains(value)) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                        "El campo '" + field + "' debe ser uno de: " + String.join(", ", allowed) + ".")
                .addConstraintViolation();
        return false;
    }
}
