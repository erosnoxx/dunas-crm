# Catálogo de serviços (backend) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar o subdomínio `services` do BC `registry` no backend: serviço de mão de obra com preço único ou tabela por tipo de equipamento e faixa da característica, com cadastro, edição, desativação, reativação, lista, detalhe e permissões por papel.

**Architecture:** Um aggregate (`Service`) em `registry-domain` que guarda o preço inteiro como objeto de valor (`ServicePricing`, união fechada de `FlatPricing` e `TablePricing`). Use cases concretos em `registry-application`; persistência (três tabelas, tabela de preço gravada inteira) e readers em `registry-infrastructure`; um controller em `web`. Tudo no pacote `com.crm.registry.<camada>.services` (`architecture.md` §4.4), com dependência de mão única `services → catalog`. O BC, os módulos Maven, a `RegistryBeans` (em `infrastructure.config`) e a regra `subdomainsDependOnlyInDeclaredDirection` **já existem**: não há esqueleto, só uma linha nova no mapa de dependências do ArchUnit (Tarefa 1).

**Tech Stack:** Java 21, Spring Boot 3.4.5, Spring Data JPA, Flyway, Postgres, JUnit 5, Mockito, AssertJ, Testcontainers, ArchUnit.

**Spec:** [`docs/system-design/04-services/`](../system-design/04-services/README.md): `domain-model.md`, `usecases.md` (rotas, erros, ordem), `decisions.md` (ADR-1 a ADR-11), mockups aprovados em 2026-11-28 em `design/`. Regras: [`architecture.md`](../rules/architecture.md) §4.4, §6, §7, §8; [`code-style.md`](../rules/code-style.md). Modelo a copiar: o subdomínio `catalog` (`com.crm.registry.*.catalog`). **O plano não redefine o domínio**: se uma tarefa pedir mudança nele, pare, corrija a spec e avise o usuário. Onde este texto e a spec divergirem, **vale a spec**.

**Escopo:** só o **backend**. O frontend tem plano próprio ([`2026-11-28-services-frontend.md`](2026-11-28-services-frontend.md)).

## Global Constraints

