package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.DomainException;

import java.util.HashSet;
import java.util.List;

/**
 * Tabela de preço: ao menos um tipo de equipamento, no máximo um grupo por tipo.
 */
public record TablePricing(List<TypePriceTable> groups) implements ServicePricing {

    public TablePricing {
        if (groups == null || groups.isEmpty())
            throw new DomainException(
                    "price_table_empty",
                    "a tabela precisa de ao menos um tipo de equipamento"
            );

        var types = new HashSet<>();

        for (var group : groups)
            if (!types.add(group.typeId()))
                throw new DomainException(
                        "price_table_type_duplicated",
                        "o tipo de equipamento aparece mais de uma vez na tabela"
                );

        groups = List.copyOf(groups);
    }

    public static TablePricing of(List<TypePriceTable> groups) {
        return new TablePricing(groups);
    }
}
