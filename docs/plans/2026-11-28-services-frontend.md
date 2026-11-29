# Catálogo de serviços (frontend) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar no frontend as telas do catálogo de serviços (lista, novo serviço e serviço com tabela de faixas), na web e no celular, fiéis aos 5 mockups aprovados.

**Architecture:** Uma feature `features/services/` (serviço HTTP, hooks, schemas, mensagens por código de erro, componentes e telas) com rotas finas em `app/routes/`, no padrão de `features/catalog/` e `features/customers/`. A casca ganha o item "Serviços". Quem pode editar chega às telas como propriedade `canEdit`, calculada na rota (`app/` compõe features; uma feature não importa outra). A lista de tipos para "Adicionar tipo de equipamento" chega por propriedade, também calculada na rota a partir do `catalog`. Testes por tela contra o serviço mockado.

**Tech Stack:** o esqueleto de [`2026-11-19-frontend-skeleton.md`](2026-11-19-frontend-skeleton.md): React 19, React Router (framework mode, SPA), TanStack Query + axios, React Hook Form + Zod, Tailwind v4 + shadcn/ui sobre Base UI, Vitest + Testing Library.

**Spec:** [`docs/system-design/04-services/`](../system-design/04-services/README.md): `usecases.md` (rotas da API, corpo do preço, erros), `domain-model.md` (limites e regras), `decisions.md` (ADR-1 a ADR-11), `design/` (5 mockups aprovados em 2026-11-28: <https://claude.ai/artifact/81CSopQ4AyMUDug9nCotpo>, fontes em `design/canvas/project/`). Regras: [`frontend.md`](../rules/frontend.md); skill `crm-frontend-add-feature`. Backend: [`2026-11-28-services-backend.md`](2026-11-28-services-backend.md). **O plano não redefine a spec.**

## Global Constraints

- Tudo roda a partir de `frontend/`, **pelo PowerShell**. Aceite de toda tarefa: `npm run typecheck && npm run lint && npm test && npm run build && npm run format:check` verde.
- **Nenhuma tela sem mockup aprovado.** A tabela "Cobertura dos mockups" diz que artboard cada tela segue em cada tamanho; tamanho sem artboard é **derivado** e vai à comparação final. Valor do mockup sem token do tema é **divergência**: sinalize ao usuário **antes** de escrever a tela (Tarefa 1).
- Só tokens do tema (`bg-panel`, `text-text-muted`, `cut-lg`, ...); nenhum valor avulso (um teste varre cor literal).
- Erro decide a tela pelo **`code`**, nunca pelo texto. As mensagens são as da tabela de erros de `usecases.md`; `type_not_found`, `type_deactivated` e `invalid_amount` repetem as do catálogo. `session_invalid` não é tratado na tela.
- **Limites e formatos:** nome do serviço **2 a 80**; preço **maior que zero, até 2 casas**; limite da faixa **maior que zero, até 3 casas, até 9 inteiros**. Valor digitado em pt-BR: só dígitos e **vírgula** (o ponto é recusado, nunca adivinhado: reaproveite a regra de `features/catalog/amount.ts` copiando o comportamento, sem importar de outra feature); o envio manda ponto. Unidades com os símbolos **kW**, **W**, **Wp**, **BTU/h**.
- **Corpo do preço** nos `POST` e `PUT`: `pricing: { kind: "FLAT" | "TABLE", price?, groups?: [{ typeId, unit, bands: [{ upperLimit, price }], openBandPrice? }] }`, as faixas **em ordem crescente do limite**.
- Salvar substitui a tabela inteira (ADR-10); desativar e reativar **sem confirmação**. Situação lida por forma (círculo cheio ou vazado) além da cor (`StatusChip`).
- Identificadores em inglês; texto de interface em pt-BR, frase com inicial minúscula de frase, verbos diretos nos botões. Ícone é SVG de traço (`lucide-react`).
- Commit: Conventional Commits, escopo `frontend`, em inglês, **sem `Co-Authored-By`**, `git add` com caminhos explícitos. Branch `feature/services-frontend`; **pergunte a base** antes da Tarefa 1. As telas precisam do backend de pé para o fechamento (Tarefa 8), mas as tarefas 2 a 7 rodam só com serviço mockado.

## Cobertura dos mockups

Artboards numerados como em [`design/README.md`](../system-design/04-services/design/README.md). **Derivado** = sem artboard no tamanho, vai à comparação final.

| Tela | Web (1280) | Celular (390) |
|---|---|---|
| Serviços, lista | 1 | 2 |
| Serviços, vazio e sem resultado | derivado | derivado |
| Serviços, visão do Técnico | derivado (sem botões de escrita) | derivado |
| Novo serviço (preço único) | derivado (formulário da tela 3 sem tabela) | 5 (com o erro de nome repetido) |
| Serviço com tabela (editar, salvar, desativar) | 3 | derivado (a tela 4 sem o estado desatualizado) |
| Serviço com tabela desatualizada (ADR-8) | derivado (grupo da tela 3 com o aviso da 4) | 4 |
| Serviço desativado | derivado (tela 3 só leitura e "Reativar serviço") | derivado |
| Barra de navegação inferior | n/a | tela 2 |
| Item "Serviços" na barra lateral | em todas as telas web | n/a |

## Review Focus

1. **Valor com ponto ou milhar:** `12.000` digitado no limite ou no preço **não** vira 12 nem 12000 em silêncio: recusado com a mensagem do campo; o envio manda ponto. → Tarefa 2.
2. **Técnico por URL:** abrir `/servicos/novo` ou o serviço sem poder editar não mostra botão de escrita e `/servicos/novo` volta para a lista. → Tarefas 4 a 6.
3. **Faixas na tela:** o "Acima de X" é derivado do limite anterior e muda ao digitar; remover uma faixa do meio reencadeia; limite menor ou igual ao anterior mostra o erro no campo, com ícone e texto, e **não envia**; grupo sem faixa e tabela sem tipo não enviam. → Tarefa 6.
4. **Tabela desatualizada:** o grupo com `stale = true` mostra o aviso e as faixas antigas somente leitura na unidade antiga; "Refazer faixas" abre a edição na unidade atual; salvar sem refazer **não** apaga nem reinterpreta as faixas antigas. → Tarefa 6.
5. **Troca entre Preço único e Tabela:** o que foi digitado no modo que saiu não vaza para o que entrou, e o envio leva só o modo escolhido. → Tarefas 5 e 6.
6. **Nome repetido (409) e edição concorrente:** a mensagem do `code` aparece no campo ou no alerta **sem perder o que foi digitado**; `concurrent_update` pede para recarregar. → Tarefas 5 e 6.

---

### Tarefa 1: Portão de divergências

Sem código. Leva ao usuário, com a recomendação, o que o mockup traz e o frontend atual ainda não tem. **As tarefas 3 em diante não começam antes da resposta.**

| Ponto | O que o mockup mostra | O que existe hoje | Recomendação |
|---|---|---|---|
| Barra inferior | Catálogo, Serviços e Usuários (3 itens) | a casca já tem Clientes, Catálogo e Usuários (`app-shell.tsx`) | acrescentar "Serviços" à lista existente (4 itens para Administrador), sem remover Clientes; **o mockup não mostra Clientes** |
| Segmentado "Preço único / Tabela" | controle de 2 opções, 44 px | não existe em `shared/ui` | componente da feature (`PricingModeToggle`), links de botão com `aria-pressed` |
| Altura do campo | 44 px na web, 48 px no celular | `Input` com variante `size` (já criada no catálogo) | usar a variante |
| Campo de seleção e caixa de marcar | `select` e checkbox | `NativeSelect` e `Checkbox` já em `shared/ui` | reutilizar |
| `Page<T>` | usado pelo catálogo | `shared/api/page.ts` | reutilizar |

- [ ] **Step 1:** levar a tabela ao usuário e registrar a resposta em `docs/system-design/04-services/design/README.md`. **Step 2:** nenhuma divergência nova aprovada além da tabela → seguir; qualquer outra descoberta depois entra na comparação final.

### Tarefa 2: Fundação da feature

**Files:** `src/features/services/{services.service.ts,services.messages.ts,services.schemas.ts,amount.ts,services.hooks.ts,pricing.ts}` e testes ao lado.

**Interfaces (Produces):**
- `services.service.ts`: tipos `ServiceStatus`, `PricingKind`, `ServiceSummary`, `ServiceDetail`, `PriceGroup`, `PricingInput` como em `usecases.md`; funções `listServices({text, status, page, size})`, `getService(id)`, `registerService(input)`, `updateService(id, input)`, `deactivateService(id)`, `reactivateService(id)`; mutações garantem o cookie CSRF como `catalog.service.ts`.
- `services.messages.ts`: `messageForCode(error)` com a tabela de erros de `usecases.md`; `UNIT_SYMBOL: Record<Unit, string>`.
- `amount.ts`: `parseDecimal(input: string, maxDecimals: number)` (preço usa 2, limite usa 3, até 9 inteiros) → `{ ok: true, value } | { ok: false, reason }`.
- `pricing.ts`: `fromAbove(bands: {upperLimit: string}[], index: number): string | null` (o "Acima de X" da faixa, nulo na primeira) e `validateBands(rows)` que acusa limite não maior que o anterior por índice.
- `services.hooks.ts`: `useServices`, `useService`, `useRegisterService`, `useUpdateService`, `useDeactivateService`, `useReactivateService`; chaves `["services", ...]`; salvar invalida a lista e o detalhe.
- `services.schemas.ts`: Zod do formulário (nome 2 a 80, modo, preço, grupos).

- [ ] **Step 1: Testes que falham:** `amount.test.ts` (`"12.000"` e `"12,0000"` recusados com a mensagem de só números e vírgula; `"350,5"` ok → `"350.5"`; zero e vazio recusados; 3 casas no limite ok, 3 casas no preço recusado); `pricing.test.ts` (`fromAbove` da 2ª faixa = limite da 1ª; `validateBands` com `[12, 12]` e `[18, 12]` acusa a posição 2); `services.messages.test.ts` (todo `code` de `usecases.md` tem texto; código desconhecido cai no texto padrão); `services.service.test.ts` e `services.hooks.test.tsx` (rotas, método, corpo com ponto decimal, invalidação).
- [ ] **Step 2: Rodar** `npm test` → FAIL. **Step 3: Implementar** (modelos: `catalog.service.ts`, `catalog.messages.ts`, `amount.ts`, `catalog.hooks.ts`). **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(frontend): add the services feature foundation`.

### Tarefa 3: Peças de UI

**Files:** `src/features/services/components/{service-row.tsx,pricing-mode-toggle.tsx,band-row.tsx,price-group.tsx,stale-notice.tsx}` e testes; `status-chip` e `panel` vêm de `shared/ui`.

**Interfaces (Produces):**
- `ServiceRow({ service })`: nome, preço (`Intl` em reais, fonte numérica do tema) ou "Tabela · N faixas", `StatusChip`; `<a>` para `/servicos/{id}` (cartão no celular, linha na web).
- `PricingModeToggle({ value, onChange, disabled })`: `aria-pressed`, 44 px.
- `BandRow({ index, fromAbove, unitSymbol, value, errors, readOnly, onChange, onRemove })`: o "Faixa N · acima de X" do mockup, campos de limite e preço lado a lado, "Remover faixa".
- `PriceGroup({ group, typeName, characteristicName, unitSymbol, stale, readOnly, ... })`: cabeçalho "Faixas pela <característica>, em <unidade>", faixas, "Adicionar faixa", caixa "Faixa aberta, acima do último limite" com o preço, o aviso de que sem ela o equipamento acima do último limite fica sem preço automático.
- `StaleNotice({ oldUnit, newUnit, onRedo })`: alerta com ícone e texto, ação "Refazer faixas em <unidade>".

- [ ] **Step 1: Testes que falham** (um por peça, com Testing Library): a linha mostra "R$ 350,00" para preço único e "Tabela · 7 faixas" para tabela; o toggle chama `onChange` e marca `aria-pressed`; `BandRow` mostra "acima de 5" para a faixa 2 e nenhuma para a 1, desabilita campos em `readOnly`, mostra o erro com ícone e texto; `StaleNotice` mostra as duas unidades e chama `onRedo`.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar** com **só tokens do tema**, conferindo cada peça com o artboard (3 e 4) em largura e espaçamento. **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(frontend): add the services UI pieces`.

### Tarefa 4: Casca (item "Serviços") e acesso

**Files:** Modify `src/app/layout/app-shell.tsx` (item e título), `bottom-nav` conforme a resposta da Tarefa 1; Create `src/app/routes/servicos.access.ts` (`useCanEditServices`, mesma regra de `catalogo.access.ts`); `src/app/routes.ts` (rotas `servicos`, `servicos/novo` **antes** de `servicos/:id`, com o comentário do porquê, como no catálogo); `src/app/routes/servicos._index.tsx`, `servicos.novo.tsx`, `servicos.$id.tsx` (finas, só compõem).

- [ ] **Step 1: Testes que falham:** o item "Serviços" aparece para os três papéis, ativo em `/servicos` e `/servicos/...`; `useCanEditServices` é verdadeiro para Administrador e Comercial e falso para Técnico; o título da página vem da casca; teste de rotas: `servicos/novo` não cai em `:id`.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar** (modelos: item "Catálogo" e `catalogo.access.ts`). **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(frontend): add the services item to the shell`.

### Tarefa 5: Lista e novo serviço

**Files:** `src/features/services/screens/{services.tsx,service-form.tsx}` e testes; ligadas às rotas da Tarefa 4.

**Interfaces:** `ServicesScreen({ canEdit })` (artboards 1 e 2): busca por nome, filtro de situação (ativos por padrão), lista de `ServiceRow`, botão "Novo serviço" só com `canEdit`, vazio e sem resultado. `ServiceForm({ mode: "create", canEdit, onSaved })` (artboard 5): nome, `PricingModeToggle`, preço único; **em Tabela mostra só o texto de ajuda** de que as faixas são montadas na tela do serviço depois de salvar; salvar cria e navega para `/servicos/{id}` se for Tabela, para a lista se for Preço único.

- [ ] **Step 1: Testes que falham** (serviço mockado): lista com 1 preço único e 1 tabela; busca e filtro repassados ao serviço; Técnico não vê "Novo serviço"; `/servicos/novo` sem poder editar volta para a lista; `service_name_taken` mostra "já existe um serviço com esse nome" no campo **sem limpar** o formulário; preço `"12.000"` mostra a mensagem do campo e não envia; trocar para Tabela e voltar mantém o preço digitado e o envio leva só o modo escolhido.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar**, na web e no celular a partir do mesmo componente (modelos: `manufacturers.tsx`, `model-form.tsx`). **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(frontend): add the services list and create screens`.

### Tarefa 6: Serviço com tabela

**Files:** `src/features/services/screens/service-detail.tsx` e teste.

**Interfaces:** `ServiceDetailScreen({ serviceId, canEdit, activeTypes })` (artboards 3 e 4): carrega `getService`; nome, `PricingModeToggle`, preço único ou os `PriceGroup`; "Adicionar tipo de equipamento" lista só os `activeTypes` (`{ id, name, characteristicName, unit }[]`, vindos da rota a partir do catálogo) que ainda não estão na tabela, e some quando todos já estão; faixas editadas em estado local, **enviadas inteiras** ao salvar; "Salvar alterações"; "Desativar serviço" (ou "Reativar serviço" no desativado, tudo somente leitura); `stale` mostra `StaleNotice` e as faixas antigas somente leitura na unidade antiga até "Refazer faixas", que limpa as faixas do grupo e passa a unidade atual.

- [ ] **Step 1: Testes que falham:** carrega uma tabela com 2 grupos e mostra "acima de" em cada faixa; editar o limite da faixa 1 atualiza o "acima de" da 2; remover a faixa do meio reencadeia; limite `[12, 12]` mostra o erro no campo e **não chama** `updateService`; grupo sem faixa e tabela sem grupo não enviam; marcar a faixa aberta exige o preço; salvar envia a tabela inteira, as faixas em ordem e `unit` de cada grupo; grupo `stale` mostra o aviso, as faixas antigas desabilitadas, e salvar sem "Refazer faixas" reenvia o grupo **com a unidade antiga** (não a reinterpreta); "Refazer faixas" limpa o grupo e envia a unidade atual; "Adicionar tipo" some quando todos os tipos ativos já estão na tabela; Técnico vê tudo somente leitura e sem botões; desativado mostra "Reativar serviço"; `service_deactivated`, `type_deactivated` e `concurrent_update` mostram a mensagem do `code` sem perder o que foi digitado.
- [ ] **Step 2: Rodar** → FAIL. **Step 3: Implementar** (a rota `servicos.$id.tsx` calcula `activeTypes` a partir dos hooks do catálogo e passa por propriedade). **Step 4: Rodar** → PASS.
- [ ] **Step 5: Commit:** `feat(frontend): add the service detail and price table screen`.

### Tarefa 7: Acessibilidade e responsividade

- [ ] **Step 1:** teste por tela (já escritos) cobre foco e rótulos: todo campo tem rótulo, erro ligado por `aria-describedby`, alvo de toque de 44 px nos botões e links das faixas.
- [ ] **Step 2:** conferir a largura de 390 e de 1280 sem rolagem horizontal; ajustar o que quebrar. **Step 3:** commit `feat(frontend): polish the services screens` se houver mudança.

### Tarefa 8: Fechamento

- [ ] **Step 1:** com o backend de pé (`feature/services-backend` mergeada), subir o stack local e percorrer cada tela com um serviço de preço único e outro com tabela de dois tipos.
- [ ] **Step 2: Comparação mockup × resultado**, campo a campo, para os artboards 1 a 5 (cores, espaçamento, tipografia, hierarquia, estrutura, comportamento) e para os derivados; reportar **toda** divergência ao usuário antes de fechar ([`docs/CLAUDE.md`](../CLAUDE.md), regra 7).
- [ ] **Step 3:** `npm run typecheck && npm run lint && npm test && npm run build && npm run format:check` verde; abrir o PR para `develop` (`feat(frontend): add the services catalog screens`) com o comando de verificação e a comparação no corpo.