- **JDK 21**; tudo roda a partir de `backend/`. Aceite de cada tarefa: `mvn test -Dtest='!*PostgresTest,!IamEndToEndTest,!RegistryEndToEndTest,!CustomersEndToEndTest'` verde; a tarefa que cria ou muda `*PostgresTest` ou `*EndToEndTest` só fecha com eles rodados **com Docker** (skill `crm-build-and-test`).
- `domain` e `application` são Java puro; a única anotação de framework em `application` é `@UseCase`; Bean Validation só nos requests de `web`. Beans na `RegistryBeans` (`com.crm.registry.infrastructure.config`) com `new`, nada de `@Component`.
- **Layout:** domínio `com.crm.registry.domain.services.{entities,vos,enums}`; application `com.crm.registry.application.services` com `ServiceAccess`, `contracts.repositories`, `contracts.readers`, `criteria`, `schemas`, `usecases.commands`, `usecases.queries`; infraestrutura `com.crm.registry.infrastructure.services.{mappers,persistence.entities,persistence.jpa,repositories,readers}`; web `com.crm.web.registry.controllers` e `com.crm.web.registry.requests`. Nomes sem prefixo `Jpa`: `ServiceRepositoryImpl`, `ServiceReaderImpl`. Migration `V3__create_services.sql` em `registry-infrastructure/src/main/resources/db/migration/registry/` (a `V2` é a dos clientes).
- **O que o `services` importa do `catalog`** (mão única; a contrária é proibida pelo ArchUnit): `MeasurementUnit` e `CharacteristicAmount` (domínio), `EquipmentTypeRepository` (application, para existe e está ativo), `CatalogStatus` e `StatusFilter`, e as entidades JPA do tipo e da característica nas consultas do reader. O `catalog` nunca importa nada do `services`.
- **Valores da spec:** `ServiceName` 2 a 80; `ServicePrice` maior que zero, duas casas, sobre `Money` de `shared-domain` (que aceita zero); limite de faixa = `CharacteristicAmount` (maior que zero, até 3 casas, até 9 inteiros); `ServiceStatus {ACTIVE, DEACTIVATED}`; `pricing.kind` `FLAT` ou `TABLE`.
- **Ordem das checagens** (a mesma lógica do catálogo; vale a spec): **papel** (403) → **monta todos os VOs do preço e do nome** (400 de formato e 422 de forma da tabela, antes de ler o repository) → **existe** (404, no `UpdateService`) → **tipos da tabela** (`type_not_found`, `type_deactivated` só para tipo novo) → **regra do aggregate** (`service_deactivated`) → **nome livre** (409). Cada command tem teste da ordem.
- **Ator:** `ServiceAccess.requireEditor(actor)` nos commands e `ServiceAccess.requireReader(actor)` nas queries, sempre a **primeira** linha; ator nulo falha ao ser dereferenciado ali, sem `NullPointerException` explícita (`code-style.md` §6). Papel se confere só no use case.
- Estilo ([`code-style.md`](../rules/code-style.md)): nada de `else`; `if` de uma instrução sem chaves; `catch` em linha própria; 3+ parâmetros um por linha; identificadores em inglês; Javadoc em toda classe de produção; comentário, mensagem de exceção, log e `@DisplayName` em pt-BR; mensagem minúscula e sem ponto final; nenhuma exception nativa.
- Códigos de erro `snake_case`, **exatamente** os da tabela de `usecases.md`, com a mensagem de lá. `type_not_found`, `type_deactivated` e `invalid_amount` reaproveitam o código e o texto do catálogo.
- Commit: Conventional Commits, escopo `registry` (ou `web`, `boot`), em inglês, **sem `Co-Authored-By`** ([`git-workflow.md`](../rules/git-workflow.md) §3). **Sempre `git add` com caminhos explícitos** (um commit anterior levou arquivos em stage por engano).
- Branch: `feature/services-backend`, base `develop` atualizada. **Pergunte a base ao usuário antes da Tarefa 1.**

## Review Focus

1. **Tabela sem buraco:** limites `[12, 12]` ou `[18, 12]` → `price_band_not_ascending`; um limite só e uma faixa aberta funciona; grupo sem faixa fechada → `price_table_type_without_bands`; tabela sem grupo → `price_table_empty`; o mesmo `typeId` duas vezes → `price_table_type_duplicated`. → Tarefas 1 e 2.
2. **Fronteira da faixa:** o valor igual ao limite cai na faixa daquele limite (inclusive); logo acima cai na próxima; acima do último limite sem faixa aberta é "sem preço"; com faixa aberta, o preço dela. → Tarefa 2.
3. **Unidade desatualizada e valor ausente:** `priceFor` com unidade atual diferente da guardada, com `amount` nulo ou com `typeId` sem grupo devolve vazio, nunca um preço. → Tarefa 2; `stale` no detalhe → Tarefa 5.
4. **Tipo desativado:** tipo **novo** desativado na tabela → `type_deactivated`; tipo que já estava na tabela e foi desativado continua aceito no `UpdateService`; o `catalog` desativar o tipo não apaga linha. → Tarefas 3 e 4.
5. **Substituição inteira e concorrência:** trocar de tabela para preço único (e o contrário) não deixa grupo ou faixa órfã no banco; salvar uma cópia velha → `ConcurrentUpdateException` (`concurrent_update`), sem sobrescrever; nome repetido em outra caixa → 409 `service_name_taken`, inclusive na corrida (índice único), **nunca** 500. → Tarefa 6.
6. **Papel e requests:** Técnico escrevendo → 403 sem tocar repository; `status=FOO` → 400; `kind` desconhecido → 400; `web` não importa `registry-domain`. → Tarefas 3 e 7.

---

## Domínio (`registry-domain`)

### Tarefa 1: Value Objects, enums e o mapa do ArchUnit

