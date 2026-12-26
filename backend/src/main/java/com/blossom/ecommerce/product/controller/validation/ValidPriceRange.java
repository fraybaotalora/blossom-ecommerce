package com.blossom.ecommerce.product.controller.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Rejects a price range whose minimum is greater than its maximum. */
@Documented
@Constraint(validatedBy = ValidPriceRangeValidatorImpl.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPriceRange {

    String message() default "must not be less than minPrice";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
