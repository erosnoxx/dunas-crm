package com.crm.registry.infrastructure.services.persistence.jpa;

import com.crm.registry.infrastructure.services.persistence.entities.ServiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/** Spring Data de {@link ServiceEntity}; só a infraestrutura o enxerga. */
public interface ServiceJpaRepository extends JpaRepository<ServiceEntity, UUID> {

    @Query("""
            select count(s) > 0 from ServiceEntity s
            where lower(s.name) = lower(:name)
              and (:exceptId is null or s.id <> :exceptId)
            """)
    boolean existsByName(@Param("name") String name, @Param("exceptId") UUID exceptId);
}
