package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.ConflictException;
import com.crm.common.application.exceptions.ForbiddenException;
import com.crm.registry.application.catalog.contracts.repositories.EquipmentTypeRepository;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.domain.catalog.entities.EquipmentType;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicName;
import com.crm.registry.domain.catalog.vos.TypeName;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.domain.services.vos.ServiceName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.Optional;
import java.util.UUID;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static com.crm.registry.application.services.ServiceFixtures.FLAT_350;
import static com.crm.registry.application.services.ServiceFixtures.group;
import static com.crm.registry.application.services.ServiceFixtures.table;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("RegisterService")
class RegisterServiceTest {

    private ServiceRepository repository;
    private EquipmentTypeRepository typeRepository;
    private RegisterService registerService;

    private final EquipmentType type = EquipmentType.register(
            TypeName.of("Ar-condicionado"),
            CharacteristicName.of("Capacidade"),
            MeasurementUnit.BTU_PER_HOUR,
            true
    );

    @BeforeEach
    void setUp() {
        repository = mock(ServiceRepository.class);
        typeRepository = mock(EquipmentTypeRepository.class);

        when(typeRepository.findById(type.getId())).thenReturn(Optional.of(type));

        registerService = new RegisterService(repository, typeRepository);
    }

    private RegisterService.Params params(String name, PricingInput pricing) {
        return new RegisterService.Params(COMMERCIAL, name, pricing);
    }

    @Test
    @DisplayName("salva o serviço ativo com preço único e devolve o id")
    void savesAFlatService() {
        var response = registerService.execute(params("Visita técnica", FLAT_350));

        var saved = ArgumentCaptor.forClass(Service.class);
        verify(repository).save(saved.capture());

        assertThat(response.id()).isEqualTo(saved.getValue().getId());
        assertThat(saved.getValue().getName()).isEqualTo(ServiceName.of("Visita técnica"));
        assertThat(saved.getValue().getStatus()).isEqualTo(ServiceStatus.ACTIVE);
        verifyNoInteractions(typeRepository);
    }

    @Test
    @DisplayName("salva o serviço com tabela de um tipo existente e ativo")
    void savesATableService() {
        registerService.execute(params("Instalação", table(type.getId())));

        verify(repository).save(any());
    }

    @Test
    @DisplayName("Técnico recebe forbidden e nenhum repository é tocado")
    void technicianIsForbidden() {
        assertThatThrownBy(() -> registerService.execute(new RegisterService.Params(TECHNICIAN, "Instalação", FLAT_350)))
                .isInstanceOf(ForbiddenException.class)
                .satisfies(applicationCode("forbidden"));

        verifyNoInteractions(repository, typeRepository);
    }

    @Test
    @DisplayName("nome de 1 caractere é recusado antes de ler o repository")
    void shortNameFailsBeforeAnyRead() {
        assertThatThrownBy(() -> registerService.execute(params("a", FLAT_350)))
                .isInstanceOf(com.crm.common.domain.exceptions.ValidationException.class);

        verifyNoInteractions(repository, typeRepository);
    }

    @Test
    @DisplayName("preço zero é invalid_price")
    void zeroPrice() {
        assertThatThrownBy(() -> registerService.execute(params("Visita", new PricingInput("FLAT", "0", null))))
                .satisfies(domainCode("invalid_price"));

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("limites fora de ordem são price_band_not_ascending, antes de existsByName")
    void bandsOutOfOrder() {
        var pricing = new PricingInput("TABLE", null, java.util.List.of(group(type.getId(), "18000", "12000")));

        assertThatThrownBy(() -> registerService.execute(params("Instalação", pricing)))
                .satisfies(domainCode("price_band_not_ascending"));

        verifyNoInteractions(repository, typeRepository);
    }

    @Test
    @DisplayName("tipo inexistente é type_not_found")
    void typeNotFound() {
        assertThatThrownBy(() -> registerService.execute(params("Instalação", table(UUID.randomUUID()))))
                .satisfies(applicationCode("type_not_found"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("tipo desativado é type_deactivated")
    void typeDeactivated() {
        type.deactivate();

        assertThatThrownBy(() -> registerService.execute(params("Instalação", table(type.getId()))))
                .satisfies(domainCode("type_deactivated"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("nome repetido é service_name_taken")
    void nameTaken() {
        when(repository.existsByName(ServiceName.of("Instalação"), null)).thenReturn(true);

        assertThatThrownBy(() -> registerService.execute(params("Instalação", FLAT_350)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("já existe um serviço com esse nome")
                .satisfies(applicationCode("service_name_taken"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("a ordem é papel, formato, tipo e nome")
    void checkOrder() {
        when(repository.existsByName(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> registerService.execute(params("Instalação", table(UUID.randomUUID()))))
                .satisfies(applicationCode("type_not_found"));

        InOrder order = inOrder(typeRepository, repository);
        order.verify(typeRepository).findById(any());
        order.verify(repository, never()).existsByName(any(), any());
    }
}
