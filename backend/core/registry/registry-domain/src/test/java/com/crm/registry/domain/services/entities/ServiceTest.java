package com.crm.registry.domain.services.entities;

import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.PriceBand;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Service")
class ServiceTest {

    private static final ServiceName INSTALLATION = ServiceName.of("Instalação");
    private static final UUID TYPE = UUID.randomUUID();
    private static final MeasurementUnit BTU = MeasurementUnit.BTU_PER_HOUR;
    private static final FlatPricing FLAT = new FlatPricing(ServicePrice.of("150"));

    private static TablePricing table(ServicePrice open) {
        var group = TypePriceTable.of(
                TYPE,
                BTU,
                List.of(
                        new PriceBand(CharacteristicAmount.of("12000"), ServicePrice.of("300")),
                        new PriceBand(CharacteristicAmount.of("18000"), ServicePrice.of("400"))
                ),
                open
        );

        return TablePricing.of(List.of(group));
    }

    private static void assertFailsWith(Runnable action, String code, String message) {
        assertThatThrownBy(action::run)
                .isInstanceOf(DomainException.class)
                .satisfies(e -> {
                    assertThat(((DomainException) e).getCode()).contains(code);
                    assertThat(e).hasMessage(message);
                });
    }

    @Test
    @DisplayName("nasce ativo, com id e sem versão")
    void registersActive() {
        var service = Service.register(INSTALLATION, FLAT);

        assertThat(service.getId()).isNotNull();
        assertThat(service.getName()).isEqualTo(INSTALLATION);
        assertThat(service.getStatus()).isEqualTo(ServiceStatus.ACTIVE);
        assertThat(service.getPricing()).isEqualTo(FLAT);
        assertThat(service.getVersion()).isEmpty();
    }

    @Test
    @DisplayName("edita nome e preço juntos")
    void editChangesNameAndPricing() {
        var service = Service.register(INSTALLATION, FLAT);
        var pricing = table(null);

        service.edit(ServiceName.of("Manutenção"), pricing);

        assertThat(service.getName()).isEqualTo(ServiceName.of("Manutenção"));
        assertThat(service.getPricing()).isSameAs(pricing);
    }

    @Test
    @DisplayName("recusa editar um serviço desativado")
    void editOfADeactivatedServiceFails() {
        var service = Service.register(INSTALLATION, FLAT);
        service.deactivate();

        assertFailsWith(() -> service.edit(INSTALLATION, FLAT), "service_deactivated", "este serviço está desativado");
    }

    @Test
    @DisplayName("recusa desativar duas vezes")
    void deactivateTwiceFails() {
        var service = Service.register(INSTALLATION, FLAT);
        service.deactivate();

        assertFailsWith(service::deactivate, "service_deactivated", "este serviço está desativado");
    }

    @Test
    @DisplayName("desativar não muda o preço, e reativar devolve o serviço editável")
    void deactivateKeepsPricingAndReactivateAllowsEdit() {
        var pricing = table(null);
        var service = Service.register(INSTALLATION, pricing);

        service.deactivate();

        assertThat(service.getStatus()).isEqualTo(ServiceStatus.DEACTIVATED);
        assertThat(service.getPricing()).isSameAs(pricing);

        service.reactivate();
        service.edit(ServiceName.of("Outro"), FLAT);

        assertThat(service.isActive()).isTrue();
        assertThat(service.getPricing()).isEqualTo(FLAT);
    }

    @Test
    @DisplayName("recusa reativar um serviço ativo")
    void reactivateOfAnActiveServiceFails() {
        var service = Service.register(INSTALLATION, FLAT);

        assertFailsWith(service::reactivate, "service_not_deactivated", "este serviço não está desativado");
    }

    @Test
    @DisplayName("preço único vale para qualquer tipo, unidade e valor, inclusive ausente")
    void flatPriceFitsEverything() {
        var service = Service.register(INSTALLATION, FLAT);

        assertThat(service.priceFor(UUID.randomUUID(), MeasurementUnit.KILOWATT, null)).contains(FLAT.price());
        assertThat(service.priceFor(TYPE, BTU, CharacteristicAmount.of("1"))).contains(FLAT.price());
    }

    @Test
    @DisplayName("tabela: sem grupo para o tipo não tem preço")
    void tableWithoutGroupForTheType() {
        var service = Service.register(INSTALLATION, table(null));

        assertThat(service.priceFor(UUID.randomUUID(), BTU, CharacteristicAmount.of("12000"))).isEmpty();
    }

    @Test
    @DisplayName("tabela: escolhe a faixa pelo valor, com limite incluso")
    void tablePicksTheBand() {
        var service = Service.register(INSTALLATION, table(null));

        assertThat(service.priceFor(TYPE, BTU, CharacteristicAmount.of("12000"))).contains(ServicePrice.of("300"));
        assertThat(service.priceFor(TYPE, BTU, CharacteristicAmount.of("12000.001"))).contains(ServicePrice.of("400"));
    }

    @Test
    @DisplayName("tabela: acima do último limite, faixa aberta decide")
    void tableAboveTheLastLimit() {
        var amount = CharacteristicAmount.of("18000.001");

        assertThat(Service.register(INSTALLATION, table(null)).priceFor(TYPE, BTU, amount)).isEmpty();
        assertThat(Service.register(INSTALLATION, table(ServicePrice.of("900"))).priceFor(TYPE, BTU, amount))
                .contains(ServicePrice.of("900"));
    }

    @Test
    @DisplayName("tabela: unidade desatualizada ou valor ausente não tem preço")
    void tableWithStaleUnitOrMissingAmount() {
        var service = Service.register(INSTALLATION, table(ServicePrice.of("900")));

        assertThat(service.priceFor(TYPE, MeasurementUnit.KILOWATT, CharacteristicAmount.of("1"))).isEmpty();
        assertThat(service.priceFor(TYPE, BTU, null)).isEmpty();
    }
}
