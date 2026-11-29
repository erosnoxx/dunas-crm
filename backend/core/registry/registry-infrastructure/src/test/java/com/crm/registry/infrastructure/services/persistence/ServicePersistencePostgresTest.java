package com.crm.registry.infrastructure.services.persistence;

import com.crm.common.application.exceptions.ConcurrentUpdateException;
import com.crm.common.application.exceptions.ConflictException;
import com.crm.common.application.pages.Pageable;
import com.crm.registry.application.catalog.schemas.StatusFilter;
import com.crm.registry.application.services.schemas.ServiceFilter;
import com.crm.registry.domain.catalog.entities.EquipmentType;
import com.crm.registry.domain.catalog.enums.MeasurementUnit;
import com.crm.registry.domain.catalog.vos.CharacteristicAmount;
import com.crm.registry.domain.catalog.vos.CharacteristicName;
import com.crm.registry.domain.catalog.vos.TypeName;
import com.crm.registry.domain.services.entities.Service;
import com.crm.registry.domain.services.vos.FlatPricing;
import com.crm.registry.domain.services.vos.PriceBand;
import com.crm.registry.domain.services.vos.ServiceName;
import com.crm.registry.domain.services.vos.ServicePrice;
import com.crm.registry.domain.services.vos.ServicePricing;
import com.crm.registry.domain.services.vos.TablePricing;
import com.crm.registry.domain.services.vos.TypePriceTable;
import com.crm.registry.infrastructure.catalog.mappers.EquipmentTypeMapper;
import com.crm.registry.infrastructure.catalog.persistence.jpa.EquipmentTypeJpaRepository;
import com.crm.registry.infrastructure.catalog.repositories.EquipmentTypeRepositoryImpl;
import com.crm.registry.infrastructure.services.mappers.ServiceMapper;
import com.crm.registry.infrastructure.services.persistence.entities.ServiceEntity;
import com.crm.registry.infrastructure.services.persistence.jpa.ServiceJpaRepository;
import com.crm.registry.infrastructure.services.readers.ServiceReaderImpl;
import com.crm.registry.infrastructure.services.repositories.ServiceRepositoryImpl;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistência e leitura de serviços contra o Postgres real (Testcontainers; exige Docker). Sobe
 * com {@code ddl-auto=validate}: se a migration e as entities divergirem, o contexto nem carrega.
 */