**Files:**
- Create em `domain/services/vos/`: `ServiceName`, `ServicePrice`, `PriceBand`, `TypePriceTable`, `ServicePricing` (sealed), `FlatPricing`, `TablePricing`. Create `domain/services/enums/ServiceStatus`.
- Modify: `edge/boot/src/test/java/com/crm/BoundedContextRulesTest.java` (mapa `SUBDOMAIN_DEPENDENCIES`: `"registry.services", Set.of("registry.catalog")`).
- Test: um `*Test` por VO em `registry-domain/src/test/.../services/vos/`.

**Interfaces (Produces):**
- `ServiceName.of(String)`: `StringValueObject`, 2 a 80, mensagem pt-BR minúscula.
- `ServicePrice.of(String)` e `of(BigDecimal)`: envolve `Money`; recusa nulo, número ilegível, zero, negativo e mais de duas casas com `ValidationException("invalid_price", "o preço precisa ser maior que zero, com até 2 casas decimais")`; `money()` devolve o `Money`.
- `PriceBand(CharacteristicAmount upperLimit, ServicePrice price)` (record).
- `TypePriceTable.of(UUID typeId, MeasurementUnit unit, List<PriceBand> bands, ServicePrice openBandPrice /* nulável */)`: lança `DomainException("price_table_type_without_bands", ...)` se `bands` vazia e `DomainException("price_band_not_ascending", ...)` se algum limite não for maior que o anterior; guarda cópia imutável. `Optional<ServicePrice> priceFor(MeasurementUnit currentUnit, CharacteristicAmount amount)`: vazio se `currentUnit != unit` ou `amount == null`; senão o preço da **primeira** faixa com limite ≥ `amount`; senão `openBandPrice`; senão vazio.
- `sealed interface ServicePricing permits FlatPricing, TablePricing`. `FlatPricing(ServicePrice price)`. `TablePricing.of(List<TypePriceTable> groups)`: `DomainException("price_table_empty", ...)` se vazia; `DomainException("price_table_type_duplicated", ...)` se dois grupos têm o mesmo `typeId`.
- `ServiceStatus {ACTIVE, DEACTIVATED}`.

- [ ] **Step 1: Testes que falham**, um por regra, com os valores da spec:
  - `ServicePriceTest`: `"350.00"` e `"0.01"` ok (a API manda ponto decimal); `"0"`, `"-1"`, `"10.001"`, `"abc"`, `null` → `invalid_price`.
  - `TypePriceTableTest`: limites `12000, 18000, 24000` ok; `12000, 12000` e `18000, 12000` → `price_band_not_ascending`; lista vazia → `price_table_type_without_bands`; `priceFor` com `12000` → preço da 1ª faixa (inclusivo), `12000.001` → preço da 2ª, `24000.001` sem faixa aberta → vazio, com faixa aberta → preço dela, unidade atual diferente → vazio, `amount` nulo → vazio.
  - `TablePricingTest`: lista vazia → `price_table_empty`; mesmo `typeId` duas vezes → `price_table_type_duplicated`; dois tipos diferentes ok.
  - `ServiceNameTest`: 1 caractere e 81 caracteres → `ValidationException`; 2 e 80 ok.
- [ ] **Step 2: Rodar** `mvn -pl core/registry/registry-domain test -Dtest='*Test'` → FAIL (classes não existem).
- [ ] **Step 3: Implementar** os VOs nas assinaturas acima, no estilo dos VOs do `catalog` (`CharacteristicAmount` é o modelo de VO numérico). `ServicePrice` valida com a regra própria e delega a `Money.of`.
- [ ] **Step 4: Mapa do ArchUnit:** adicionar `"registry.services", Set.of("registry.catalog")` ao `SUBDOMAIN_DEPENDENCIES` (hoje só `catalog` e `customers`).
- [ ] **Step 5: Rodar** os testes do passo 1 → PASS; `mvn -pl edge/boot -am test -Dtest=BoundedContextRulesTest` → PASS.
- [ ] **Step 6: Commit** (caminhos explícitos): `feat(registry): add the service price value objects`.

