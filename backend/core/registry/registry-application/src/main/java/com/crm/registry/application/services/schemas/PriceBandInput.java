package com.crm.registry.application.services.schemas;

/**
 * Faixa fechada como chega da requisição.
 *
 * @param upperLimit limite superior, incluso
 * @param price      preço da faixa
 */
public record PriceBandInput(
        String upperLimit,
        String price
) {
}
