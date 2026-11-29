# Use cases: 04-services

Forma dos use cases (sem interface, sem sufixo, `@UseCase`, `commands` e `queries`): [`architecture.md`](../../rules/architecture.md) §7. Domínio: [`domain-model.md`](domain-model.md). Telas: [`design/`](design/README.md).

> Proposta para aprovação.

## Convenções desta feature

**Quem age e permissões** (ADR-6): iguais às do catálogo ([`02-catalog/usecases.md`](../02-catalog/usecases.md)). O `Actor` chega montado pela `web`; o papel é checado **no use case**, com `requireAnyRole`. A regra mora numa classe do próprio subdomínio, `ServiceAccess`, para os commands não a repetirem.

| | Administrador | Comercial | Técnico |
|---|---|---|---|
| Consultar serviço e preço | ✔ | ✔ | ✔ |
| Cadastrar, editar, desativar e reativar | ✔ | ✔ | recusado (`forbidden`, 403) |

**Pacotes.** `com.crm.registry.application.services.usecases.commands` e `.queries`; contratos em `com.crm.registry.application.services.contracts.{repositories,readers}`. Pode importar `catalog` (mão única).

**Listagem.** `Pageable` com ordem padrão por nome; `status` padrão `ACTIVE`, `ALL` mostra os dois; busca de texto "contém", sem diferenciar maiúsculas.

**Nenhum use case lê o relógio:** a feature não tem data de negócio.

**O preço entra como corpo único** nos dois commands de gravação (a tela salva tudo de uma vez, ADR-10):

```
pricing:
  kind: FLAT | TABLE
  price:  (FLAT)   valor em reais
  groups: (TABLE)  [ { typeId, unit, bands: [ { upperLimit, price } ], openBandPrice? } ]
```

As faixas chegam **na ordem crescente do limite**; o servidor não reordena, valida (`price_band_not_ascending`). O `unit` do grupo é o que a pessoa viu ao digitar; o servidor o guarda como veio e **não** o compara com a unidade atual do tipo: se o tipo mudou nesse meio-tempo, o grupo fica "desatualizado" na leitura (ADR-8), sem preço errado em silêncio.

## Commands

### `RegisterService`

- **Pacote:** `...services.usecases.commands`. **Anotação:** `@UseCase`.
- **Entrada:** ator, `name`, `pricing`.
- **Pré-condições:** papel Administrador ou Comercial (`ForbiddenException`, `forbidden`). Nome livre, sem diferenciar maiúsculas (`ConflictException`, `service_name_taken`: o use case confere antes, para a resposta amigável, e o `UNIQUE` do banco é a rede contra a corrida, que sai como 409 genérico). Cada `typeId` da tabela existe (`type_not_found`) e está ativo (`type_deactivated`). Unidade, preço e limite são válidos (400).
- **Ordem das checagens:** formato (400) e regras do aggregate (forma da tabela, 422) vêm antes de `service_name_taken`, porque `Service.register` as reúne numa só chamada.
- **Fluxo:** 1. Confere os tipos (leitura do `EquipmentTypeReader`). 2. Monta o `ServicePricing`. 3. `Service.register(name, pricing)`. 4. Salva.
- **Retorno:** `UUIDResponse`. **Endpoint:** `POST /services`.

### `UpdateService`

A tela do serviço salva nome e preço juntos (substitui a tabela inteira).

- **Entrada:** ator, `serviceId`, `name`, `pricing`.
- **Pré-condições:** papel; serviço existe (`service_not_found`) e está ativo (`service_deactivated`); nome livre (`service_name_taken`). Tipos: **cada tipo novo na tabela** precisa existir e estar ativo (`type_not_found`, `type_deactivated`); um tipo que **já estava** na tabela continua aceito mesmo desativado, porque desativar tipo não apaga linha (ADR-10) e, sem isso, a tabela não poderia ser salva.
- **Fluxo:** 1. Carrega o serviço. 2. Confere os tipos novos. 3. `edit(name, pricing)`. 4. Salva (lock otimista, 409 em salvamentos simultâneos).
- **Pós-condições:** preço antigo substituído por inteiro; trocar de tabela para preço único (ou o contrário) descarta o que não vale mais. Orçamento já feito não é afetado (ADR-4): ele guarda a própria cópia.
- **Endpoint:** `PUT /services/{serviceId}`.

### `DeactivateService` e `ReactivateService`

Mesma forma dos do catálogo: ator, id; carrega; chama o método de domínio; salva. Sem evento, sem confirmação. Papel Administrador ou Comercial.

