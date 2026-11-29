package com.crm.registry.application.services.usecases.queries;

import com.crm.common.application.annotations.UseCase;
import com.crm.common.application.exceptions.NotFoundException;
import com.crm.registry.application.services.ServiceAccess;
import com.crm.registry.application.services.contracts.readers.ServiceReader;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.shared.application.Actor;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Detalhe de um serviço com o preço inteiro. Os três papéis consultam. */
@UseCase(transactional = false)
@RequiredArgsConstructor
public class GetService {

    private final ServiceReader reader;

    /**
     * @param actor     quem consulta
     * @param serviceId serviço consultado
     */
    public record Params(
            Actor actor,
            UUID serviceId
    ) {
    }

    public ServiceDetail execute(Params params) {
        ServiceAccess.requireReader(params.actor());

        return reader.findDetail(params.serviceId())
                .orElseThrow(() -> new NotFoundException("service_not_found", "serviço não encontrado"));
    }
}
