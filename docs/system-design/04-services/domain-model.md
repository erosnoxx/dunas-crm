# Domain model: 04-services

**Este arquivo é a fonte de verdade do domínio desta feature.** Nenhum `CLAUDE.md`, skill ou código o duplica: todos o referenciam. Casos de uso e códigos de erro: [`usecases.md`](usecases.md). Decisões: [`decisions.md`](decisions.md). Telas: [`design/`](design/README.md).

> Proposta para aprovação. O mockup está aprovado; este modelo e o `usecases.md` ainda não.

## Nota de proveniência

Modelado do zero, a partir das decisões do usuário em [`decisions.md`](decisions.md) e do mockup aprovado. O que **eu** escolhi sem decisão prévia do usuário está em ADR-9, ADR-10 e ADR-11.

## BC e subdomínio

BC **`registry`**, subdomínio **`services`** (ADR-1). Tudo mora em `com.crm.registry.domain.services`. Dependência de mão única `services → catalog`: o serviço referencia o **tipo de equipamento** por `UUID` e usa `MeasurementUnit` e `CharacteristicAmount` do `catalog`. O `catalog` não conhece o `services`.

## Aggregate

### `Service` (aggregate root)

O serviço de mão de obra e **todo o seu preço**. **Fronteira de consistência:** o serviço e o preço dele (único ou tabela inteira). A regra "tabela sem buraco, um grupo por tipo" só se verifica com a tabela inteira na mão, por isso o preço não é aggregate separado e a tabela é sempre gravada inteira (ADR-10). A unicidade do nome é do banco (`UNIQUE` sobre o nome em minúsculas), traduzida em `ConflictException` pelo repository.

| Campo | Tipo | Regra |
|---|---|---|
| `id` | `UUID` | gerado pelo domínio |
| `name` | `ServiceName` | de 2 a 80 caracteres |
| `status` | `ServiceStatus` | `ACTIVE` ou `DEACTIVATED` |
| `pricing` | `ServicePricing` | `FlatPricing` ou `TablePricing` (abaixo); sempre presente |

**Sem entidade interna:** o preço é objeto de valor, sem identidade própria, substituído inteiro a cada alteração.

**Referências:** o tipo de cada grupo da tabela é `UUID` do `EquipmentType` (mesmo BC, outro aggregate: fronteira própria, [`architecture.md`](../../rules/architecture.md) §6.1). Nenhuma referência a outro BC.

**Invariantes:**
- Só um serviço `ACTIVE` pode ser alterado.
- `pricing` é sempre válido (regras dos VOs abaixo): serviço sem preço não existe.
- Serviço desativado **guarda a tabela** (ADR-10); desativar não mexe no preço.

**Métodos de domínio:**

| Método | Efeito | Erros (`code`) |
|---|---|---|
| `register(name, pricing)` | cria `ACTIVE` | — |
| `edit(name, pricing)` | troca nome e preço (preço inteiro, ADR-10) | `service_deactivated` |
| `deactivate()` | `ACTIVE` → `DEACTIVATED` | `service_deactivated` (já está) |
| `reactivate()` | `DEACTIVATED` → `ACTIVE` | `service_not_deactivated` |
| `priceFor(typeId, currentUnit, amount)` | devolve o preço da execução para um equipamento, ou "sem preço"; **não muda estado** | — |

`priceFor` é a regra de "qual linha vale" (ADR-3, ADR-8, ADR-9). Sem endpoint nesta feature; coberta por teste unitário, e o orçamento a chamará. A unidade **atual** da característica do tipo entra por parâmetro, nunca por consulta ([`architecture.md`](../../rules/architecture.md) §6.4). Resultado:

| Situação | Retorno |
|---|---|
| preço único | o preço, qualquer que seja o equipamento |
| tabela, sem grupo para o `typeId` | sem preço |
| tabela, `currentUnit` diferente da unidade guardada no grupo (ADR-8) | sem preço |
| tabela, `amount` ausente (modelo sem o valor da característica, ADR-11) | sem preço |
| tabela, `amount` até o limite de alguma faixa | o preço da **primeira** faixa cujo limite é maior ou igual ao `amount` |
| tabela, `amount` acima do último limite, com faixa aberta | o preço da faixa aberta |
| tabela, `amount` acima do último limite, sem faixa aberta | sem preço (ADR-3) |

"Sem preço" é `Optional.empty()`: o chamador decide (o orçamento aceita preço digitado).

## Preço (objetos de valor)

`ServicePricing` é uma união fechada (`sealed`): sem campo "tipo de preço" com `if` espalhado.