### Tarefa 2: Aggregate `Service`

**Files:**
- Create: `domain/services/entities/Service.java` (`AggregateRoot`, `@Getter`, construtor privado, `register` e `reconstitute`, como `Manufacturer`).
- Test: `ServiceTest`.

**Interfaces:**
- Consumes: os VOs da Tarefa 1; `AggregateRoot(UUID id, Long version)` de `common-domain`.
- Produces: `Service.register(ServiceName name, ServicePricing pricing)` → `ACTIVE`, id novo; `Service.reconstitute(UUID id, Long version, ServiceName name, ServiceStatus status, ServicePricing pricing)`; `edit(ServiceName name, ServicePricing pricing)`, `deactivate()`, `reactivate()`, `boolean isActive()`, `Optional<ServicePrice> priceFor(UUID typeId, MeasurementUnit currentUnit, CharacteristicAmount amount)`.
- Erros: `service_deactivated` (`edit`, `deactivate` de quem já está), `service_not_deactivated` (`reactivate` de quem está ativo), mensagens da spec, `DomainException`.

- [ ] **Step 1: Testes que falham** (nomes em pt-BR no `@DisplayName`):
  - `register` cria `ACTIVE`; `edit` troca nome **e** preço; `edit` de desativado → `service_deactivated`; `deactivate` duas vezes → `service_deactivated`; `reactivate` de ativo → `service_not_deactivated`; `deactivate` **não** muda o preço; `reactivate` devolve o serviço editável.
  - `priceFor`: preço único devolve o preço para **qualquer** `typeId`, unidade e `amount` (inclusive nulo); tabela sem grupo para o `typeId` → vazio; tabela com o grupo do tipo certo → delega a `TypePriceTable.priceFor` (um caso por linha da tabela "Situação / Retorno" de `domain-model.md`).
- [ ] **Step 2: Rodar** → FAIL.
- [ ] **Step 3: Implementar** `Service` nas assinaturas acima; `priceFor` procura o grupo por `typeId` dentro de um `TablePricing` (um `switch` sobre o sealed, sem `instanceof` encadeado).
- [ ] **Step 4: Rodar** `mvn -pl core/registry/registry-domain test` → PASS.
- [ ] **Step 5: Commit:** `feat(registry): add the Service aggregate`.

---

## Aplicação (`registry-application`)

### Tarefa 3: Contratos, acesso, schemas e `RegisterService`

**Files:**
- Create: `application/services/ServiceAccess`; `contracts/repositories/ServiceRepository`; `contracts/readers/ServiceReader`; `criteria/ServiceCriteria`; `schemas/{PricingInput,PriceGroupInput,PriceBandInput,ServiceFilter,ServiceSummary,ServiceDetail,PriceGroupView,PriceBandView}`; `usecases/commands/{PricingParser,RegisterService}`.
- Test: `ServiceAccessTest` (copiar o de `CatalogAccessTest`), `PricingParserTest`, `RegisterServiceTest`.

**Interfaces:**
- Produces:
  - `ServiceRepository extends Repository<Service, ServiceCriteria>` com `boolean existsByName(ServiceName name, UUID exceptId)`; `record ServiceCriteria() implements Criteria`.
  - `ServiceReader`: `Page<ServiceSummary> search(ServiceFilter filter, Pageable pageable)` e `Optional<ServiceDetail> findDetail(UUID serviceId)`.
  - Schemas (records): `PricingInput(String kind, String price, List<PriceGroupInput> groups)`; `PriceGroupInput(UUID typeId, String unit, List<PriceBandInput> bands, String openBandPrice)`; `PriceBandInput(String upperLimit, String price)`; `ServiceFilter(String text, StatusFilter status)`; `ServiceSummary(UUID id, String name, ServiceStatus status, String pricingKind, BigDecimal price, Long bandCount)` (`price` nulo na tabela, `bandCount` nulo no preço único); `ServiceDetail(UUID id, String name, ServiceStatus status, String pricingKind, BigDecimal price, List<PriceGroupView> groups)`; `PriceGroupView(UUID typeId, String typeName, String characteristicName, MeasurementUnit unit, MeasurementUnit currentUnit, boolean stale, List<PriceBandView> bands, BigDecimal openBandPrice)`; `PriceBandView(BigDecimal upperLimit, BigDecimal price)`.
  - `PricingParser.parse(PricingInput input)` → `ServicePricing`: `kind` `FLAT` exige `price`, `TABLE` exige `groups`; `kind` desconhecido ou ausente, unidade fora do enum e campo faltando → `ValidationException` (400). Reaproveita `MeasurementUnitParser` do `catalog` (`application.catalog.usecases.commands`; se for package-private, torná-la pública é parte desta tarefa).
  - `RegisterService.Params(Actor actor, String name, PricingInput pricing)`; `UUIDResponse execute(Params)`. Dependências: `ServiceRepository`, `EquipmentTypeRepository`.
