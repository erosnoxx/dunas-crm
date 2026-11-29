package com.crm.registry.domain.services.entities;

import com.crm.common.domain.entities.AggregateRoot;
import com.crm.common.domain.exceptions.DomainException;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.ServicePricing;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;
import lombok.Getter;

import java.util.Optional;
import java.util.UUID;

/**
 * Serviço de mão de obra do catálogo e todo o seu preço (único ou tabela inteira).
 *
 * <p>O preço é objeto de valor, substituído inteiro a cada edição: a regra "tabela sem buraco, um
 * grupo por tipo" só se verifica com a tabela inteira na mão. Só um serviço ativo pode ser
 * editado; desativar não mexe no preço. A unicidade do nome é do banco, não do aggregate.
 */
@Getter
public class Service extends AggregateRoot {

    private ServiceName name;

    private ServiceStatus status;

    private ServicePricing pricing;

    private Service(
            UUID id,
            Long version,
            ServiceName name,
            ServiceStatus status,
            ServicePricing pricing
    ) {
        super(id, version);

        this.name = name;
        this.status = status;
        this.pricing = pricing;
    }

    /** Cadastra o serviço, que nasce ativo. */
    public static Service register(ServiceName name, ServicePricing pricing) {
        return new Service(
                UUID.randomUUID(),
                null,
                name,
                ServiceStatus.ACTIVE,
                pricing
        );
    }

    public static Service reconstitute(
            UUID id,
            Long version,
            ServiceName name,
            ServiceStatus status,
            ServicePricing pricing
    ) {
        return new Service(
                id,
                version,
                name,
                status,
                pricing
        );
    }

    public boolean isActive() {
        return status == ServiceStatus.ACTIVE;
    }

    public void edit(ServiceName newName, ServicePricing newPricing) {
        requireActive();

        this.name = newName;
        this.pricing = newPricing;
    }

    public void deactivate() {
        requireActive();

        this.status = ServiceStatus.DEACTIVATED;
    }

    public void reactivate() {
        if (status != ServiceStatus.DEACTIVATED)
            throw new DomainException("service_not_deactivated", "este serviço não está desativado");

        this.status = ServiceStatus.ACTIVE;
    }

    /**
     * Preço de uma execução para um equipamento. A unidade atual da característica do tipo entra
     * por parâmetro, nunca por consulta. Vazio quando não há preço automático; o chamador decide.
     */
    public Optional<ServicePrice> priceFor(
            UUID typeId,
            MeasurementUnit currentUnit,
            CharacteristicAmount amount
    ) {
        return switch (pricing) {
            case FlatPricing flat -> Optional.of(flat.price());
            case TablePricing table -> table.groups().stream()
                    .filter(group -> group.typeId().equals(typeId))
                    .findFirst()
                    .flatMap(group -> group.priceFor(currentUnit, amount));
        };
    }

    private void requireActive() {
        if (status != ServiceStatus.ACTIVE)
            throw new DomainException("service_deactivated", "este serviço está desativado");
    }
}
