package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ServicePrice")
class ServicePriceTest {

    @ParameterizedTest(name = "aceita {0}")
    @DisplayName("aceita valores positivos com até 2 casas")
    @ValueSource(strings = {"350.00", "0.01", "350", "1200.5"})
    void accepts(String text) {
        assertThat(ServicePrice.of(text).amount()).isEqualByComparingTo(new BigDecimal(text));
    }

    @ParameterizedTest(name = "recusa {0}")
    @DisplayName("recusa zero, negativo, mais de 2 casas, texto e nulo")
    @NullSource
    @ValueSource(strings = {"0", "0.00", "-1", "10.001", "abc", ""})
    void rejects(String text) {
        assertThatThrownBy(() -> ServicePrice.of(text))
                .isInstanceOfSatisfying(ValidationException.class, e -> {
                    assertThat(e.getCode()).contains("invalid_price");
                    assertThat(e.getMessage()).isEqualTo("o preço precisa ser maior que zero, com até 2 casas decimais");
                });
    }

    @Test
    @DisplayName("é igual por valor")
    void equalsByValue() {
        assertThat(ServicePrice.of("350")).isEqualTo(ServicePrice.of(new BigDecimal("350.00")));
    }
}