- Regra de tipo: para cada grupo, `typeRepository.findById(typeId)` → `NotFoundException("type_not_found", "tipo não encontrado")`; desativado → `DomainException("type_deactivated", "este tipo está desativado")` com o mesmo status 422 do catálogo (confira como o catálogo lança e faça igual).

- [ ] **Step 1: Testes que falham** (mocks do repository):
  - `RegisterServiceTest`: Técnico → `ForbiddenException` e **nenhuma** chamada ao repository; nome de 1 caractere → 400 antes de ler o repository; `price` `"0"` → `invalid_price`; limites fora de ordem → `price_band_not_ascending` (422), **antes** de `existsByName`; tipo inexistente → `type_not_found`; tipo desativado → `type_deactivated`; nome repetido → `ConflictException("service_name_taken", "já existe um serviço com esse nome")`; caminho feliz com preço único e com tabela grava e devolve o id; a ordem papel → formato → tipo → nome.
  - `PricingParserTest`: `FLAT` sem `price` → 400; `TABLE` sem `groups` → 400; `kind: "FOO"` → 400; `unit: "FOO"` → 400.
- [ ] **Step 2: Rodar** → FAIL.
- [ ] **Step 3: Implementar** nas assinaturas acima, no estilo de `RegisterManufacturer` e `RegisterEquipmentModel`.
- [ ] **Step 4: Rodar** `mvn -pl core/registry/registry-application test` → PASS.
- [ ] **Step 5: Commit:** `feat(registry): add the register service use case`.

### Tarefa 4: `UpdateService`, `DeactivateService` e `ReactivateService`

**Files:**
- Create em `usecases/commands/`: `UpdateService`, `DeactivateService`, `ReactivateService`.
- Test: um `*Test` por use case.

**Interfaces:**
- `UpdateService.Params(Actor actor, UUID serviceId, String name, PricingInput pricing)`; `void execute(Params)`. Dependências: `ServiceRepository`, `EquipmentTypeRepository`. Ordem: papel → monta nome e preço → `findById` (`service_not_found`, 404, `NotFoundException("service_not_found", "serviço não encontrado")`) → confere **só os tipos novos** (os `typeId` que o serviço ainda não tem na tabela atual): existe e está ativo → `service.edit(name, pricing)` → `existsByName(name, service.getId())` → `service_name_taken` → `save`.
- `DeactivateService.Params(Actor actor, UUID serviceId)` e `ReactivateService.Params(...)`, `void execute(Params)`: papel → `findById` → método de domínio → `save`.

