package com.crm.registry.infrastructure.services.persistence.entities;

import com.crm.common.infrastructure.persistence.entities.JpaEntity;
import com.crm.registry.domain.services.enums.ServiceStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OptimisticLock;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Linha da tabela {@code services}, com os grupos da tabela de preço. O aggregate vem sempre
 * inteiro e a tabela é recriada a cada save. Trocar os grupos não conta como alteração do
 * serviço para o lock otimista: a versão só avança com a linha do próprio serviço.
 */
@Entity
@Table(name = "services")
@Getter
@Setter
@NoArgsConstructor
public class ServiceEntity extends JpaEntity<UUID> {

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceStatus status;

    /** {@code FLAT} ou {@code TABLE}. */
    @Column(nullable = false)
    private String pricingKind;

    @Column
    private BigDecimal flatPrice;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "service_id", nullable = false)
    @OptimisticLock(excluded = true)
    private Set<ServicePriceGroupEntity> groups = new HashSet<>();
}
