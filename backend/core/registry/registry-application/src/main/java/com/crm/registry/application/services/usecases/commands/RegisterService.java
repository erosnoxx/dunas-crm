package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.annotations.UseCase;
import com.crm.common.application.exceptions.ConflictException;
import com.crm.registry.application.catalog.contracts.repositories.EquipmentTypeRepository;
import com.crm.registry.application.services.ServiceAccess;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.shared.application.Actor;
import com.crm.shared.application.schemas.response.UUIDResponse;
import lombok.RequiredArgsConstructor;

import java.util.Set;

/**
 * Cadastra um serviço com o preço inteiro. Administrador e Comercial (ADR-6).
 *
 * <p>Ordem dos erros: papel, formato do nome e do preço (400 e a forma da tabela, 422), tipos da
 * tabela (existem e estão ativos) e, por último, nome livre. A checagem de nome é só a resposta
 * amigável; quem garante é o UNIQUE do banco.
 */
@UseCase
@RequiredArgsConstructor
public class RegisterService {

    private final ServiceRepository repository;
    private final EquipmentTypeRepository typeRepository;

    /**
     * @param actor   quem cadastra
     * @param name    nome do serviço
     * @param pricing preço único ou tabela
     */
    public record Params(
            Actor actor,
            String name,
            PricingInput pricing
    ) {
    }

    public UUIDResponse execute(Params params) {
        ServiceAccess.requireEditor(params.actor());

        var name = ServiceName.of(params.name());
        var pricing = PricingParser.parse(params.pricing());

        PriceTypes.requireUsable(typeRepository, pricing, Set.of());

        if (repository.existsByName(name, null))
            throw new ConflictException("service_name_taken", "já existe um serviço com esse nome");

        var service = Service.register(name, pricing);

        repository.save(service);

        return new UUIDResponse(service.getId());
    }
}