- [ ] **Step 1: Testes que falham:** `UpdateServiceTest`: Técnico → 403 sem repository; serviço inexistente com nome inválido → 400 (formato antes de existe); inexistente → `service_not_found`; desativado → `service_deactivated`; tipo **novo** desativado → `type_deactivated`; tipo que **já estava** na tabela e hoje está desativado → grava; renomear para o mesmo nome (outra caixa) **não** conflita consigo mesmo (`existsByName(name, id)`); nome de outro serviço → `service_name_taken`; trocar de tabela para preço único grava só o preço único; a ordem das checagens. `DeactivateServiceTest` e `ReactivateServiceTest`: Técnico → 403; inexistente → `service_not_found`; já no estado → `service_deactivated` / `service_not_deactivated`; caminho feliz salva.
- [ ] **Step 2: Rodar** → FAIL.
- [ ] **Step 3: Implementar** (modelo: `UpdateEquipmentType` e `DeactivateManufacturer`).
- [ ] **Step 4: Rodar** `mvn -pl core/registry/registry-application test` → PASS.
- [ ] **Step 5: Commit:** `feat(registry): add update, deactivate and reactivate service`.

### Tarefa 5: Queries

**Files:**
- Create em `usecases/queries/`: `ListServices`, `GetService`.
- Test: `ListServicesTest`, `GetServiceTest`.

**Interfaces:**
- `ListServices.Params(Actor actor, ServiceFilter filter, Pageable pageable)` → `Page<ServiceSummary>`; `@UseCase(transactional = false)`; `ServiceAccess.requireReader` primeiro.
- `GetService.Params(Actor actor, UUID serviceId)` → `ServiceDetail`; `NotFoundException("service_not_found", "serviço não encontrado")` quando o reader devolve vazio.

