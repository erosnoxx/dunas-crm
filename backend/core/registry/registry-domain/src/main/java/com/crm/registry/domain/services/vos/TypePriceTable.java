package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Faixas de preço de um tipo de equipamento, medidas na {@code unit} em que foram cadastradas.
 *
 * <p>Ao menos uma faixa fechada, com limites estritamente crescentes (sem buraco nem sobreposição).
 * A faixa aberta ({@code openBandPrice}, opcional) vale acima do último limite.
 */
public record TypePriceTable(
        UUID typeId,
        MeasurementUnit unit,
        List<PriceBand> bands,
        ServicePrice openBandPrice
) {

    public TypePriceTable {
        if (bands == null || bands.isEmpty())
            throw new DomainException(
                    "price_table_type_without_bands",
                    "cada tipo da tabela precisa de ao menos uma faixa"
            );

        for (var i = 1; i < bands.size(); i++)
            if (!bands.get(i).upperLimit().isGreaterThan(bands.get(i - 1).upperLimit()))
                throw new DomainException(
                        "price_band_not_ascending",
                        "o limite de cada faixa precisa ser maior que o da anterior"
                );

        bands = List.copyOf(bands);
    }

    public static TypePriceTable of(
            UUID typeId,
            MeasurementUnit unit,
            List<PriceBand> bands,
            ServicePrice openBandPrice
    ) {
        return new TypePriceTable(typeId, unit, bands, openBandPrice);
    }

    /**
     * Preço para um valor da característica: o da primeira faixa cujo limite é maior ou igual ao
     * valor, senão o da faixa aberta. Vazio se a unidade atual difere da guardada (a tabela está
     * desatualizada), se o valor é ausente ou se não há faixa que o cubra.
     */
    public Optional<ServicePrice> priceFor(MeasurementUnit currentUnit, CharacteristicAmount amount) {
        if (currentUnit != unit || amount == null)
            return Optional.empty();

        return bands.stream()
                .filter(band -> band.upperLimit().isGreaterThanOrEqualTo(amount))
                .findFirst()
                .map(PriceBand::price)
                .or(() -> Optional.ofNullable(openBandPrice));
    }
}
