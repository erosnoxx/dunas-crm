package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TablePricing")
class TablePricingTest {

    private static TypePriceTable group(UUID typeId) {
        return TypePriceTable.of(
                typeId,
                MeasurementUnit.BTU_PER_HOUR,
                List.of(TypePriceTableTest.band("12000", "300")),
                null
        );
    }

    @Test
    @DisplayName("recusa tabela sem grupo")
    void rejectsEmpty() {
        assertThatThrownBy(() -> TablePricing.of(List.of()))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.getCode()).contains("price_table_empty"));
    }

    @Test
    @DisplayName("recusa o mesmo tipo duas vezes")
    void rejectsDuplicatedType() {
        var type = UUID.randomUUID();

        assertThatThrownBy(() -> TablePricing.of(List.of(group(type), group(type))))
                .isInstanceOfSatisfying(
                        DomainException.class,
                        e -> assertThat(e.getCode()).contains("price_table_type_duplicated")
                );
    }

    @Test
    @DisplayName("aceita dois tipos diferentes")
    void acceptsDistinctTypes() {
        assertThat(TablePricing.of(List.of(group(UUID.randomUUID()), group(UUID.randomUUID()))).groups()).hasSize(2);
    }
}
