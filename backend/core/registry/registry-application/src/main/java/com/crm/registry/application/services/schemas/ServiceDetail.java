package com.crm.registry.application.services.schemas;

import com.crm.registry.domain.services.enums.ServiceStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Serviço com o preço inteiro, para a tela de edição.
 *
 * @param pricingKind {@code FLAT} ou {@code TABLE}
 * @param price       preço único; nulo na tabela
 * @param groups      grupos da tabela; vazio no preço único
 */
public record ServiceDetail(
        UUID id,
        String name,
        ServiceStatus status,
        String pricingKind,
        BigDecimal price,
        List<PriceGroupView> groups
) {
}
