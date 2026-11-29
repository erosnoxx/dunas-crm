package com.crm.web.registry.requests;

import com.crm.registry.application.services.schemas.PricingInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo de {@code POST /services} e de {@code PUT /services/{id}}: o nome e o preço inteiro. */
public record ServiceRequest(
        @NotBlank(message = "é obrigatório") @Size(min = 2, max = 80, message = "deve ter de 2 a 80 caracteres") String name,
        @NotNull(message = "é obrigatório") @Valid PricingRequest pricing
) {

    /** O preço na forma que o use case lê. */
    public PricingInput toPricing() {
        return pricing.toInput();
    }
}
