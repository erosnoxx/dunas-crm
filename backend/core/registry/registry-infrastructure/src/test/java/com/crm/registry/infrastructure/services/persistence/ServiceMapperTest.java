package com.crm.registry.infrastructure.services.persistence;

import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.PriceBand;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;
import com.crm.registry.infrastructure.services.mappers.ServiceMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ServiceMapper")
class ServiceMapperTest {

    private final ServiceMapper mapper = new ServiceMapper();

    private static PriceBand band(String limit, String price) {
        return new PriceBand(CharacteristicAmount.of(limit), ServicePrice.of(price));
    }

    @Test
    @DisplayName("ida e volta do preço único preserva todos os campos e a versão")
    void flatRoundTrip() {
        var service = Service.reconstitute(
                UUID.randomUUID(),
                3L,
                ServiceName.of("Visita técnica"),
                ServiceStatus.DEACTIVATED,
                new FlatPricing(ServicePrice.of("150.50"))
        );

        var entity = mapper.toPersistence(service);

        assertThat(entity.getPricingKind()).isEqualTo("FLAT");
        assertThat(entity.getGroups()).isEmpty();

        var back = mapper.toDomain(entity);

        assertThat(back.getId()).isEqualTo(service.getId());
        assertThat(back.getVersion()).contains(3L);
        assertThat(back.getName()).isEqualTo(service.getName());
        assertThat(back.getStatus()).isEqualTo(ServiceStatus.DEACTIVATED);
        assertThat(back.getPricing()).isEqualTo(service.getPricing());
    }

    @Test
    @DisplayName("ida e volta da tabela preserva grupos, faixas na ordem, unidade e faixa aberta")
    void tableRoundTrip() {
        var withOpen = TypePriceTable.of(
                UUID.randomUUID(),
                MeasurementUnit.BTU_PER_HOUR,
                List.of(band("12000", "300"), band("18000", "400"), band("24000", "500")),
                ServicePrice.of("900")
        );
        var withoutOpen = TypePriceTable.of(
                UUID.randomUUID(),
                MeasurementUnit.KILOWATT,
                List.of(band("5", "700")),
                null
        );
        var service = Service.register(ServiceName.of("Instalação"), TablePricing.of(List.of(withOpen, withoutOpen)));

        var entity = mapper.toPersistence(service);

        assertThat(entity.getPricingKind()).isEqualTo("TABLE");
        assertThat(entity.getFlatPrice()).isNull();
        assertThat(entity.getVersion()).isNull();

        var back = (TablePricing) mapper.toDomain(entity).getPricing();

        assertThat(back.groups()).containsExactlyInAnyOrder(withOpen, withoutOpen);
    }

    @Test
    @DisplayName("a tabela sai sempre com ids novos e sem versão")
    void tableIsRebuiltEveryTime() {
        var service = Service.register(
                ServiceName.of("Instalação"),
                TablePricing.of(List.of(TypePriceTable.of(
                        UUID.randomUUID(),
                        MeasurementUnit.KILOWATT,
                        List.of(band("5", "700")),
                        null
                )))
        );

        var first = mapper.toPersistence(service).getGroups().iterator().next();
        var second = mapper.toPersistence(service).getGroups().iterator().next();

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(first.getVersion()).isNull();
        assertThat(first.getBands()).singleElement().satisfies(band -> assertThat(band.getVersion()).isNull());
    }
}
