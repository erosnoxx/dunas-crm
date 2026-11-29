package com.crm.registry.application.services.schemas;

import java.util.List;

/**
 * Preço como chega da requisição.
 *
 * @param kind   {@code FLAT} ou {@code TABLE}
 * @param price  valor em reais (só no preço único)
 * @param groups grupos por tipo de equipamento (só na tabela)
 */
public record PricingInput(
        String kind,
        String price,
        List<PriceGroupInput> groups
) {
}
