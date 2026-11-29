package com.crm.registry.application.services.usecases.queries;

import com.crm.common.application.annotations.UseCase;
import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.services.ServiceAccess;
import com.crm.registry.application.services.contracts.readers.ServiceReader;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;
import com.crm.shared.application.Actor;
import lombok.RequiredArgsConstructor;

/** Lista os serviços com filtro e paginação. Os três papéis consultam. */
@UseCase(transactional = false)
@RequiredArgsConstructor
public class ListServices {

    private final ServiceReader reader;

    /**
     * @param actor    quem consulta
     * @param filter   texto no nome e status; status nulo vale {@code ACTIVE}
     * @param pageable página pedida
     */
    public record Params(
            Actor actor,
            ServiceFilter filter,
            Pageable pageable
    ) {
    }

    public Page<ServiceSummary> execute(Params params) {
        ServiceAccess.requireReader(params.actor());

        return reader.search(params.filter(), params.pageable());
    }
}
