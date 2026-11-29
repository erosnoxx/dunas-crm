package com.crm.registry.application.services.schemas;

import com.crm.registry.domain.catalog.enums.MeasurementUnit;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Grupo da tabela de preço de um tipo de equipamento.
 *
 * @param unit        unidade guardada com os limites
 * @param currentUnit unidade atual da característica do tipo
 * @param stale       {@code unit} difere de {@code currentUnit}: a tabela está desatualizada (ADR-8)
 */
public record PriceGroupView(
        UUID typeId,
        String typeName,
        String characteristicName,
        MeasurementUnit unit,
        MeasurementUnit currentUnit,
        boolean stale,
        List<PriceBandView> bands,
        BigDecimal openBandPrice
) {
}
