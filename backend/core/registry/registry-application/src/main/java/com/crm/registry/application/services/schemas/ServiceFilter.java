package com.crm.registry.application.services.schemas;

import com.crm.registry.application.catalog.schemas.StatusFilter;

/**
 * Filtros da lista de serviços; texto nulo ou vazio não filtra e status nulo vale {@code ACTIVE}.
 *
 * @param text trecho do nome
 */
public record ServiceFilter(
        String text,
        StatusFilter status
) {

    public ServiceFilter {
        status = StatusFilter.orActive(status);
    }
}
