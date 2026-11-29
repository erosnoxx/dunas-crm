package com.crm.web.registry.requests;

import com.crm.registry.application.services.schemas.PriceBandInput;
import com.crm.registry.application.services.schemas.PriceGroupInput;
import com.crm.registry.application.services.schemas.PricingInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Preço do serviço no corpo da requisição: {@code kind} {@code FLAT} (com {@code price}) ou
 * {@code TABLE} (com {@code groups}). Qual dos dois campos é exigido por {@code kind} é regra do
 * use case; aqui só o que vale para qualquer preço.
 */
public record PricingRequest(
        @NotBlank(message = "é obrigatório") String kind,
        String price,
        List<@NotNull(message = "é obrigatório") @Valid GroupRequest> groups
) {

    /** Grupo da tabela: um tipo de equipamento, a unidade dos limites e as faixas em ordem crescente. */
    public record GroupRequest(
            @NotNull(message = "é obrigatório") UUID typeId,
            @NotBlank(message = "é obrigatório") String unit,
            @NotNull(message = "é obrigatório") List<@NotNull(message = "é obrigatório") @Valid BandRequest> bands,
            String openBandPrice
    ) {
    }

    /** Faixa fechada: limite superior (incluso) e preço. */
    public record BandRequest(
            @NotBlank(message = "é obrigatório") String upperLimit,
            @NotBlank(message = "é obrigatório") String price
    ) {
    }

    public PricingInput toInput() {
        return new PricingInput(
                kind,
                price,
                groups == null ? null : groups.stream().map(PricingRequest::toInput).toList()
        );
    }

    private static PriceGroupInput toInput(GroupRequest group) {
        return new PriceGroupInput(
                group.typeId(),
                group.unit(),
                group.bands().stream().map(band -> new PriceBandInput(band.upperLimit(), band.price())).toList(),
                group.openBandPrice()
        );
    }
}