| Use case | Endpoint | Erros específicos |
|---|---|---|
| `DeactivateService` | `POST /services/{id}/deactivation` | `service_not_found`, `service_deactivated` |
| `ReactivateService` | `POST /services/{id}/reactivation` | `service_not_found`, `service_not_deactivated` |

## Queries

Todas `@UseCase(transactional = false)`, abertas aos três papéis. Não carregam aggregate: leem por contrato de leitura em `registry-application` (`ServiceReader`) e devolvem projeção ([`architecture.md`](../../rules/architecture.md) §7.1). Sem cache: lista pequena, e o banco é a fonte de verdade.

### `ListServices`

- **Entrada:** `text`, `status`, `Pageable`; o filtro é o `ServiceFilter`.
- **Retorno:** `Page<ServiceSummary>`: `id`, `name`, `status`, `pricingKind` (`FLAT` ou `TABLE`), `price` (só no preço único) e `bandCount` (só na tabela: o total de faixas fechadas, somadas as dos grupos, como "Tabela · 7 faixas" no mockup).
- **Endpoint:** `GET /services`.

### `GetService`

- **Entrada:** `serviceId`.
- **Retorno:** `ServiceDetail`: `id`, `name`, `status`, `pricingKind`, `price` (preço único) ou `groups` (tabela). Cada grupo: `typeId`, `typeName`, `characteristicName`, `unit` (a guardada), `currentUnit` (a atual da característica do tipo), `stale` (`unit` ≠ `currentUnit`, ADR-8), `bands` (`upperLimit`, `price`) e `openBandPrice`. A tela usa `stale` para o aviso "Tabela desatualizada".
- **Endpoint:** `GET /services/{serviceId}`. Erro: `service_not_found`.

O "Adicionar tipo de equipamento" da tela usa a `ListEquipmentTypes` do catálogo (`status=ACTIVE`), sem chamada nova.

## Erros

Contrato público ([`architecture.md`](../../rules/architecture.md) §7.3). Códigos únicos no BC; os que vêm do catálogo mantêm o código e a mensagem de lá.

| `code` | Status | Mensagem (pt-BR) | Quando |
|---|---|---|---|
| `forbidden` | 403 | você não tem permissão para isto | papel sem direito de escrever |
| `service_not_found` | 404 | serviço não encontrado | id inexistente |
| `service_name_taken` | 409 | já existe um serviço com esse nome | nome repetido |
| `service_deactivated` | 422 | este serviço está desativado | editar ou desativar de novo |
| `service_not_deactivated` | 422 | este serviço não está desativado | reativar quem está ativo |
| `price_table_empty` | 422 | a tabela precisa de ao menos um tipo de equipamento | `TABLE` sem grupo |
| `price_table_type_duplicated` | 422 | o tipo de equipamento aparece mais de uma vez na tabela | dois grupos do mesmo `typeId` |
| `price_table_type_without_bands` | 422 | cada tipo da tabela precisa de ao menos uma faixa | grupo sem faixa fechada |
| `price_band_not_ascending` | 422 | o limite de cada faixa precisa ser maior que o da anterior | limite menor ou igual ao anterior |
| `type_not_found` | 404 | tipo não encontrado | `typeId` inexistente (do catálogo) |
| `type_deactivated` | 422 | este tipo está desativado | tipo **novo** na tabela, desativado (do catálogo) |
| `invalid_price` | 400 | o preço precisa ser maior que zero, com até 2 casas decimais | `ServicePrice` inválido |
| `invalid_amount` | 400 | o valor precisa ser maior que zero, com até 3 casas decimais | limite de faixa inválido (do catálogo) |
| `concurrent_update` | 409 | o registro foi alterado ao mesmo tempo por outra operação; tente de novo | lock otimista (kernel) |

Nome fora do tamanho sai como 400 pela validação do VO, com a mensagem do próprio VO. Unidade fora do enum: 400.

## Consumo de integration event

Nenhum (ver [`domain-model.md`](domain-model.md)).

## Fora de escopo

- **Consulta e simulação de preço** (`priceFor` não tem endpoint): o orçamento a chama quando existir (ADR-9).
- **Apagar** serviço: só desativa, como no catálogo.
- **Reajuste em massa, preço por cliente, histórico de preço** (README da feature).
- **Tela do Técnico:** segue o padrão aprovado do catálogo (só consulta).
- **Energia solar como pacote:** assunto da feature de orçamento ([`open-questions.md`](open-questions.md)).
