package com.blossom.ecommerce.product.controller.validation;

import com.blossom.ecommerce.product.controller.dto.ProductRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.net.URI;
import java.net.URISyntaxException;

/** Each violation is reported on the field that causes it. */
public class FieldsMatchProductTypeValidatorImpl
        implements ConstraintValidator<FieldsMatchProductType, ProductRequest> {

    private static final String STOCK = "stock";
    private static final String WEIGHT = "weight";
    private static final String DOWNLOAD_URL = "downloadUrl";

    private static final String REQUIRED_FOR_PHYSICAL = "is required for a physical product";
    private static final String REQUIRED_FOR_DIGITAL = "is required for a digital product";
    private static final String NOT_FOR_PHYSICAL = "is not allowed for a physical product";
    private static final String NOT_FOR_DIGITAL = "is not allowed for a digital product";
    private static final String NOT_A_WEB_ADDRESS = "must be an http or https URL";

    @Override
    public boolean isValid(ProductRequest request, ConstraintValidatorContext context) {
        // A missing type is reported by its own constraint.
        if (request == null || request.type() == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        return switch (request.type()) {
            case PHYSICAL -> isValidPhysical(request, context);
            case DIGITAL -> isValidDigital(request, context);
        };
    }

    private static boolean isValidPhysical(ProductRequest request, ConstraintValidatorContext context) {
        boolean stockValid = check(request.stock() != null, context, STOCK, REQUIRED_FOR_PHYSICAL);
        boolean urlValid = check(request.downloadUrl() == null, context, DOWNLOAD_URL, NOT_FOR_PHYSICAL);
        return stockValid && urlValid;
    }

    private static boolean isValidDigital(ProductRequest request, ConstraintValidatorContext context) {
        boolean stockValid = check(request.stock() == null, context, STOCK, NOT_FOR_DIGITAL);
        boolean weightValid = check(request.weight() == null, context, WEIGHT, NOT_FOR_DIGITAL);
        boolean urlValid = request.downloadUrl() == null
                ? check(false, context, DOWNLOAD_URL, REQUIRED_FOR_DIGITAL)
                : check(isWebAddress(request.downloadUrl()), context, DOWNLOAD_URL, NOT_A_WEB_ADDRESS);
        return stockValid && weightValid && urlValid;
    }

    private static boolean isWebAddress(String value) {
        try {
            URI uri = new URI(value);
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    /** Adds a violation on the field unless the condition holds, and returns the condition. */
    private static boolean check(boolean condition, ConstraintValidatorContext context, String field,
            String message) {
        if (!condition) {
            context.buildConstraintViolationWithTemplate(message)
                    .addPropertyNode(field)
                    .addConstraintViolation();
        }
        return condition;
    }
}
