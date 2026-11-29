package com.crm.registry.infrastructure.services.readers;

import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.catalog.schemas.StatusFilter;
import com.crm.registry.application.services.contracts.readers.ServiceReader;
import com.crm.registry.application.services.schemas.PriceBandView;
import com.crm.registry.application.services.schemas.PriceGroupView;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.infrastructure.catalog.readers.CatalogQueries;
import com.crm.registry.infrastructure.services.persistence.entities.ServiceEntity;
import com.crm.registry.infrastructure.services.persistence.entities.ServicePriceGroupEntity;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Leitura de serviços direto em projeção, sem montar o aggregate. A lista traz a contagem de
 * faixas fechadas numa subconsulta; o detalhe junta o nome do tipo e a característica atual dele
 * para marcar a tabela desatualizada (ADR-8).
 */
public class ServiceReaderImpl implements ServiceReader {

    private static final String TABLE = "TABLE";

    private static final String SELECT = """
            select s.id, s.name, s.status, s.pricingKind, s.flatPrice,
                (select count(b) from ServiceEntity s2 join s2.groups g join g.bands b where s2.id = s.id)
            from ServiceEntity s
            """;

    private final EntityManager em;

    public ServiceReaderImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public Page<ServiceSummary> search(
            ServiceFilter filter,
            Pageable pageable
    ) {
        var conditions = new ArrayList<String>();
        var parameters = new HashMap<String, Object>();

        if (filter.status() != StatusFilter.ALL) {
            conditions.add("s.status = :status");
            parameters.put("status", ServiceStatus.valueOf(filter.status().name()));
        }

        if (CatalogQueries.hasText(filter.text())) {
            conditions.add("lower(s.name) like :text escape '\\'");
            parameters.put("text", CatalogQueries.containing(filter.text()));
        }

        var where = CatalogQueries.where(conditions);

        var query = em.createQuery(SELECT + where + CatalogQueries.orderBy("s", pageable), Object[].class);
        parameters.forEach(query::setParameter);
        query.setFirstResult(pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());

        var content = query.getResultList().stream()
                .map(row -> summary(row))
                .toList();

        var count = em.createQuery("select count(s) from ServiceEntity s " + where, Long.class);
        parameters.forEach(count::setParameter);

        return CatalogQueries.page(content, pageable, count.getSingleResult());
    }

    @Override
    public Optional<ServiceDetail> findDetail(UUID serviceId) {
        var entity = em.find(ServiceEntity.class, serviceId);

        if (entity == null)
            return Optional.empty();

        var table = TABLE.equals(entity.getPricingKind());

        return Optional.of(new ServiceDetail(
                entity.getId(),
                entity.getName(),
                entity.getStatus(),
                entity.getPricingKind(),
                table ? null : entity.getFlatPrice(),
                table ? groups(entity) : List.of()
        ));
    }

    private static ServiceSummary summary(Object[] row) {
        var kind = (String) row[3];

        return new ServiceSummary(
                (UUID) row[0],
                (String) row[1],
                (ServiceStatus) row[2],
                kind,
                TABLE.equals(kind) ? null : (BigDecimal) row[4],
                TABLE.equals(kind) ? (Long) row[5] : null
        );
    }

    private List<PriceGroupView> groups(ServiceEntity entity) {
        var typeIds = entity.getGroups().stream().map(ServicePriceGroupEntity::getTypeId).toList();

        var types = em.createQuery("""
                        select t.id, t.name, d.name, d.unit
                        from EquipmentTypeEntity t join t.characteristics d
                        where t.id in :ids
                        """, Object[].class)
                .setParameter("ids", typeIds)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], Function.identity(), (first, second) -> first));

        return entity.getGroups().stream()
                .map(group -> view(group, types))
                .sorted(Comparator.comparing(PriceGroupView::typeName).thenComparing(PriceGroupView::typeId))
                .toList();
    }

    private static PriceGroupView view(ServicePriceGroupEntity group, Map<UUID, Object[]> types) {
        var type = types.get(group.getTypeId());
        var currentUnit = (MeasurementUnit) type[3];

        return new PriceGroupView(
                group.getTypeId(),
                (String) type[1],
                (String) type[2],
                group.getUnit(),
                currentUnit,
                group.getUnit() != currentUnit,
                group.getBands().stream()
                        .map(band -> new PriceBandView(band.getUpperLimit(), band.getPrice()))
                        .toList(),
                group.getOpenBandPrice()
        );
    }
}
