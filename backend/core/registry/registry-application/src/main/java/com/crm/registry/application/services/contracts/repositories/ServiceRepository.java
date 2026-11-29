package com.crm.registry.application.services.contracts.repositories;

import com.crm.common.application.repository.Repository;
import com.crm.registry.application.services.criteria.ServiceCriteria;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.ServiceName;

import java.util.UUID;

/** Persistência do aggregate {@link Service}. */
public interface ServiceRepository extends Repository<Service, ServiceCriteria> {

    /**
     * Diz se já existe um serviço com este nome, sem diferenciar maiúsculas.
     *
     * @param exceptId serviço ignorado na comparação (o próprio, ao editar); nulo = nenhum
     */
    boolean existsByName(ServiceName name, UUID exceptId);
}
