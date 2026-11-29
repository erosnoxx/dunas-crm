package com.crm.registry.application.services.usecases.commands;

import com.crm.common.application.exceptions.BadRequestException;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.TablePricing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static com.crm.registry.application.services.ServiceFixtures.FLAT_350;
import static com.crm.registry.application.services.ServiceFixtures.group;
import static com.crm.registry.application.services.ServiceFixtures.table;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PricingParser")
class PricingParserTest {

    @Test
    @DisplayName("FLAT vira preço único")
    void parsesFlat() {
        assertThat(PricingParser.parse(FLAT_350)).isEqualTo(new FlatPricing(ServicePrice.of("350")));
    }

    @Test
    @DisplayName("TABLE vira tabela com faixas e faixa aberta")
    void parsesTable() {
        var pricing = (TablePricing) PricingParser.parse(table(UUID.randomUUID()));

        assertThat(pricing.groups()).singleElement().satisfies(group -> {
            assertThat(group.bands()).hasSize(2);
            assertThat(group.openBandPrice()).isEqualTo(ServicePrice.of("900"));
        });
    }

    @Test
    @DisplayName("FLAT sem price é 400")
    void flatWithoutPrice() {
        assertThatThrownBy(() -> PricingParser.parse(new PricingInput("FLAT", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("TABLE sem groups é 400")
    void tableWithoutGroups() {
        assertThatThrownBy(() -> PricingParser.parse(new PricingInput("TABLE", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("kind desconhecido, ausente e preço nulo são 400")
    void unknownKind() {
        assertThatThrownBy(() -> PricingParser.parse(new PricingInput("FOO", "1", null)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PricingParser.parse(new PricingInput(null, "1", null)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PricingParser.parse(null)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("unidade fora do enum é 400")
    void unknownUnit() {
        var input = new PricingInput(
                "TABLE",
                null,
                List.of(new com.crm.registry.application.services.schemas.PriceGroupInput(
                        UUID.randomUUID(),
                        "FOO",
                        group(UUID.randomUUID(), "1", "2").bands(),
                        null
                ))
        );

        assertThatThrownBy(() -> PricingParser.parse(input)).isInstanceOf(BadRequestException.class);
    }
}
