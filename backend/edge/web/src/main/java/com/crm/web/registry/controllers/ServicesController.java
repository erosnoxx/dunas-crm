package com.crm.web.registry.controllers;

import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;
import com.crm.registry.application.services.usecases.commands.DeactivateService;
import com.crm.registry.application.services.usecases.commands.ReactivateService;
import com.crm.registry.application.services.usecases.commands.RegisterService;
import com.crm.registry.application.services.usecases.commands.UpdateService;
import com.crm.registry.application.services.usecases.queries.GetService;
import com.crm.registry.application.services.usecases.queries.ListServices;
import com.crm.shared.application.Actor;
import com.crm.shared.application.schemas.response.UUIDResponse;
import com.crm.web.registry.requests.ServiceRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Catálogo de serviços de mão de obra. A checagem de papel é do use case, nunca daqui.
 *
 * <p>O filtro da lista é ligado direto de {@code text} e {@code status}: o Spring converte o texto
 * no enum, então o controller não conhece o domínio e valor desconhecido vira 400.
 */
@RestController
@RequestMapping("/services")
@RequiredArgsConstructor
public class ServicesController {

    private static final int MAX_PAGE_SIZE = 100;

    private final RegisterService registerService;
    private final UpdateService updateService;
    private final DeactivateService deactivateService;
    private final ReactivateService reactivateService;
    private final ListServices listServices;
    private final GetService getService;

    @PostMapping
    public ResponseEntity<UUIDResponse> register(
            Actor actor,
            @Valid @RequestBody ServiceRequest body
    ) {
        var created = registerService.execute(new RegisterService.Params(
                actor,
                body.name(),
                body.toPricing()
        ));

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public Page<ServiceSummary> list(
            Actor actor,
            @ModelAttribute ServiceFilter filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        var pageable = Pageable.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));

        return listServices.execute(new ListServices.Params(
                actor,
                filter,
                pageable
        ));
    }

    @GetMapping("/{id}")
    public ServiceDetail get(
            Actor actor,
            @PathVariable UUID id
    ) {
        return getService.execute(new GetService.Params(actor, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(
            Actor actor,
            @PathVariable UUID id,
            @Valid @RequestBody ServiceRequest body
    ) {
        updateService.execute(new UpdateService.Params(
                actor,
                id,
                body.name(),
                body.toPricing()
        ));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/deactivation")
    public ResponseEntity<Void> deactivate(
            Actor actor,
            @PathVariable UUID id
    ) {
        deactivateService.execute(new DeactivateService.Params(actor, id));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivation")
    public ResponseEntity<Void> reactivate(
            Actor actor,
            @PathVariable UUID id
    ) {
        reactivateService.execute(new ReactivateService.Params(actor, id));

        return ResponseEntity.noContent().build();
    }
}
