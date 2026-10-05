package com.unimanager.ejb.util;

import com.unimanager.ejb.exception.BusinessException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.util.Set;
import java.util.TreeSet;

/** Validation Bean Validation avec message métier lisible. */
public final class ValidationUtil {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();

    private ValidationUtil() {
    }

    public static void check(Object bean) {
        Validator validator = FACTORY.getValidator();
        Set<ConstraintViolation<Object>> violations = validator.validate(bean);
        if (!violations.isEmpty()) {
            Set<String> messages = new TreeSet<>();
            for (ConstraintViolation<Object> v : violations) {
                messages.add(v.getPropertyPath() + " : " + v.getMessage());
            }
            throw new BusinessException("Données invalides — " + String.join(" ; ", messages));
        }
    }
}
