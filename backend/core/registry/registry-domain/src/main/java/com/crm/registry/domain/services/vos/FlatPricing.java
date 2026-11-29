package com.crm.registry.domain.services.vos;

/**
 * Preço único: o mesmo para toda execução, qualquer que seja o equipamento.
 */
public record FlatPricing(ServicePrice price) implements ServicePricing {
}
