package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.NotFoundException;
import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.application.catalog.contracts.repositories.EquipmentTypeRepository;
import com.crm.registry.domain.services.vos.ServicePricing;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Confere que os tipos de uma tabela de preço existem e estão ativos. */
final class PriceTypes {

    private PriceTypes() {
    }

    /** Os tipos que a tabela usa; vazio no preço único. */
    static Set<UUID> of(ServicePricing pricing) {
        return pricing instanceof TablePricing table
                ? table.groups().stream().map(TypePriceTable::typeId).collect(Collectors.toSet())
                : Set.of();
    }

    /** Exige que cada tipo de {@code pricing} fora de {@code alreadyInTable} exista e esteja ativo. */
    static void requireUsable(EquipmentTypeRepository repository, ServicePricing pricing, Set<UUID> alreadyInTable) {
        for (var typeId : of(pricing)) {
            if (alreadyInTable.contains(typeId))
                continue;

            var type = repository.findById(typeId)
                    .orElseThrow(() -> new NotFoundException("type_not_found", "tipo não encontrado"));

            if (!type.isActive())
                throw new DomainException("type_deactivated", "este tipo está desativado");
        }
    }
}
