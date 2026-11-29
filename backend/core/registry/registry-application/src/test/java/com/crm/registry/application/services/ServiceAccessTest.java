package com.crm.registry.application.services;

import com.crm.common.application.exceptions.ForbiddenException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ServiceAccess")
class ServiceAccessTest {

    @Test
    @DisplayName("Administrador e Comercial editam serviços")
    void administratorAndCommercialMayEdit() {
        assertThatCode(() -> ServiceAccess.requireEditor(ADMINISTRATOR)).doesNotThrowAnyException();
        assertThatCode(() -> ServiceAccess.requireEditor(COMMERCIAL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Técnico recebe forbidden")
    void technicianIsForbidden() {
        assertThatThrownBy(() -> ServiceAccess.requireEditor(TECHNICIAN))
                .isInstanceOf(ForbiddenException.class)
                .satisfies(applicationCode("forbidden"));
    }

    @Test
    @DisplayName("os três papéis consultam")
    void everyRoleMayRead() {
        assertThatCode(() -> ServiceAccess.requireReader(ADMINISTRATOR)).doesNotThrowAnyException();
        assertThatCode(() -> ServiceAccess.requireReader(COMMERCIAL)).doesNotThrowAnyException();
        assertThatCode(() -> ServiceAccess.requireReader(TECHNICIAN)).doesNotThrowAnyException();
    }
}
