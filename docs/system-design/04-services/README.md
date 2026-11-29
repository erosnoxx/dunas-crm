# 04: Catálogo de serviços

## Objetivo

O cadastro do que a DUNAS cobra de **mão de obra** (instalação, manutenção, visita técnica), com o preço de cada serviço. É a única fonte de preço de serviço: o orçamento e a proposta (features futuras) precificam a partir dele. O serviço é abstrato ("Instalação"), e o preço varia por **tabela** conforme o tipo de equipamento e a característica dele (capacidade em BTU/h, potência em kW), a partir do [`02-catalog`](../02-catalog/).

## Escopo desta feature

**Dentro:**
- Serviço: cadastrar, editar, desativar e reativar.
- Preço do serviço: **único** (visita técnica) ou **tabela** de linhas por tipo de equipamento e faixa da característica do tipo (ADR-2, ADR-3).
- Preço **por execução** do serviço, em reais (ADR-7).
- Listagem com busca e filtro por situação, na web e no celular.
- Permissões: Administrador e Comercial cadastram e alteram; os três papéis consultam (ADR-6).
- Telas e mockup, a definir antes de fechar o domínio.

**Fora (features futuras ou sem demanda):**
- **Orçamento e proposta:** consomem este catálogo e **congelam uma cópia do preço** no momento em que são feitos (ADR-4). A conta, o documento e as condições comerciais são da feature de orçamento.
- **Kit de energia solar vendido como pacote** (equipamentos e serviços por um valor só, como na proposta da DUNAS): é composição de orçamento, não serviço de catálogo.
- **Consulta e simulação de preço** ("qual o preço para este tipo e valor"): sem chamador até existir o orçamento, então não há caso de uso nem tela dela aqui (ADR-9). A regra de qual linha vale mora no domínio e é testada.
- **Quantidade e unidade de cobrança** (hora, metro, ponto): todo serviço é por execução (ADR-7); a quantidade é do orçamento.
- **Histórico de preço** (quem mudou o quê, quando): o catálogo guarda só o preço vigente (ADR-4).
- **Reajuste em massa** da tabela e **preço por cliente** ou por contrato.
- **Material, peça e deslocamento** como itens de preço: este catálogo é mão de obra.

## Bounded contexts envolvidos

Subdomínio **`services`** do BC `registry`, pacote dentro de cada camada, como `catalog` e `customers` ([`02-catalog` ADR-1](../02-catalog/decisions.md), [`architecture.md`](../../rules/architecture.md) §4.4). Enxerga `catalog` de mão única (o tipo e a característica dele); `catalog` nunca enxerga `services`. Nenhuma referência a outro BC, nenhum integration event.

## Dependências de outras features

- [`01-iam`](../01-iam/): papéis e sessão.
- [`02-catalog`](../02-catalog/): tipo de equipamento e a característica dele, que são o eixo da tabela de preço.

## Base de código já existente

Nenhuma de domínio de serviço. O subdomínio `catalog` já tem o tipo (com uma característica por tipo) e o modelo (com o valor dela); o padrão de VO, repository e use case vem dele e do `customers`.

## Como este documento foi produzido

Brainstorming com o usuário em 2026-11-27 e 2026-11-28, a partir de dois documentos reais da empresa (um comprovante de serviço executado e uma proposta de energia solar) e de exemplos de preço de instalação de ar-condicionado passados pelo dono. As decisões estão em [`decisions.md`](decisions.md); todas foram aprovadas pelo usuário. Mockup aprovado em 2026-11-28; `domain-model.md` e `usecases.md` seguem para a aprovação da spec.

## Critério de aceite

- [ ] `mvn test` passa, a partir de `backend/` (inclui os testes de arquitetura)
- [x] Artefato visual em `design/` gerado e aprovado antes de fechar `domain-model.md`/`usecases.md`
- [ ] Plano de implementação em `docs/plans/` e executado
- [ ] Frontend: telas do mockup aprovado; comparação mockup × resultado
