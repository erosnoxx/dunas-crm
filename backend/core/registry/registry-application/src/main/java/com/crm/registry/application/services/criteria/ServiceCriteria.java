package com.crm.registry.application.services.criteria;

import com.crm.common.application.repository.Criteria;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;

/** Filtros de busca de {@link ServiceRepository}; a listagem das telas usa o {@code ServiceReader}. */
public record ServiceCriteria() implements Criteria {
}