- [ ] **Step 1: Testes que falham:** os três papéis leem; papel nulo falha na primeira linha; `GetService` de id inexistente → `service_not_found`; o filtro e o `Pageable` chegam ao reader intactos.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar** (modelo: `ListManufacturers`). **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(registry): add the service queries`.

---

## Infraestrutura (`registry-infrastructure`)

### Tarefa 6: Migration, entidades, mapper, repository e readers

**Files:**
- Create: `db/migration/registry/V3__create_services.sql`; `infrastructure/services/persistence/entities/{ServiceEntity,ServicePriceGroupEntity,ServicePriceBandEntity}`; `persistence/jpa/ServiceJpaRepository`; `mappers/ServiceMapper`; `repositories/ServiceRepositoryImpl`; `readers/ServiceReaderImpl`.
- Test: `ServicePersistencePostgresTest` (modelo: `CatalogPersistencePostgresTest`) e `ServiceReaderPostgresTest`; `ServiceMapperTest` sem Docker.

**Interfaces:**
- Migration: as três tabelas, colunas, `UNIQUE` e `CHECK` de [`domain-model.md`](../system-design/04-services/domain-model.md#persistência), mais `version`, `created_at` e `updated_at` (nulável) como no `V1`. Índice único `uk_services_name` sobre `lower(name)`.
- `ServiceEntity` tem `@OneToMany(cascade = ALL, orphanRemoval = true, fetch = EAGER)` para os grupos, e cada grupo para as faixas ordenadas por `position`. A tabela é **recriada** a cada `save`: `ServiceMapper.toPersistence` monta grupos e faixas **novos** (ids novos), e o `ServiceRepositoryImpl.save` só mantém a versão do serviço; não carregue versão antiga para filho (`keepStoredVersion` do tipo não se aplica: filho substituído, não editado).
- `ServiceRepositoryImpl.existsByName(ServiceName, UUID exceptId)` e a tradução de `uk_services_name` em `ConflictException("service_name_taken", "já existe um serviço com esse nome")`, pelo `UniqueConstraint` de `common-infrastructure`.
- `ServiceReaderImpl.search`: texto "contém" no nome, sem diferenciar caixa; `status` pelo `CatalogQueries`-equivalente do `services` (ou o do `catalog`, se for público, **sem** duplicar); `bandCount` = faixas somadas dos grupos; ordem padrão por nome. `findDetail`: junta o tipo (nome) e a característica dele (nome e unidade atual) e preenche `stale = unit != currentUnit`.

- [ ] **Step 1: Testes que falham** (`*PostgresTest`, **precisam de Docker**):
  - gravar serviço com preço único e ler de volta igual; gravar tabela com 2 grupos, 3 faixas e faixa aberta e ler de volta igual (ordem das faixas preservada);
  - editar de tabela para preço único não deixa linha em `service_price_groups` nem `service_price_bands` (conta as linhas);
  - editar de preço único para tabela grava; trocar as faixas de um grupo substitui as antigas;
  - nome repetido em outra caixa → `ConflictException("service_name_taken")`, inclusive com dois `save` concorrentes; `existsByName(name, ownId)` é falso para o próprio;
  - salvar uma cópia velha → `ConcurrentUpdateException`;
  - o `CHECK` recusa `FLAT` sem preço e `TABLE` com preço; `UNIQUE (service_id, type_id)` recusa grupo duplicado;
  - reader: busca por trecho do nome em outra caixa; `status` filtra; `bandCount` soma as faixas de dois grupos; `findDetail` marca `stale = true` quando a unidade do tipo mudou depois do cadastro e `false` quando não; serviço desativado continua com a tabela.
- [ ] **Step 2: Rodar** com Docker → FAIL. **Step 3: Implementar** as peças acima (modelos: `EquipmentType*`, `ManufacturerRepositoryImpl`, `EquipmentTypeReaderImpl`). **Step 4: Rodar** `mvn -pl core/registry/registry-infrastructure test` com Docker → PASS.
- [ ] **Step 5: Commit:** `feat(registry): persist and read services`.

---

## Borda (`web`, `boot`)

### Tarefa 7: Beans, controller, request e ponta a ponta

**Files:**
- Modify: `RegistryBeans` (mapper, repository, reader e os 6 use cases do `services`, em seção própria).
- Create: `web/registry/controllers/ServicesController`; `web/registry/requests/ServiceRequest` (nome + `pricing` aninhado, com Bean Validation de nulo e `@Valid`); testes `ServicesControllerTest` (MockMvc, modelo: `ManufacturersControllerTest`) e casos novos em `RegistryEndToEndTest`.

**Interfaces:**
- Rotas da spec: `POST /services` (201 `UUIDResponse`), `GET /services` (`text`, `status`, `page`, `size`, máximo 100), `GET /services/{id}`, `PUT /services/{id}` (204), `POST /services/{id}/deactivation` e `/reactivation` (204). `Actor` vem do argument resolver, não do corpo. O controller **não** importa `registry-domain`.

- [ ] **Step 1: Testes que falham:**
  - `ServicesControllerTest`: `status=FOO` → 400; `kind` ausente → 400; corpo sem `pricing` → 400; 201 devolve o id; 204 nos `PUT` e nos dois `POST`; `GET /services` repassa `text`, `status` e a página.
  - `RegistryEndToEndTest` (Docker): Comercial cadastra um tipo de ar-condicionado (`BTU_PER_HOUR`), cria o serviço "Instalação" com tabela de duas faixas e faixa aberta, lê o detalhe (`stale = false`), muda a unidade do tipo para `KILOWATT` **antes de ter modelo** e lê de novo (`stale = true`); salva a tabela de novo com a unidade nova e o `stale` some; Técnico lê (200) e tenta criar (403); nome repetido → 409 `service_name_taken`; desativa e reativa; serviço desativado editado → 422 `service_deactivated`.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar** (modelos: `ManufacturersController` e a seção do catálogo na `RegistryBeans`).
- [ ] **Step 4: Rodar** `mvn test` completo, **com Docker** → PASS, inclusive o `BoundedContextRulesTest`.
- [ ] **Step 5: Commit:** `feat(web): expose the services catalog`.

### Tarefa 8: Fechamento

- [ ] **Step 1:** `mvn test` completo a partir de `backend/`, JDK 21, com Docker, verde; o resultado vai no corpo do PR (os testes de Docker, rodados ou não).
- [ ] **Step 2:** conferir o critério de aceite do [`README.md`](../system-design/04-services/README.md) (parte do backend) e se algum `open-questions.md` virou decisão.
- [ ] **Step 3:** abrir o PR para `develop` (`feat(registry): add the services catalog backend`), corpo com o que muda, por quê e o critério verificado ([`git-workflow.md`](../rules/git-workflow.md) §4).