| VO | Forma | Regra |
|---|---|---|
| `FlatPricing` | `ServicePrice` | um preço para toda execução |
| `TablePricing` | lista de `TypePriceTable` | **ao menos um** grupo; no máximo **um grupo por `typeId`** |
| `TypePriceTable` | `typeId` (UUID), `unit` (`MeasurementUnit`), lista de `PriceBand`, `openBandPrice` (`ServicePrice`, opcional) | **ao menos uma** faixa fechada; os limites crescem **estritamente**; `unit` é a unidade em que os limites foram cadastrados (ADR-8) |
| `PriceBand` | `upperLimit` (`CharacteristicAmount`), `price` (`ServicePrice`) | limite **incluso** (ADR-3); a faixa começa onde a anterior termina, então o início **não é guardado** |
| `ServicePrice` | `Money` | maior que zero, duas casas decimais |
| `ServiceName` | `StringValueObject` | de 2 a 80 caracteres |
| `ServiceStatus` | enum | `ACTIVE`, `DEACTIVATED` |

Por que não há buraco nem sobreposição: o único dado de uma faixa é o limite superior, e a ordem estrita dos limites é a única regra a conferir. O "acima de X" da tela é derivado do limite anterior; a primeira faixa vai de zero até o limite dela. A faixa aberta, quando existe, começa depois do último limite.

- `Money` vem de `shared-domain` (ADR-10) e aceita zero; **`ServicePrice` é o VO do subdomínio** que fecha o "maior que zero". `CharacteristicAmount` vem do `catalog` (maior que zero, até 3 casas, até 9 dígitos inteiros).
- O símbolo da unidade (kW, BTU/h) é texto de tela, nunca do domínio. Nenhum nome de serviço, tipo ou faixa fica fixo no código (ADR-2). `ServiceStatus` é enum porque o código age diferente por valor.
- Nenhum VO sobe para `shared-domain`: só este subdomínio usa preço de serviço.
- As mensagens de erro de cada VO vêm na implementação, em pt-BR minúsculo ([`code-style.md`](../../rules/code-style.md)).

## Specifications, Policies e Domain Services

Nenhum. A regra de escolha de faixa mora no `Service` (dono do preço), e as de forma moram nos VOs do preço. Os dados externos (unidade atual do tipo; tipo existe e está ativo) chegam por parâmetro ou são conferidos no use case. Não há decisão que varie por contexto.

## Ciclo de vida

Dois estados, como **enum com guardas no aggregate**, sem a base `StateMachine` (mesmo critério do [`02-catalog`](../02-catalog/domain-model.md)):

```
ACTIVE ──deactivate──▶ DEACTIVATED ──reactivate──▶ ACTIVE
```

| De | Para | Quem | Trava |
|---|---|---|---|
| `ACTIVE` | `DEACTIVATED` | Administrador ou Comercial | `service_deactivated` se já está |
| `DEACTIVATED` | `ACTIVE` | Administrador ou Comercial | `service_not_deactivated` se já está ativo |

Nada se apaga. Desativar o serviço não toca o preço; desativar um **tipo** no `catalog` não toca as linhas dele (ADR-10).

## Integration events

**Nenhum publicado, nenhum consumido.** Mesmo BC, mão única dentro dele. Quando o orçamento precisar do preço, o evento (ou a consulta) nasce com a necessidade, e isto vira ADR (ADR-1).

## Persistência

Migrations em `registry-infrastructure/src/main/resources/db/migration/registry/`, na sequência das que o BC já tem. FK para `equipment_types` é permitida (mesmo BC); nenhuma para outro BC. Colunas padrão: `id uuid PK`, `version`, `created_at`, `updated_at` ([`architecture.md`](../../rules/architecture.md) §8).

| Tabela | Colunas | Restrições e índices |
|---|---|---|
| `services` | `name`, `status`, `pricing_kind` (`FLAT` ou `TABLE`), `flat_price numeric(12,2)` (nulo na tabela) | `UNIQUE (lower(name))`; `CHECK`: `flat_price` preenchido se, e só se, `pricing_kind = 'FLAT'` |
| `service_price_groups` | `service_id`, `type_id`, `unit`, `open_band_price numeric(12,2)` (nulo sem faixa aberta) | `FK service_id → services`; `FK type_id → equipment_types`; `UNIQUE (service_id, type_id)` |
| `service_price_bands` | `group_id`, `position int`, `upper_limit numeric(12,3)`, `price numeric(12,2)` | `FK group_id → service_price_groups`; `UNIQUE (group_id, position)` |

- `unit` e `status` são texto com o nome do enum. A ordem das faixas é `position`; o domínio garante que o limite cresce.
- **A tabela é gravada inteira:** salvar substitui os grupos e as faixas do serviço, na mesma transação do `UPDATE` do serviço, sob o lock otimista do `version` (dois salvamentos ao mesmo tempo: o segundo recebe `ConcurrentUpdateException`, 409).
- A busca textual da lista casa o nome do serviço, sem diferenciar maiúsculas.
- **Sem seeder** (ADR-9): os preços entram pela tela.