@SpringBootTest(
        classes = ServicePersistencePostgresTest.TestApplication.class,
        properties = {
                "spring.flyway.locations=classpath:db/migration/registry",
                "spring.flyway.table=flyway_schema_history_registry",
                "spring.jpa.hibernate.ddl-auto=validate"
        }
)
@DisplayName("Persistência de serviços contra o Postgres")
class ServicePersistencePostgresTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = {ServiceEntity.class, com.crm.registry.infrastructure.catalog.persistence.entities.EquipmentTypeEntity.class})
    @EnableJpaRepositories(basePackageClasses = {ServiceJpaRepository.class, EquipmentTypeJpaRepository.class})
    static class TestApplication {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }

        @Bean
        EquipmentTypeRepositoryImpl typeRepository(EquipmentTypeJpaRepository jpa, EntityManager em) {
            return new EquipmentTypeRepositoryImpl(jpa, em, new EquipmentTypeMapper());
        }

        @Bean
        ServiceRepositoryImpl serviceRepository(ServiceJpaRepository jpa, EntityManager em) {
            return new ServiceRepositoryImpl(jpa, em, new ServiceMapper());
        }

        @Bean
        ServiceReaderImpl serviceReader(EntityManager em) {
            return new ServiceReaderImpl(em);
        }
    }

    @Autowired
    private ServiceRepositoryImpl services;

    @Autowired
    private EquipmentTypeRepositoryImpl types;

    @Autowired
    private ServiceReaderImpl reader;

    @Autowired
    private JdbcTemplate jdbc;

    private final Pageable firstPage = Pageable.of(0, 20, "name", "ASC");

    @BeforeEach
    void cleanTables() {
        jdbc.execute("DELETE FROM service_price_bands");
        jdbc.execute("DELETE FROM service_price_groups");
        jdbc.execute("DELETE FROM services");
        jdbc.execute("DELETE FROM model_characteristic_values");
        jdbc.execute("DELETE FROM equipment_models");
        jdbc.execute("DELETE FROM characteristic_definitions");
        jdbc.execute("DELETE FROM equipment_types");
    }

    private EquipmentType savedType(String name, MeasurementUnit unit) {
        return types.save(EquipmentType.register(TypeName.of(name), CharacteristicName.of("Capacidade"), unit, true));
    }

    private static PriceBand band(String limit, String price) {
        return new PriceBand(CharacteristicAmount.of(limit), ServicePrice.of(price));
    }

    private static TypePriceTable group(EquipmentType type, MeasurementUnit unit, ServicePrice open, PriceBand... bands) {
        return TypePriceTable.of(type.getId(), unit, List.of(bands), open);
    }

    private static ServicePricing flat(String price) {
        return new FlatPricing(ServicePrice.of(price));
    }

    private Service saved(String name, ServicePricing pricing) {
        return services.save(Service.register(ServiceName.of(name), pricing));
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    @Test
    @DisplayName("grava o serviço com preço único e lê de volta igual")
    void savesAFlatService() {
        var service = saved("Visita técnica", flat("150.00"));

        var found = services.findById(service.getId()).orElseThrow();

        assertThat(found.getName()).isEqualTo(ServiceName.of("Visita técnica"));
        assertThat(found.getPricing()).isEqualTo(flat("150"));
        assertThat(found.getVersion()).contains(0L);
    }

    @Test
    @DisplayName("grava a tabela com 2 grupos, 3 faixas e faixa aberta e lê de volta igual, na ordem")
    void savesATable() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var inverter = savedType("Inversor", MeasurementUnit.KILOWATT);
        var airGroup = group(air, MeasurementUnit.BTU_PER_HOUR, ServicePrice.of("900"),
                band("12000", "300"), band("18000", "400"));
        var inverterGroup = group(inverter, MeasurementUnit.KILOWATT, null, band("5", "700"));

        var service = saved("Instalação", TablePricing.of(List.of(airGroup, inverterGroup)));

        var back = (TablePricing) services.findById(service.getId()).orElseThrow().getPricing();

        assertThat(back.groups()).containsExactlyInAnyOrder(airGroup, inverterGroup);
        assertThat(back.groups().stream().filter(g -> g.typeId().equals(air.getId())).findFirst().orElseThrow().bands())
                .containsExactly(band("12000", "300"), band("18000", "400"));
    }

    @Test
    @DisplayName("editar de tabela para preço único não deixa linha de grupo nem de faixa")
    void tableToFlatLeavesNoOrphans() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var service = saved("Instalação", TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, null, band("12000", "300"), band("18000", "400")))));
        assertThat(count("service_price_bands")).isEqualTo(2);

        service.edit(service.getName(), flat("200"));
        services.save(service);

        assertThat(count("service_price_groups")).isZero();
        assertThat(count("service_price_bands")).isZero();
        assertThat(services.findById(service.getId()).orElseThrow().getPricing()).isEqualTo(flat("200"));
    }

    @Test
    @DisplayName("editar de preço único para tabela grava, e trocar as faixas de um grupo substitui as antigas")
    void flatToTableAndReplacingBands() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var service = saved("Instalação", flat("100"));

        service.edit(service.getName(), TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, null, band("12000", "300"), band("18000", "400")))));
        service = services.save(service);

        assertThat(count("service_price_bands")).isEqualTo(2);

        var replaced = TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, ServicePrice.of("800"), band("9000", "250"))));
        service.edit(service.getName(), replaced);
        services.save(service);

        assertThat(count("service_price_groups")).isEqualTo(1);
        assertThat(count("service_price_bands")).isEqualTo(1);
        assertThat(services.findById(service.getId()).orElseThrow().getPricing()).isEqualTo(replaced);
        assertThat(jdbc.queryForObject("SELECT flat_price FROM services", java.math.BigDecimal.class)).isNull();
    }

    @Test
    @DisplayName("nome repetido em outra caixa é service_name_taken, e o próprio nome não conflita consigo")
    void nameIsUniqueIgnoringCase() {
        var service = saved("Instalação", flat("100"));

        assertThatThrownBy(() -> saved("INSTALAÇÃO", flat("100")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("já existe um serviço com esse nome")
                .satisfies(error -> assertThat(((ConflictException) error).getCode()).contains("service_name_taken"));

        assertThat(services.existsByName(ServiceName.of("instalação"), service.getId())).isFalse();
        assertThat(services.existsByName(ServiceName.of("instalação"), null)).isTrue();
    }

    @Test
    @DisplayName("dois cadastros do mesmo nome ao mesmo tempo: um grava, o outro recebe service_name_taken")
    void twoSavesOfTheSameNameAtTheSameTime() throws Exception {
        var attempts = 2;
        var ready = new CountDownLatch(attempts);
        var go = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(attempts);

        try {
            var futures = new ArrayList<Future<Service>>();

            for (var i = 0; i < attempts; i++) {
                var name = i == 0 ? "Manutenção" : "MANUTENÇÃO";

                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();

                    return saved(name, flat("100"));
                }));
            }

            ready.await();
            go.countDown();

            var winners = 0;
            var conflicts = new ArrayList<Throwable>();

            for (var future : futures) {
                try {
                    future.get();
                    winners++;
                }
                catch (ExecutionException e) {
                    conflicts.add(e.getCause());
                }
            }

            assertThat(winners).isEqualTo(1);
            assertThat(conflicts).singleElement()
                    .isInstanceOf(ConflictException.class)
                    .satisfies(error -> assertThat(((ConflictException) error).getCode()).contains("service_name_taken"));
            assertThat(count("services")).isEqualTo(1);
        }
        finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("salvar uma cópia velha é ConcurrentUpdateException e não sobrescreve nem apaga a tabela gravada")
    void staleSaveIsAConflict() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var created = saved("Instalação", TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, null, band("12000", "300")))));
        var first = services.findById(created.getId()).orElseThrow();
        var second = services.findById(created.getId()).orElseThrow();

        second.edit(ServiceName.of("Instalação nova"), flat("500"));
        services.save(second);

        first.edit(ServiceName.of("Instalação velha"), flat("999"));

        assertThatThrownBy(() -> services.save(first)).isInstanceOf(ConcurrentUpdateException.class);

        var stored = services.findById(created.getId()).orElseThrow();
        assertThat(stored.getName()).isEqualTo(ServiceName.of("Instalação nova"));
        assertThat(stored.getPricing()).isEqualTo(flat("500"));
    }

    @Test
    @DisplayName("o CHECK recusa FLAT sem preço e TABLE com preço; UNIQUE recusa grupo duplicado do tipo")
    void databaseConstraints() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var id = UUID.randomUUID();

        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO services (id, name, status, pricing_kind, flat_price, version, created_at)
                VALUES (?, 'x1', 'ACTIVE', 'FLAT', NULL, 0, now())
                """, id)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO services (id, name, status, pricing_kind, flat_price, version, created_at)
                VALUES (?, 'x2', 'ACTIVE', 'TABLE', 10, 0, now())
                """, id)).isInstanceOf(DataIntegrityViolationException.class);

        jdbc.update("""
                INSERT INTO services (id, name, status, pricing_kind, flat_price, version, created_at)
                VALUES (?, 'x3', 'ACTIVE', 'TABLE', NULL, 0, now())
                """, id);
        var insertGroup = "INSERT INTO service_price_groups (id, service_id, type_id, unit, version, created_at) "
                + "VALUES (?, ?, ?, 'KILOWATT', 0, now())";
        jdbc.update(insertGroup, UUID.randomUUID(), id, air.getId());

        assertThatThrownBy(() -> jdbc.update(insertGroup, UUID.randomUUID(), id, air.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("lista: busca por trecho do nome em outra caixa, filtra a situação e conta as faixas dos dois grupos")
    void searchFiltersAndCountsBands() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var inverter = savedType("Inversor", MeasurementUnit.KILOWATT);
        saved("Instalação", TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, null, band("12000", "300"), band("18000", "400")),
                group(inverter, MeasurementUnit.KILOWATT, null, band("5", "700")))));
        saved("Visita técnica", flat("150"));
        var old = saved("Revisão antiga", flat("90"));
        old.deactivate();
        services.save(old);

        var byText = reader.search(new ServiceFilter("INSTAL", StatusFilter.ACTIVE), firstPage);
        assertThat(byText.content()).singleElement().satisfies(summary -> {
            assertThat(summary.name()).isEqualTo("Instalação");
            assertThat(summary.pricingKind()).isEqualTo("TABLE");
            assertThat(summary.bandCount()).isEqualTo(3L);
            assertThat(summary.price()).isNull();
        });

        var active = reader.search(new ServiceFilter(null, null), firstPage);
        assertThat(active.content()).extracting(s -> s.name()).containsExactly("Instalação", "Visita técnica");
        assertThat(active.content().get(1).price()).isEqualByComparingTo("150");
        assertThat(active.content().get(1).bandCount()).isNull();

        var deactivated = reader.search(new ServiceFilter(null, StatusFilter.DEACTIVATED), firstPage);
        assertThat(deactivated.content()).extracting(s -> s.name()).containsExactly("Revisão antiga");

        assertThat(reader.search(new ServiceFilter(null, StatusFilter.ALL), firstPage).totalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("detalhe: marca stale quando a unidade do tipo mudou depois do cadastro e não marca quando não mudou")
    void detailMarksStaleGroups() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var service = saved("Instalação", TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, ServicePrice.of("900"), band("12000", "300")))));

        var fresh = reader.findDetail(service.getId()).orElseThrow();
        assertThat(fresh.pricingKind()).isEqualTo("TABLE");
        assertThat(fresh.price()).isNull();
        assertThat(fresh.groups()).singleElement().satisfies(group -> {
            assertThat(group.typeName()).isEqualTo("Ar-condicionado");
            assertThat(group.characteristicName()).isEqualTo("Capacidade");
            assertThat(group.unit()).isEqualTo(MeasurementUnit.BTU_PER_HOUR);
            assertThat(group.currentUnit()).isEqualTo(MeasurementUnit.BTU_PER_HOUR);
            assertThat(group.stale()).isFalse();
            assertThat(group.bands()).singleElement()
                    .satisfies(band -> assertThat(band.upperLimit()).isEqualByComparingTo("12000"));
            assertThat(group.openBandPrice()).isEqualByComparingTo("900");
        });

        var type = types.findById(air.getId()).orElseThrow();
        type.changeCharacteristic(CharacteristicName.of("Capacidade"), MeasurementUnit.KILOWATT, true, false);
        types.save(type);

        var stale = reader.findDetail(service.getId()).orElseThrow();
        assertThat(stale.groups()).singleElement().satisfies(group -> {
            assertThat(group.unit()).isEqualTo(MeasurementUnit.BTU_PER_HOUR);
            assertThat(group.currentUnit()).isEqualTo(MeasurementUnit.KILOWATT);
            assertThat(group.stale()).isTrue();
        });
    }

    @Test
    @DisplayName("detalhe do preço único não tem grupos; serviço desativado continua com a tabela; inexistente é vazio")
    void detailOfFlatAndDeactivated() {
        var air = savedType("Ar-condicionado", MeasurementUnit.BTU_PER_HOUR);
        var flatService = saved("Visita técnica", flat("150"));
        var tableService = saved("Instalação", TablePricing.of(List.of(
                group(air, MeasurementUnit.BTU_PER_HOUR, null, band("12000", "300")))));
        tableService.deactivate();
        services.save(tableService);

        var flatDetail = reader.findDetail(flatService.getId()).orElseThrow();
        assertThat(flatDetail.price()).isEqualByComparingTo("150");
        assertThat(flatDetail.groups()).isEmpty();

        assertThat(reader.findDetail(tableService.getId()).orElseThrow().groups()).hasSize(1);
        assertThat(reader.findDetail(UUID.randomUUID())).isEmpty();
    }
}
