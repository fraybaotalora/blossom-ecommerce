package com.blossom.ecommerce.product.controller;

import com.blossom.ecommerce.product.controller.dto.ProductRequest;
import com.blossom.ecommerce.product.controller.dto.ProductResponse;
import com.blossom.ecommerce.product.controller.dto.ProductSearchRequest;
import com.blossom.ecommerce.product.controller.mapper.ProductDtoMapper;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.service.CreateProductService;
import com.blossom.ecommerce.product.service.DeleteProductService;
import com.blossom.ecommerce.product.service.GetProductService;
import com.blossom.ecommerce.product.service.SearchProductsService;
import com.blossom.ecommerce.product.service.UpdateProductService;
import com.blossom.ecommerce.shared.security.SecurityConfiguration;
import com.blossom.ecommerce.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/** Who may call each operation is set by the URL rules in the security configuration. */
@Tag(name = "Products")
@RestController
@RequestMapping(path = ProductController.PATH, produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ProductController {

    static final String PATH = "/api/products";
    private static final String ID_PATH = "/{id}";

    private final SearchProductsService searchProductsService;
    private final GetProductService getProductService;
    private final CreateProductService createProductService;
    private final UpdateProductService updateProductService;
    private final DeleteProductService deleteProductService;
    private final ProductDtoMapper mapper;

    @Operation(summary = "Search products",
            description = "Lists the active products that meet every given filter, ordered by name. "
                    + "The download URL is never returned.")
    // Public: overrides the global requirement of a token.
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "A page of products, empty if none match",
            useReturnTypeSchema = true)
    @InvalidInputResponse
    @GetMapping
    public PageResponse<ProductResponse> search(@ParameterObject @Valid ProductSearchRequest request) {
        return PageResponse.from(
                searchProductsService.search(mapper.toFilter(request), mapper.toPageQuery(request)),
                mapper::toPublicResponse);
    }

    @Operation(summary = "Get a product", description = "The download URL is only returned to administrators.")
    // Public: overrides the global requirement of a token.
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Product found", useReturnTypeSchema = true)
    @InvalidInputResponse
    @NotFoundResponse
    @GetMapping(ID_PATH)
    public ProductResponse get(@PathVariable Long id, HttpServletRequest request) {
        Product product = getProductService.get(id);
        return request.isUserInRole(SecurityConfiguration.ADMIN_ROLE)
                ? mapper.toAdminResponse(product)
                : mapper.toPublicResponse(product);
    }

    @Operation(summary = "Create a product")
    @ApiResponse(responseCode = "201", description = "Product created", useReturnTypeSchema = true)
    @InvalidInputResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        // Only administrators reach the write operations, so their responses are complete.
        ProductResponse product = mapper.toAdminResponse(
                createProductService.create(mapper.toCreateCommand(request)));
        URI location = UriComponentsBuilder.fromPath(PATH).path(ID_PATH).build(product.id());
        return ResponseEntity.created(location).body(product);
    }

    @Operation(summary = "Replace a product", description = "The type of a product cannot be changed.")
    @ApiResponse(responseCode = "200", description = "Product updated", useReturnTypeSchema = true)
    @InvalidInputResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @NotFoundResponse
    @ApiResponse(responseCode = "409", description = "Different type, or modified by another request",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping(ID_PATH)
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return mapper.toAdminResponse(updateProductService.update(mapper.toUpdateCommand(id, request)));
    }

    @Operation(summary = "Delete a product", description = "The product is deactivated and no longer shown.")
    @ApiResponse(responseCode = "204", description = "Product deleted", content = @Content)
    @InvalidInputResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @NotFoundResponse
    @ApiResponse(responseCode = "409", description = "Modified by another request",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping(ID_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        deleteProductService.delete(id);
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    private @interface InvalidInputResponse {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "401", description = "Missing or invalid token",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    private @interface UnauthorizedResponse {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "403", description = "The role is not ADMIN",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    private @interface ForbiddenResponse {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "404", description = "Unknown or deleted product",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    private @interface NotFoundResponse {
    }
}
