package com.blossom.ecommerce.order.controller.validation;

import com.blossom.ecommerce.order.controller.dto.OrderItemRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import java.util.Objects;

/** Missing items and ids are left to their own constraints. */
public class DistinctProductsValidatorImpl implements ConstraintValidator<DistinctProducts, List<OrderItemRequest>> {

    @Override
    public boolean isValid(List<OrderItemRequest> items, ConstraintValidatorContext context) {
        if (items == null) {
            return true;
        }
        List<Long> ids = items.stream()
                .filter(Objects::nonNull)
                .map(OrderItemRequest::productId)
                .filter(Objects::nonNull)
                .toList();
        return ids.stream().distinct().count() == ids.size();
    }
}
