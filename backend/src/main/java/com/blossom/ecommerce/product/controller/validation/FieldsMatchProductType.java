package com.blossom.ecommerce.product.controller.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Requires the fields of the product type and rejects those of the other one. */
@Documented
@Constraint(validatedBy = FieldsMatchProductTypeValidatorImpl.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FieldsMatchProductType {

    String message() default "does not match the product type";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
