package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.ForbiddenException;
import com.crm.registry.application.catalog.contracts.repositories.EquipmentTypeRepository;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.domain.catalog.entities.EquipmentType;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicName;
import com.crm.registry.domain.catalog.vos.TypeName;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.TablePricing;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static com.crm.registry.application.services.ServiceFixtures.FLAT_350;
import static com.crm.registry.application.services.ServiceFixtures.table;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("UpdateService")
class UpdateServiceTest {

    private ServiceRepository repository;
    private EquipmentTypeRepository typeRepository;
    private UpdateService updateService;

    private final EquipmentType type = EquipmentType.register(
            TypeName.of("Ar-condicionado"),
            CharacteristicName.of("Capacidade"),
            MeasurementUnit.BTU_PER_HOUR,
            true
    );
    private final Service service = Service.register(ServiceName.of("Instalação"), new FlatPricing(ServicePrice.of("100")));

    @BeforeEach
    void setUp() {
        repository = mock(ServiceRepository.class);
        typeRepository = mock(EquipmentTypeRepository.class);

        when(repository.findById(service.getId())).thenReturn(Optional.of(service));
        when(typeRepository.findById(type.getId())).thenReturn(Optional.of(type));

        updateService = new UpdateService(repository, typeRepository);
    }

    private UpdateService.Params params(String name, com.crm.registry.application.services.schemas.PricingInput pricing) {
        return new UpdateService.Params(ADMINISTRATOR, service.getId(), name, pricing);
    }

    @Test
    @DisplayName("troca nome e preço e salva")
    void updatesAndSaves() {
        updateService.execute(params("Manutenção", table(type.getId())));

        assertThat(service.getName()).isEqualTo(ServiceName.of("Manutenção"));
        assertThat(service.getPricing()).isInstanceOf(TablePricing.class);
        verify(repository).save(service);
    }

    @Test
    @DisplayName("trocar de tabela para preço único grava só o preço único")
    void tableToFlat() {
        updateService.execute(params("Instalação", table(type.getId())));
        updateService.execute(params("Instalação", FLAT_350));

        assertThat(service.getPricing()).isEqualTo(new FlatPricing(ServicePrice.of("350")));
    }

    @Test
    @DisplayName("Técnico recebe forbidden e nenhum repository é tocado")
    void technicianIsForbidden() {
        assertThatThrownBy(() -> updateService.execute(
                new UpdateService.Params(TECHNICIAN, service.getId(), "Instalação", FLAT_350)))
                .isInstanceOf(ForbiddenException.class)
                .satisfies(applicationCode("forbidden"));

        verifyNoInteractions(repository, typeRepository);
    }

    @Test
    @DisplayName("serviço inexistente com nome inválido é 400: o formato vem antes de existe")
    void formatBeforeExistence() {
        var unknown = UUID.randomUUID();

        assertThatThrownBy(() -> updateService.execute(new UpdateService.Params(ADMINISTRATOR, unknown, "a", FLAT_350)))
                .isInstanceOf(com.crm.common.domain.exceptions.ValidationException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("serviço inexistente é service_not_found")
    void notFound() {
        var unknown = UUID.randomUUID();
        when(repository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> updateService.execute(new UpdateService.Params(ADMINISTRATOR, unknown, "Instalação", FLAT_350)))
                .satisfies(applicationCode("service_not_found"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("serviço desativado é service_deactivated")
    void deactivated() {
        service.deactivate();

        assertThatThrownBy(() -> updateService.execute(params("Instalação", FLAT_350)))
                .satisfies(domainCode("service_deactivated"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("tipo novo desativado é type_deactivated")
    void newDeactivatedType() {
        type.deactivate();

        assertThatThrownBy(() -> updateService.execute(params("Instalação", table(type.getId()))))
                .satisfies(domainCode("type_deactivated"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("tipo novo inexistente é type_not_found")
    void newUnknownType() {
        assertThatThrownBy(() -> updateService.execute(params("Instalação", table(UUID.randomUUID()))))
                .satisfies(applicationCode("type_not_found"));
    }

    @Test
    @DisplayName("tipo que já estava na tabela e hoje está desativado continua aceito")
    void existingTypeStaysAcceptedWhenDeactivated() {
        updateService.execute(params("Instalação", table(type.getId())));
        type.deactivate();

        updateService.execute(params("Instalação", table(type.getId())));

        verify(repository, org.mockito.Mockito.times(2)).save(service);
    }

    @Test
    @DisplayName("o próprio serviço fica fora da checagem de nome")
    void ownNameDoesNotConflict() {
        updateService.execute(params("INSTALAÇÃO", FLAT_350));

        verify(repository).existsByName(ServiceName.of("INSTALAÇÃO"), service.getId());
        verify(repository).save(service);
    }

    @Test
    @DisplayName("nome de outro serviço é service_name_taken")
    void nameTaken() {
        when(repository.existsByName(ServiceName.of("Outro"), service.getId())).thenReturn(true);

        assertThatThrownBy(() -> updateService.execute(params("Outro", FLAT_350)))
                .satisfies(applicationCode("service_name_taken"));

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("a ordem é papel, formato, existe, tipos, regra do aggregate e nome")
    void checkOrder() {
        service.deactivate();
        type.deactivate();
        when(repository.existsByName(any(), any())).thenReturn(true);

        // serviço desativado e tipo novo desativado: o tipo vem antes da regra do aggregate
        assertThatThrownBy(() -> updateService.execute(params("Instalação", table(type.getId()))))
                .satisfies(domainCode("type_deactivated"));

        // sem tipo problemático, a regra do aggregate vem antes do nome
        assertThatThrownBy(() -> updateService.execute(params("Instalação", FLAT_350)))
                .satisfies(domainCode("service_deactivated"));

        verify(repository, never()).existsByName(any(), any());
    }
}
