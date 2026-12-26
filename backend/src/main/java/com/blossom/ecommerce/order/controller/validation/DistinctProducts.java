package com.blossom.ecommerce.order.controller.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Rejects a list of order items that asks for the same product more than once. */
@Documented
@Constraint(validatedBy = DistinctProductsValidatorImpl.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface DistinctProducts {

    String message() default "must not repeat a product; send each product once with its total quantity";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
