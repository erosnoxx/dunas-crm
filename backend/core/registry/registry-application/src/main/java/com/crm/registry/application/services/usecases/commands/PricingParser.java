package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.BadRequestException;
import com.crm.common.application.exceptions.InvalidParam;
import com.crm.registry.application.catalog.usecases.commands.MeasurementUnitParser;
import com.crm.registry.application.services.schemas.PriceBandInput;
import com.crm.registry.application.services.schemas.PriceGroupInput;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.PriceBand;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.ServicePricing;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;

import java.util.List;

/**
 * Converte o preço que chega da requisição em {@link ServicePricing}.
 *
 * <p>Campo que falta, {@code kind} desconhecido e unidade fora do enum são entrada inválida (400).
 * Valor ilegível sai pelos VOs ({@code invalid_price}, {@code invalid_amount}) e a forma da tabela
 * pelas regras do domínio (422), tudo antes de qualquer leitura de repository.
 */
public final class PricingParser {

    private PricingParser() {
    }

    public static ServicePricing parse(PricingInput input) {
        if (input == null)
            throw invalid("pricing", "o preço é obrigatório");

        if ("FLAT".equals(input.kind())) {
            if (input.price() == null)
                throw invalid("pricing.price", "o preço é obrigatório no preço único");

            return new FlatPricing(ServicePrice.of(input.price()));
        }

        if ("TABLE".equals(input.kind())) {
            if (input.groups() == null)
                throw invalid("pricing.groups", "a tabela é obrigatória no preço em tabela");

            return TablePricing.of(input.groups().stream().map(PricingParser::group).toList());
        }

        throw invalid("pricing.kind", "tipo de preço desconhecido");
    }

    private static TypePriceTable group(PriceGroupInput input) {
        if (input == null || input.typeId() == null)
            throw invalid("pricing.groups.typeId", "o tipo de equipamento é obrigatório");

        var bands = input.bands() == null ? List.<PriceBandInput>of() : input.bands();

        return TypePriceTable.of(
                input.typeId(),
                MeasurementUnitParser.parse(input.unit()),
                bands.stream().map(PricingParser::band).toList(),
                input.openBandPrice() == null ? null : ServicePrice.of(input.openBandPrice())
        );
    }

    private static PriceBand band(PriceBandInput input) {
        if (input == null)
            throw invalid("pricing.groups.bands", "a faixa é obrigatória");

        return new PriceBand(CharacteristicAmount.of(input.upperLimit()), ServicePrice.of(input.price()));
    }

    private static BadRequestException invalid(String field, String message) {
        return new BadRequestException("preço inválido", List.of(new InvalidParam(field, message)));
    }
}
