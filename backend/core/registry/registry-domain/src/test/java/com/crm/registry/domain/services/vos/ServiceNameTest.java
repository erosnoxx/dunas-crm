package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ServiceName")
class ServiceNameTest {

    @Test
    @DisplayName("aceita de 2 a 80 caracteres")
    void acceptsTheLimits() {
        assertThat(ServiceName.of("ab").getValue()).isEqualTo("ab");
        assertThat(ServiceName.of("a".repeat(80)).getValue()).hasSize(80);
    }

    @Test
    @DisplayName("recusa 1 e 81 caracteres")
    void rejectsOutsideTheLimits() {
        assertThatThrownBy(() -> ServiceName.of("a")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ServiceName.of("a".repeat(81))).isInstanceOf(ValidationException.class);
    }
}
