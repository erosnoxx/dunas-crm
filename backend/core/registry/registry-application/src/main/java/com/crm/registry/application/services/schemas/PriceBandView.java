package com.crm.registry.application.services.schemas;

import java.math.BigDecimal;

/** Faixa fechada da tabela, como a tela a mostra. */
public record PriceBandView(
        BigDecimal upperLimit,
        BigDecimal price
) {
}
