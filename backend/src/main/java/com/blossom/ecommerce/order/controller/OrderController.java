package com.blossom.ecommerce.order.controller;

import com.blossom.ecommerce.order.controller.dto.CreateOrderRequest;
import com.blossom.ecommerce.order.controller.dto.OrderHistoryRequest;
import com.blossom.ecommerce.order.controller.dto.OrderResponse;
import com.blossom.ecommerce.order.controller.mapper.OrderDtoMapper;
import com.blossom.ecommerce.order.service.CreateOrderService;
import com.blossom.ecommerce.order.service.GetMyOrdersService;
import com.blossom.ecommerce.shared.web.InvalidInputResponse;
import com.blossom.ecommerce.shared.web.PageResponse;
import com.blossom.ecommerce.shared.web.UnauthorizedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Every operation acts for the user of the token, never for one named in the request. */
@Tag(name = "Orders")
@RestController
@RequestMapping(path = "/api/orders", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class OrderController {

    private final CreateOrderService createOrderService;
    private final GetMyOrdersService getMyOrdersService;
    private final OrderDtoMapper mapper;

    @Operation(summary = "Place an order",
            description = "Buys the given products at their current price and takes the units out of the stock. "
                    + "Either the whole order is placed or nothing changes. To retry safely, repeat "
                    + "the Idempotency-Key: with the same products and quantities it returns the original "
                    + "order, with the same 201, and buys nothing.")
    @ApiResponse(responseCode = "201", description = "Order placed, or the one already placed with this key",
            useReturnTypeSchema = true)
    @InvalidInputResponse
    @UnauthorizedResponse
    @ApiResponse(responseCode = "409", description = "A product is not available or does not have enough stock",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422",
            description = "The Idempotency-Key was already used for other products or quantities",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request,
            @Parameter(description = "A new UUID for each purchase, repeated only to retry that purchase")
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @AuthenticationPrincipal Jwt token) {
        return mapper.toResponse(createOrderService.create(
                mapper.toCommand(request, userId(token), idempotencyKey)));
    }

    @Operation(summary = "List my orders", description = "The orders of the user of the token, newest first.")
    @ApiResponse(responseCode = "200", description = "A page of orders, empty if there are none",
            useReturnTypeSchema = true)
    @InvalidInputResponse
    @UnauthorizedResponse
    @GetMapping("/me")
    public PageResponse<OrderResponse> mine(@ParameterObject @Valid OrderHistoryRequest request,
            @AuthenticationPrincipal Jwt token) {
        return PageResponse.from(getMyOrdersService.get(userId(token), mapper.toPageQuery(request)),
                mapper::toResponse);
    }

    /** The token is issued with the user id as its subject. */
    private static Long userId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
