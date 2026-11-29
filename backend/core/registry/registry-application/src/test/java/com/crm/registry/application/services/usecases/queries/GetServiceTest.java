package com.crm.registry.application.services.usecases.queries;

import com.crm.registry.application.services.contracts.readers.ServiceReader;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.registry.domain.services.enums.ServiceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GetService")
class GetServiceTest {

    private ServiceReader reader;
    private GetService getService;

    private final UUID id = UUID.randomUUID();
    private final ServiceDetail detail =
            new ServiceDetail(id, "Visita técnica", ServiceStatus.ACTIVE, "FLAT", new BigDecimal("150.00"), List.of());

    @BeforeEach
    void setUp() {
        reader = mock(ServiceReader.class);
        getService = new GetService(reader);
    }

    @Test
    @DisplayName("os três papéis leem o detalhe")
    void everyRoleReads() {
        when(reader.findDetail(id)).thenReturn(Optional.of(detail));

        for (var actor : List.of(ADMINISTRATOR, COMMERCIAL, TECHNICIAN))
            assertThat(getService.execute(new GetService.Params(actor, id))).isSameAs(detail);
    }

    @Test
    @DisplayName("id inexistente é service_not_found")
    void notFound() {
        when(reader.findDetail(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> getService.execute(new GetService.Params(ADMINISTRATOR, id)))
                .satisfies(applicationCode("service_not_found"));
    }

    @Test
    @DisplayName("ator nulo falha na primeira linha")
    void nullActorFails() {
        assertThatThrownBy(() -> getService.execute(new GetService.Params(null, id)))
                .isInstanceOf(NullPointerException.class);
    }
}
