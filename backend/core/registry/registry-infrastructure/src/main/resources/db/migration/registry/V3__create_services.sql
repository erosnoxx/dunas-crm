-- Catalogo de servicos: o servico e todo o seu preco (unico ou tabela). A tabela de preco eh
-- gravada inteira a cada save: o repository apaga os grupos e as faixas antigos e grava os novos.
-- FK so entre tabelas do proprio BC (inclusive para equipment_types, do catalogo); nenhuma aponta
-- para tabela de outro BC. status, pricing_kind e unit guardam o nome do enum.
--
-- O nome eh unico sem diferenciar caixa: indice unico sobre lower(name). O repository traduz a
-- violacao pelo nome do indice no codigo de erro do nome repetido.
--
-- updated_at eh nulavel: o primeiro INSERT o deixa nulo (so o UPDATE o preenche).

CREATE TABLE services (
    id           UUID PRIMARY KEY,
    name         VARCHAR(80)   NOT NULL,
    status       VARCHAR(20)   NOT NULL,          -- ACTIVE | DEACTIVATED
    pricing_kind VARCHAR(10)   NOT NULL,          -- FLAT | TABLE
    flat_price   NUMERIC(12, 2),                  -- preenchido se, e so se, pricing_kind = FLAT
    version      BIGINT        NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    updated_at   TIMESTAMPTZ,
    CONSTRAINT ck_services_pricing CHECK (
        (pricing_kind = 'FLAT' AND flat_price IS NOT NULL)
        OR (pricing_kind = 'TABLE' AND flat_price IS NULL)
    )
);

CREATE UNIQUE INDEX uk_services_name ON services (lower(name));

-- um grupo por tipo de equipamento; unit eh a unidade em que os limites foram cadastrados
CREATE TABLE service_price_groups (
    id              UUID PRIMARY KEY,
    service_id      UUID          NOT NULL REFERENCES services (id),
    type_id         UUID          NOT NULL REFERENCES equipment_types (id),
    unit            VARCHAR(20)   NOT NULL,       -- KILOWATT | WATT | WATT_PEAK | BTU_PER_HOUR
    open_band_price NUMERIC(12, 2),               -- nulo = sem faixa aberta
    version         BIGINT        NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL,
    updated_at      TIMESTAMPTZ,
    CONSTRAINT uk_service_price_groups_type UNIQUE (service_id, type_id)
);

CREATE INDEX ix_service_price_groups_type ON service_price_groups (type_id);

-- a faixa so guarda o limite superior (incluso); a ordem eh position, e o dominio garante que o limite cresce
CREATE TABLE service_price_bands (
    id          UUID PRIMARY KEY,
    group_id    UUID           NOT NULL REFERENCES service_price_groups (id),
    position    INT            NOT NULL,
    upper_limit NUMERIC(12, 3) NOT NULL,
    price       NUMERIC(12, 2) NOT NULL,
    version     BIGINT         NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ,
    CONSTRAINT uk_service_price_bands_position UNIQUE (group_id, position)
);
