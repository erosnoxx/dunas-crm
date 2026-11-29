package com.crm.registry.domain.services.vos;

import com.crm.common.domain.vos.StringValueObject;

/**
 * Nome de um serviço de mão de obra, de 2 a 80 caracteres.
 */
public final class ServiceName extends StringValueObject {

    private static final int MIN_LENGTH = 2;
    private static final int MAX_LENGTH = 80;

    private ServiceName(String value) {
        super(value);
    }

    public static ServiceName of(String value) {
        return new ServiceName(value);
    }

    @Override
    protected String type() {
        return "nome do serviço";
    }

    @Override
    protected void customValidate(String value) {
        checkLength(value, MIN_LENGTH, MAX_LENGTH);
    }
}
