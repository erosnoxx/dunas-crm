package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.annotations.UseCase;
import com.crm.common.application.exceptions.NotFoundException;
import com.crm.registry.application.services.ServiceAccess;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.shared.application.Actor;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Desativa um serviço; o preço fica guardado. Administrador e Comercial (ADR-6). */
@UseCase
@RequiredArgsConstructor
public class DeactivateService {

    private final ServiceRepository repository;

    /**
     * @param actor     quem desativa
     * @param serviceId serviço desativado
     */
    public record Params(
            Actor actor,
            UUID serviceId
    ) {
    }

    public void execute(Params params) {
        ServiceAccess.requireEditor(params.actor());

        var service = repository.findById(params.serviceId())
                .orElseThrow(() -> new NotFoundException("service_not_found", "serviço não encontrado"));

        service.deactivate();

        repository.save(service);
    }
}
