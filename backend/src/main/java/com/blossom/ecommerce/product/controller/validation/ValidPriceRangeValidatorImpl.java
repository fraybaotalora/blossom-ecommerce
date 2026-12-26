package com.blossom.ecommerce.product.controller.validation;

import com.blossom.ecommerce.product.controller.dto.ProductSearchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** The violation is reported on the maximum price. */
public class ValidPriceRangeValidatorImpl implements ConstraintValidator<ValidPriceRange, ProductSearchRequest> {

    private static final String MAX_PRICE = "maxPrice";

    @Override
    public boolean isValid(ProductSearchRequest request, ConstraintValidatorContext context) {
        if (request == null || request.minPrice() == null || request.maxPrice() == null
                || request.minPrice().compareTo(request.maxPrice()) <= 0) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(MAX_PRICE)
                .addConstraintViolation();
        return false;
    }
}
