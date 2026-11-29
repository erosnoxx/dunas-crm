package com.crm.registry.application.services.usecases.queries;

import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.catalog.schemas.StatusFilter;
import com.crm.registry.application.services.contracts.readers.ServiceReader;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.crm.registry.application.catalog.CatalogFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("ListServices")
class ListServicesTest {

    private ServiceReader reader;
    private ListServices listServices;

    private final Pageable pageable = Pageable.of(0, 10, "name", "ASC");
    private final Page<ServiceSummary> page = new Page<>(List.of(), 0, 10, 0, 0);

    @BeforeEach
    void setUp() {
        reader = mock(ServiceReader.class);
        listServices = new ListServices(reader);
    }

    @Test
    @DisplayName("os três papéis recebem a página do leitor, com filtro e página intactos")
    void everyRoleReads() {
        var filter = new ServiceFilter("inst", StatusFilter.ALL);
        when(reader.search(filter, pageable)).thenReturn(page);

        for (var actor : List.of(ADMINISTRATOR, COMMERCIAL, TECHNICIAN))
            assertThat(listServices.execute(new ListServices.Params(actor, filter, pageable))).isSameAs(page);
    }

    @Test
    @DisplayName("filtro sem status chega ao leitor como ACTIVE")
    void defaultStatusFilterIsActive() {
        listServices.execute(new ListServices.Params(ADMINISTRATOR, new ServiceFilter("inst", null), pageable));

        verify(reader).search(new ServiceFilter("inst", StatusFilter.ACTIVE), pageable);
    }

    @Test
    @DisplayName("ator nulo falha na primeira linha")
    void nullActorFails() {
        assertThatThrownBy(() -> listServices.execute(new ListServices.Params(null, new ServiceFilter(null, null), pageable)))
                .isInstanceOf(NullPointerException.class);
    }
}
