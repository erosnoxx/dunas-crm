package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.annotations.UseCase;
import com.crm.common.application.exceptions.ConflictException;
import com.crm.common.application.exceptions.NotFoundException;
import com.crm.registry.application.catalog.contracts.repositories.EquipmentTypeRepository;
import com.crm.registry.application.services.ServiceAccess;
import com.crm.registry.application.services.contracts.repositories.ServiceRepository;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.shared.application.Actor;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Edita nome e preço do serviço numa operação só; o preço antigo é substituído inteiro.
 * Administrador e Comercial (ADR-6).
 *
 * <p>Ordem dos erros: papel, formato do nome e do preço, serviço existe, tipos da tabela, regra do
 * aggregate (serviço ativo) e, por último, nome livre. Só os tipos novos na tabela precisam estar
 * ativos: desativar um tipo não apaga a linha dele (ADR-10), e sem isso a tabela não poderia ser salva.
 */
@UseCase
@RequiredArgsConstructor
public class UpdateService {

    private final ServiceRepository repository;
    private final EquipmentTypeRepository typeRepository;

    /**
     * @param actor     quem edita
     * @param serviceId serviço editado
     * @param name      novo nome
     * @param pricing   novo preço, inteiro
     */
    public record Params(
            Actor actor,
            UUID serviceId,
            String name,
            PricingInput pricing
    ) {
    }

    public void execute(Params params) {
        ServiceAccess.requireEditor(params.actor());

        var name = ServiceName.of(params.name());
        var pricing = PricingParser.parse(params.pricing());

        var service = repository.findById(params.serviceId())
                .orElseThrow(() -> new NotFoundException("service_not_found", "serviço não encontrado"));

        PriceTypes.requireUsable(typeRepository, pricing, PriceTypes.of(service.getPricing()));

        service.edit(name, pricing);

        // o próprio serviço fica fora da checagem: manter o nome (ou trocar a caixa) não conflita
        if (repository.existsByName(name, service.getId()))
            throw new ConflictException("service_name_taken", "já existe um serviço com esse nome");

        repository.save(service);
    }
}
