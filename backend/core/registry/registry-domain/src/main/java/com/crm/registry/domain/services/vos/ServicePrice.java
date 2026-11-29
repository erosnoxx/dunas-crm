package com.crm.registry.domain.services.vos;

import com.crm.common.domain.exceptions.ValidationException;
import com.crm.shared.domain.vos.misc.Money;

import java.math.BigDecimal;

/**
 * Preço de uma execução de serviço, em reais: maior que zero e com até duas casas decimais.
 *
 * <p>Envolve {@link Money}, que aceita zero; este VO fecha o "maior que zero". Toda recusa sai
 * com o código {@code invalid_price}, inclusive texto não numérico e nulo.
 */
public record ServicePrice(Money money) {

    private static final String CODE = "invalid_price";
    private static final String MESSAGE = "o preço precisa ser maior que zero, com até 2 casas decimais";

    public ServicePrice {
        if (money == null || !money.isPositive())
            throw invalid();
    }

    public static ServicePrice of(BigDecimal value) {
        if (value == null || value.signum() <= 0 || value.stripTrailingZeros().scale() > 2)
            throw invalid();

        return new ServicePrice(Money.of(value));
    }

    public static ServicePrice of(String value) {
        if (value == null)
            throw invalid();

        try {
            return of(new BigDecimal(value.trim()));
        }
        catch (NumberFormatException e) {
            throw invalid();
        }
    }

    /** O valor em reais, com duas casas. */
    public BigDecimal amount() {
        return money.getValue();
    }

    private static ValidationException invalid() {
        return new ValidationException(CODE, MESSAGE);
    }
}
