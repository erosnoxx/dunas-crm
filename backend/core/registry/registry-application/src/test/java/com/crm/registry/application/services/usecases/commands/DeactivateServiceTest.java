package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.ForbiddenException;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("DeactivateService")
class DeactivateServiceTest {

    private ServiceRepository repository;
    private DeactivateService deactivateService;

    private final Service service = Service.register(ServiceName.of("Instalação"), new FlatPricing(ServicePrice.of("100")));

    @BeforeEach
    void setUp() {
        repository = mock(ServiceRepository.class);
        when(repository.findById(service.getId())).thenReturn(Optional.of(service));

        deactivateService = new DeactivateService(repository);
    }

    @Test
    @DisplayName("desativa e salva")
    void deactivatesAndSaves() {
        deactivateService.execute(new DeactivateService.Params(COMMERCIAL, service.getId()));

        assertThat(service.getStatus()).isEqualTo(ServiceStatus.DEACTIVATED);
        verify(repository).save(service);
    }

    @Test
    @DisplayName("Técnico recebe forbidden e o repository não é tocado")
    void technicianIsForbidden() {
        assertThatThrownBy(() -> deactivateService.execute(new DeactivateService.Params(TECHNICIAN, service.getId())))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("serviço inexistente é service_not_found")
    void notFound() {
        var unknown = UUID.randomUUID();
        when(repository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deactivateService.execute(new DeactivateService.Params(ADMINISTRATOR, unknown)))
                .satisfies(applicationCode("service_not_found"));
    }

    @Test
    @DisplayName("já desativado é service_deactivated")
    void alreadyDeactivated() {
        service.deactivate();

        assertThatThrownBy(() -> deactivateService.execute(new DeactivateService.Params(ADMINISTRATOR, service.getId())))
                .satisfies(domainCode("service_deactivated"));

        verify(repository, never()).save(any());
    }
}
