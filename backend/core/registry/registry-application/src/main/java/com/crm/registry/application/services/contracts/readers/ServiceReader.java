package com.crm.registry.application.services.contracts.readers;

import com.crm.common.application.pages.Page;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.services.schemas.ServiceDetail;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.application.services.schemas.ServiceSummary;

import java.util.Optional;
import java.util.UUID;

/** Leitura de serviços para as telas, direto em projeção, sem montar o aggregate. */
public interface ServiceReader {

    Page<ServiceSummary> search(
            ServiceFilter filter,
            Pageable pageable
    );

    Optional<ServiceDetail> findDetail(UUID serviceId);
}
