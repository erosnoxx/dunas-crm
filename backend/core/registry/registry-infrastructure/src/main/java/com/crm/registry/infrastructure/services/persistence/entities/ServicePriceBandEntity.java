package com.crm.registry.infrastructure.services.persistence.entities;

import com.crm.common.infrastructure.persistence.entities.JpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Linha da tabela {@code service_price_bands}: uma faixa fechada, só com o limite superior. A
 * ordem é {@code position}. Não tem repository; o {@link ServicePriceGroupEntity} a grava em cascata.
 */
@Entity
@Table(name = "service_price_bands")
@Getter
@Setter
@NoArgsConstructor
public class ServicePriceBandEntity extends JpaEntity<UUID> {

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private BigDecimal upperLimit;

    @Column(nullable = false)
    private BigDecimal price;
}
