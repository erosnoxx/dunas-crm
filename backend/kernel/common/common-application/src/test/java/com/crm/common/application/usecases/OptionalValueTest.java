package com.crm.common.application.usecases;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("OptionalValue")
class OptionalValueTest {

    @Test
    @DisplayName("nulo é ausente")
    void nullIsAbsent() {
        assertNull(OptionalValue.of(null, String::toUpperCase));
    }

    @Test
    @DisplayName("texto passa pela fábrica")
    void textGoesThroughTheFactory() {
        assertEquals("AB", OptionalValue.of("ab", String::toUpperCase));
    }

    @Test
    @DisplayName("texto em branco também passa pela fábrica, que decide se rejeita")
    void blankIsNotSkipped() {
        assertThrows(IllegalArgumentException.class, () -> OptionalValue.of("  ", OptionalValueTest::rejectBlank));
    }

    private static String rejectBlank(String value) {
        if (value.isBlank())
            throw new IllegalArgumentException("blank");

        return value;
    }
}
