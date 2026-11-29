package com.crm.registry.application.services;

import com.crm.shared.application.Actor;
import com.crm.shared.domain.enums.Role;

/**
 * Regra de acesso do catálogo de serviços (ADR-6): Administrador e Comercial editam; os três papéis consultam.
 */
public final class ServiceAccess {

    private ServiceAccess() {
    }

    /** Exige que o ator possa editar serviços; chame antes de tocar qualquer repository. */
    public static void requireEditor(Actor actor) {
        actor.requireAnyRole(Role.ADMINISTRATOR, Role.COMMERCIAL);
    }

    /** Os três papéis consultam. Ator nulo é erro de programação e falha ao ser dereferenciado aqui. */
    public static void requireReader(Actor actor) {
        actor.requireAnyRole(Role.ADMINISTRATOR, Role.COMMERCIAL, Role.TECHNICIAN);
    }
}
