package com.crm.registry.application.services.schemas;

import com.crm.registry.domain.services.enums.ServiceStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Linha da lista de serviços.
 *
 * @param pricingKind {@code FLAT} ou {@code TABLE}
 * @param price       preço único; nulo na tabela
 * @param bandCount   faixas fechadas somadas dos grupos; nulo no preço único
 */
public record ServiceSummary(
        UUID id,
        String name,
        ServiceStatus status,
        String pricingKind,
        BigDecimal price,
        Long bandCount
) {
}
