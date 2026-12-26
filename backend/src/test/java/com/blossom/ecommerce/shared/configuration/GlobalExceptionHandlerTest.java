package com.blossom.ecommerce.shared.configuration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.shared.exceptions.ConflictException;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import com.blossom.ecommerce.shared.exceptions.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void reportsInvalidBodyFields() throws Exception {
        mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "quantity")));
    }

    @Test
    void reportsInvalidRequestParameters() throws Exception {
        mockMvc.perform(get("/parameter").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());
    }

    @Test
    void reportsBodyFieldsWhenMethodValidationApplies() throws Exception {
        mockMvc.perform(post("/body-and-parameter").param("page", "-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "page")));
    }

    @Test
    void hidesConversionDetailsOfBoundFields() throws Exception {
        mockMvc.perform(get("/model").param("name", "a").param("quantity", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("quantity"))
                .andExpect(jsonPath("$.errors[0].message").value("Invalid value"));
    }

    @Test
    void rejectsMalformedBody() throws Exception {
        mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rejectsParameterTypeMismatch() throws Exception {
        mockMvc.perform(get("/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @ParameterizedTest
    @CsvSource({
        "/domain, 400, Broken rule",
        "/not-found, 404, Missing item",
        "/conflict, 409, Duplicate item"
    })
    void mapsDomainExceptions(String path, int expectedStatus, String detail) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.detail").value(detail));
    }

    @Test
    void mapsIdempotencyKeyReusedToUnprocessableContentWithItsDetail() throws Exception {
        mockMvc.perform(get("/idempotency-reused"))
                .andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value("The Idempotency-Key was already used for an order with "
                        + "different products or quantities"));
    }

    @Test
    void mapsOptimisticLockingFailureToConflict() throws Exception {
        mockMvc.perform(get("/stale"))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("secret"))));
    }

    @ParameterizedTest
    @CsvSource({"/unexpected", "/unwritable"})
    void hidesInternalDetailsOfServerErrors(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void leavesSecurityExceptionsToTheFilters() {
        assertThatThrownBy(() -> mockMvc.perform(get("/denied")))
                .hasRootCauseInstanceOf(AccessDeniedException.class);
    }

    @Test
    void keepsMethodNotAllowedStatus() throws Exception {
        mockMvc.perform(post("/domain")).andExpect(status().isMethodNotAllowed());
    }

    record Payload(@NotBlank String name, @Positive int quantity) {
    }

    @RestController
    static class FailingController {

        @PostMapping("/body")
        void body(@Valid @RequestBody Payload payload) {
        }

        @GetMapping("/parameter")
        void parameter(@RequestParam @Min(0) int page) {
        }

        @PostMapping("/body-and-parameter")
        void bodyAndParameter(@Valid @RequestBody Payload payload, @RequestParam @Min(0) int page) {
        }

        @GetMapping("/model")
        void model(@Valid @ModelAttribute Payload payload) {
        }

        @GetMapping("/items/{id}")
        void item(@PathVariable Long id) {
        }

        @GetMapping("/domain")
        void domain() {
            throw new DomainException("Broken rule");
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new NotFoundException("Missing item");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Duplicate item");
        }

        @GetMapping("/denied")
        void denied() {
            throw new AccessDeniedException("Denied");
        }

        @GetMapping("/idempotency-reused")
        void idempotencyKeyReused() {
            throw new IdempotencyKeyReusedException();
        }

        @GetMapping("/stale")
        void stale() {
            throw new OptimisticLockingFailureException("secret");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret");
        }

        @GetMapping("/unwritable")
        void unwritable() {
            throw new HttpMessageNotWritableException("secret");
        }
    }
}
