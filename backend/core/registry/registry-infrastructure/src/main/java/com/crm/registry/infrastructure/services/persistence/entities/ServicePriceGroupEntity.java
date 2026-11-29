package com.crm.registry.infrastructure.services.persistence.entities;

import com.crm.common.infrastructure.persistence.entities.JpaEntity;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Linha da tabela {@code service_price_groups}: as faixas de um tipo de equipamento. Não tem
 * repository; o {@link ServiceEntity} a carrega e a grava em cascata, sempre como linha nova.
 */
@Entity
@Table(name = "service_price_groups")
@Getter
@Setter
@NoArgsConstructor
public class ServicePriceGroupEntity extends JpaEntity<UUID> {

    @Column(nullable = false)
    private UUID typeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MeasurementUnit unit;

    @Column
    private BigDecimal openBandPrice;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "group_id", nullable = false)
    @OrderBy("position")
    private List<ServicePriceBandEntity> bands = new ArrayList<>();
}
