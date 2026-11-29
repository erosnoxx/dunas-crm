package com.crm.registry.domain.services.vos;

import com.crm.registry.domain.catalog.vos.CharacteristicAmount;

/**
 * Uma faixa da tabela de preço: vai até o limite superior, incluso, e a faixa anterior termina
 * onde esta começa, então o início não é guardado.
 */
public record PriceBand(CharacteristicAmount upperLimit, ServicePrice price) {
}
