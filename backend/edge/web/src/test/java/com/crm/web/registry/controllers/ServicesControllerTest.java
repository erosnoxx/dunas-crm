package com.crm.web.registry.controllers;

import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.catalog.schemas.StatusFilter;
import com.crm.registry.application.services.schemas.PriceBandInput;
import com.crm.registry.application.services.schemas.PriceGroupInput;
import com.crm.registry.application.services.schemas.PricingInput;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;
import com.crm.registry.application.services.usecases.commands.DeactivateService;
import com.crm.registry.application.services.usecases.commands.ReactivateService;
import com.crm.registry.application.services.usecases.commands.RegisterService;
import com.crm.registry.application.services.usecases.commands.UpdateService;
import com.crm.registry.application.services.usecases.queries.GetService;
import com.crm.registry.application.services.usecases.queries.ListServices;
import com.crm.registry.domain.services.enums.ServiceStatus;
import com.crm.shared.application.schemas.response.UUIDResponse;
import com.crm.web.iam.IamMvc;
import com.crm.web.iam.attributes.ActorRequestAttribute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static com.crm.web.iam.IamMvc.ADMINISTRATOR;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("ServicesController")
class ServicesControllerTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID TYPE = UUID.fromString("00000000-0000-0000-0000-0000000000d2");

    private final RegisterService registerService = mock(RegisterService.class);
    private final UpdateService updateService = mock(UpdateService.class);
    private final DeactivateService deactivateService = mock(DeactivateService.class);
    private final ReactivateService reactivateService = mock(ReactivateService.class);
    private final ListServices listServices = mock(ListServices.class);
    private final GetService getService = mock(GetService.class);

    private final MockMvc mvc = IamMvc.standalone(new ServicesController(
            registerService,
            updateService,
            deactivateService,
            reactivateService,
            listServices,
            getService
    ));

    private static MockHttpServletRequestBuilder json(
            MockHttpServletRequestBuilder builder,
            String body
    ) {
        return withActor(builder).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder withActor(MockHttpServletRequestBuilder builder) {
        return builder.requestAttr(ActorRequestAttribute.NAME, ADMINISTRATOR);
    }

    @Test
    @DisplayName("cadastrar com preço único responde 201 com o id")
    void registerFlat() throws Exception {
        when(registerService.execute(any())).thenReturn(new UUIDResponse(ID));

        mvc.perform(json(post("/services"), """
                        {"name": "Visita técnica", "pricing": {"kind": "FLAT", "price": "150.00"}}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID.toString()));

        verify(registerService).execute(new RegisterService.Params(
                ADMINISTRATOR,
                "Visita técnica",
                new PricingInput("FLAT", "150.00", null)
        ));
    }

    @Test
    @DisplayName("cadastrar com tabela repassa grupos, faixas e faixa aberta ao use case")
    void registerTable() throws Exception {
        when(registerService.execute(any())).thenReturn(new UUIDResponse(ID));

        mvc.perform(json(post("/services"), """
                        {"name": "Instalação", "pricing": {"kind": "TABLE", "groups": [
                          {"typeId": "%s", "unit": "BTU_PER_HOUR",
                           "bands": [{"upperLimit": "12000", "price": "300"}, {"upperLimit": 18000, "price": 400}],
                           "openBandPrice": "900"}
                        ]}}
                        """.formatted(TYPE)))
                .andExpect(status().isCreated());

        verify(registerService).execute(new RegisterService.Params(
                ADMINISTRATOR,
                "Instalação",
                new PricingInput("TABLE", null, List.of(new PriceGroupInput(
                        TYPE,
                        "BTU_PER_HOUR",
                        List.of(new PriceBandInput("12000", "300"), new PriceBandInput("18000", "400")),
                        "900"
                )))
        ));
    }

    @Test
    @DisplayName("corpo sem pricing, kind ausente e nome curto são 400, sem chamar o use case")
    void invalidBodiesAreBadRequest() throws Exception {
        mvc.perform(json(post("/services"), """
                        {"name": "Visita técnica"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/services"), """
                        {"name": "Visita técnica", "pricing": {"price": "1"}}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put("/services/{id}", ID), """
                        {"name": "a", "pricing": {"kind": "FLAT", "price": "1"}}
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registerService, updateService);
    }

    @Test
    @DisplayName("editar responde 204")
    void updateRespondsNoContent() throws Exception {
        mvc.perform(json(put("/services/{id}", ID), """
                        {"name": "Instalação", "pricing": {"kind": "FLAT", "price": "100"}}
                        """))
                .andExpect(status().isNoContent());

        verify(updateService).execute(new UpdateService.Params(
                ADMINISTRATOR,
                ID,
                "Instalação",
                new PricingInput("FLAT", "100", null)
        ));
    }

    @Test
    @DisplayName("desativar e reativar respondem 204")
    void deactivateAndReactivate() throws Exception {
        mvc.perform(withActor(post("/services/{id}/deactivation", ID))).andExpect(status().isNoContent());
        mvc.perform(withActor(post("/services/{id}/reactivation", ID))).andExpect(status().isNoContent());

        verify(deactivateService).execute(new DeactivateService.Params(ADMINISTRATOR, ID));
        verify(reactivateService).execute(new ReactivateService.Params(ADMINISTRATOR, ID));
    }

    @Test
    @DisplayName("a lista repassa texto, status e página")
    void listPassesTheFilter() throws Exception {
        when(listServices.execute(any())).thenReturn(new Page<ServiceSummary>(List.of(
                new ServiceSummary(ID, "Visita técnica", ServiceStatus.ACTIVE, "FLAT", new BigDecimal("150.00"), null)
        ), 1, 10, 11, 2));

        mvc.perform(withActor(get("/services?text=vis&status=ALL&page=1&size=10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Visita técnica"))
                .andExpect(jsonPath("$.content[0].pricingKind").value("FLAT"));

        verify(listServices).execute(new ListServices.Params(
                ADMINISTRATOR,
                new ServiceFilter("vis", StatusFilter.ALL),
                Pageable.of(1, 10)
        ));
    }

    @Test
    @DisplayName("status desconhecido na lista é 400")
    void unknownStatusIsBadRequest() throws Exception {
        mvc.perform(withActor(get("/services?status=FOO"))).andExpect(status().isBadRequest());

        verifyNoInteractions(listServices);
    }

    @Test
    @DisplayName("o detalhe devolve o serviço")
    void getReturnsTheDetail() throws Exception {
        when(getService.execute(new GetService.Params(ADMINISTRATOR, ID))).thenReturn(
                new ServiceDetail(ID, "Visita técnica", ServiceStatus.ACTIVE, "FLAT", new BigDecimal("150.00"), List.of())
        );

        mvc.perform(withActor(get("/services/{id}", ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.groups").isEmpty());
    }
}
