package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TypePriceTable")
class TypePriceTableTest {

    private static final UUID TYPE = UUID.randomUUID();
    private static final MeasurementUnit BTU = MeasurementUnit.BTU_PER_HOUR;

    static PriceBand band(String limit, String price) {
        return new PriceBand(CharacteristicAmount.of(limit), ServicePrice.of(price));
    }

    private static TypePriceTable table(ServicePrice open, PriceBand... bands) {
        return TypePriceTable.of(TYPE, BTU, List.of(bands), open);
    }

    private static TypePriceTable standard(ServicePrice open) {
        return table(open, band("12000", "300"), band("18000", "400"), band("24000", "500"));
    }

    private static void assertFailsWith(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.getCode()).contains(code));
    }

    @Test
    @DisplayName("aceita limites crescentes")
    void acceptsAscendingLimits() {
        assertThat(standard(null).bands()).hasSize(3);
    }

    @Test
    @DisplayName("recusa limite igual ao anterior")
    void rejectsEqualLimits() {
        assertFailsWith(() -> table(null, band("12000", "300"), band("12000", "400")), "price_band_not_ascending");
    }

    @Test
    @DisplayName("recusa limite menor que o anterior")
    void rejectsDescendingLimits() {
        assertFailsWith(() -> table(null, band("18000", "300"), band("12000", "400")), "price_band_not_ascending");
    }

    @Test
    @DisplayName("recusa grupo sem faixa fechada")
    void rejectsNoBands() {
        assertFailsWith(
                () -> TypePriceTable.of(TYPE, BTU, List.of(), ServicePrice.of("900")),
                "price_table_type_without_bands"
        );
    }

    @Test
    @DisplayName("aceita um limite só com faixa aberta")
    void acceptsOneBandWithOpenBand() {
        var table = table(ServicePrice.of("900"), band("12000", "300"));

        assertThat(table.priceFor(BTU, CharacteristicAmount.of("99999"))).contains(ServicePrice.of("900"));
    }

    @Test
    @DisplayName("o valor igual ao limite cai na faixa daquele limite")
    void limitIsInclusive() {
        assertThat(standard(null).priceFor(BTU, CharacteristicAmount.of("12000"))).contains(ServicePrice.of("300"));
        assertThat(standard(null).priceFor(BTU, CharacteristicAmount.of("1"))).contains(ServicePrice.of("300"));
    }

    @Test
    @DisplayName("logo acima do limite cai na próxima faixa")
    void justAboveFallsInTheNextBand() {
        assertThat(standard(null).priceFor(BTU, CharacteristicAmount.of("12000.001"))).contains(ServicePrice.of("400"));
        assertThat(standard(null).priceFor(BTU, CharacteristicAmount.of("24000"))).contains(ServicePrice.of("500"));
    }

    @Test
    @DisplayName("acima do último limite: sem faixa aberta não tem preço, com faixa aberta vale a dela")
    void aboveTheLastLimit() {
        var amount = CharacteristicAmount.of("24000.001");

        assertThat(standard(null).priceFor(BTU, amount)).isEmpty();
        assertThat(standard(ServicePrice.of("800")).priceFor(BTU, amount)).contains(ServicePrice.of("800"));
    }

    @Test
    @DisplayName("unidade atual diferente da guardada ou valor ausente: sem preço")
    void staleUnitOrMissingAmount() {
        var table = standard(ServicePrice.of("800"));

        assertThat(table.priceFor(MeasurementUnit.KILOWATT, CharacteristicAmount.of("1"))).isEmpty();
        assertThat(table.priceFor(BTU, null)).isEmpty();
    }
}
