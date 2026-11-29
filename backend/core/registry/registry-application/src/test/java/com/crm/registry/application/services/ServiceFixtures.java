package com.crm.registry.application.services;

import com.crm.registry.application.services.schemas.PriceBandInput;
import com.crm.registry.application.services.schemas.PriceGroupInput;
import com.crm.registry.application.services.schemas.PricingInput;

import java.util.List;
import java.util.UUID;

/** Dados de teste compartilhados pelos testes dos use cases de serviços. */
public final class ServiceFixtures {

    public static final PricingInput FLAT_350 = new PricingInput("FLAT", "350.00", null);

    private ServiceFixtures() {
    }

    /** Tabela de um tipo com duas faixas e faixa aberta, em BTU/h. */
    public static PricingInput table(UUID typeId) {
        return new PricingInput("TABLE", null, List.of(group(typeId, "12000", "18000")));
    }

    public static PriceGroupInput group(UUID typeId, String firstLimit, String secondLimit) {
        return new PriceGroupInput(
                typeId,
                "BTU_PER_HOUR",
                List.of(
                        new PriceBandInput(firstLimit, "300"),
                        new PriceBandInput(secondLimit, "400")
                ),
                "900"
        );
    }
}
