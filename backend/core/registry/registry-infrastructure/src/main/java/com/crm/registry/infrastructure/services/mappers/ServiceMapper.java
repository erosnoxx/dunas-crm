package com.crm.registry.infrastructure.services.mappers;

import com.crm.common.infrastructure.persistence.repositories.EntityMapper;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.PriceBand;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.ServicePricing;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;
import com.crm.registry.infrastructure.services.persistence.entities.ServiceEntity;
import com.crm.registry.infrastructure.services.persistence.entities.ServicePriceBandEntity;
import com.crm.registry.infrastructure.services.persistence.entities.ServicePriceGroupEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Converte {@link Service} em {@link ServiceEntity} e de volta. A tabela de preço é recriada a cada
 * conversão: grupos e faixas saem com ids novos e sem versão, porque o preço é objeto de valor,
 * substituído inteiro, e não entidade editada. Os grupos voltam ordenados por tipo, que é
 * determinístico; a ordem de exibição é da leitura.
 */
public class ServiceMapper implements EntityMapper<Service, ServiceEntity> {

    static final String FLAT = "FLAT";
    static final String TABLE = "TABLE";

    @Override
    public Service toDomain(ServiceEntity entity) {
        return Service.reconstitute(
                entity.getId(),
                entity.getVersion(),
                ServiceName.of(entity.getName()),
                entity.getStatus(),
                pricing(entity)
        );
    }

    @Override
    public ServiceEntity toPersistence(Service service) {
        var entity = new ServiceEntity();

        entity.setId(service.getId());
        entity.setVersion(service.getVersion().orElse(null));
        entity.setName(service.getName().getValue());
        entity.setStatus(service.getStatus());

        switch (service.getPricing()) {
            case FlatPricing flat -> {
                entity.setPricingKind(FLAT);
                entity.setFlatPrice(flat.price().amount());
            }
            case TablePricing table -> {
                entity.setPricingKind(TABLE);
                entity.setGroups(new HashSet<>(table.groups().stream().map(this::toPersistence).toList()));
            }
        }

        return entity;
    }

    private ServicePricing pricing(ServiceEntity entity) {
        if (FLAT.equals(entity.getPricingKind()))
            return new FlatPricing(ServicePrice.of(entity.getFlatPrice()));

        return TablePricing.of(entity.getGroups().stream()
                .sorted(Comparator.comparing(ServicePriceGroupEntity::getTypeId))
                .map(this::toDomain)
                .toList());
    }

    private TypePriceTable toDomain(ServicePriceGroupEntity group) {
        return TypePriceTable.of(
                group.getTypeId(),
                group.getUnit(),
                group.getBands().stream()
                        .map(band -> new PriceBand(
                                CharacteristicAmount.of(band.getUpperLimit()),
                                ServicePrice.of(band.getPrice())
                        ))
                        .toList(),
                group.getOpenBandPrice() == null ? null : ServicePrice.of(group.getOpenBandPrice())
        );
    }

    private ServicePriceGroupEntity toPersistence(TypePriceTable table) {
        var group = new ServicePriceGroupEntity();

        group.setId(UUID.randomUUID());
        group.setTypeId(table.typeId());
        group.setUnit(table.unit());
        group.setOpenBandPrice(table.openBandPrice() == null ? null : table.openBandPrice().amount());

        List<ServicePriceBandEntity> bands = new ArrayList<>(IntStream.range(0, table.bands().size())
                .mapToObj(position -> toPersistence(position, table.bands().get(position)))
                .toList());
        group.setBands(bands);

        return group;
    }

    private ServicePriceBandEntity toPersistence(int position, PriceBand band) {
        var entity = new ServicePriceBandEntity();

        entity.setId(UUID.randomUUID());
        entity.setPosition(position);
        entity.setUpperLimit(band.upperLimit().getValue());
        entity.setPrice(band.price().amount());

        return entity;
    }
}
