package com.crm.registry.infrastructure.services.repositories;

import com.crm.common.application.exceptions.ConcurrentUpdateException;
import com.crm.common.application.exceptions.ConflictException;
import com.crm.common.infrastructure.persistence.repositories.RepositoryImpl;
import com.crm.common.infrastructure.persistence.repositories.UniqueConstraint;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.application.services.criteria.ServiceCriteria;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.infrastructure.services.mappers.ServiceMapper;
import com.crm.registry.infrastructure.services.persistence.entities.ServiceEntity;
import com.crm.registry.infrastructure.services.persistence.jpa.ServiceJpaRepository;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Repository de {@link Service} sobre JPA, com a tabela de preço. Quem garante o nome único, sem
 * diferenciar caixa, é o índice do banco: a violação sai como {@code service_name_taken}, o mesmo
 * código da checagem do use case.
 *
 * <p>A tabela é gravada inteira: no update, os grupos e as faixas gravados são apagados antes e os
 * novos entram no mesmo save, na mesma transação. Apagar antes evita que o grupo novo do mesmo tipo
 * esbarre no antigo (o Hibernate insere antes de apagar). A versão lida é conferida antes de apagar,
 * para uma cópia velha falhar sem destruir a tabela vigente.
 */
public class ServiceRepositoryImpl
        extends RepositoryImpl<Service, ServiceCriteria, ServiceEntity, ServiceJpaRepository>
        implements ServiceRepository {

    private static final String NAME_CONSTRAINT = "uk_services_name";

    public ServiceRepositoryImpl(
            ServiceJpaRepository jpaRepository,
            EntityManager em,
            ServiceMapper mapper
    ) {
        super(
                jpaRepository,
                em,
                mapper,
                ServiceEntity.class
        );
    }

    @Override
    @Transactional
    public Service save(Service service) {
        var entity = mapper.toPersistence(service);

        if (entity.getVersion() != null)
            dropStoredPricing(entity);

        var saved = translatingConflicts(() -> jpaRepository.saveAndFlush(entity));

        return mapper.toDomain(saved);
    }

    @Override
    public boolean existsByName(ServiceName name, UUID exceptId) {
        return jpaRepository.existsByName(name.getValue(), exceptId);
    }

    @Override
    protected <T> T translatingConflicts(Supplier<T> operation) {
        try {
            return super.translatingConflicts(operation);
        }
        catch (ConflictException e) {
            if (UniqueConstraint.isViolated(e, NAME_CONSTRAINT))
                throw new ConflictException("service_name_taken", "já existe um serviço com esse nome", e.getCause());

            throw e;
        }
    }

    private void dropStoredPricing(ServiceEntity entity) {
        var stored = em.find(ServiceEntity.class, entity.getId());

        if (stored == null)
            return;

        if (!Objects.equals(stored.getVersion(), entity.getVersion()))
            throw new ConcurrentUpdateException();

        translatingConflicts(() -> {
            stored.getGroups().clear();
            em.flush();

            return null;
        });
    }
}
