package com.crm.registry.application.services.schemas;

import java.util.List;
import java.util.UUID;

/**
 * Grupo da tabela de preço como chega da requisição.
 *
 * @param typeId        tipo de equipamento
 * @param unit          unidade em que os limites foram digitados
 * @param bands         faixas fechadas, em ordem crescente do limite
 * @param openBandPrice preço acima do último limite; nulo = sem faixa aberta
 */
public record PriceGroupInput(
        UUID typeId,
        String unit,
        List<PriceBandInput> bands,
        String openBandPrice
) {
}
