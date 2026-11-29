package com.crm.registry.domain.services.vos;

/**
 * Preço de um serviço: único ({@link FlatPricing}) ou tabela ({@link TablePricing}). União fechada,
 * para ninguém espalhar {@code if} sobre um campo de tipo.
 */
public sealed interface ServicePricing permits FlatPricing, TablePricing {
}
