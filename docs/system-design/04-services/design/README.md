# design/: 04-services

Artefatos visuais de validação de UX/UI desta feature.

**Regra 6** ([`docs/CLAUDE.md`](../../../CLAUDE.md)): antes de fechar `domain-model.md` e `usecases.md`, é obrigatório gerar um artefato visual aqui, com descrição do que ele representa e **quais decisões de UX ele ajudou a validar**.

**Regra 7**: nenhuma tela, nova ou redesenhada, é implementada sem mockup previamente aprovado aqui. A implementação final é **pixel perfect** em relação a ele, e termina com comparação explícita mockup × resultado.

## Artefatos

Canvas com 5 telas na identidade DUNAS (tema escuro, [`tokens.json`](../../../design-system/tokens.json)): <https://claude.ai/artifact/81CSopQ4AyMUDug9nCotpo>. O código-fonte das telas está em [`canvas/project/`](canvas/project/) (um `.dc.html` por tela e o `canvas.json`). **Status:** aprovadas pelo usuário em 2026-11-28.

| # | Tela | O que valida | Status |
|---|---|---|---|
| 1 | Serviços, web | Novo item "Serviços" no menu; lista com busca e filtro de situação; a coluna Preço mostra o valor (preço único) ou "Tabela por equipamento" com o número de faixas; situação por forma (círculo cheio ou vazado), além da cor | aprovado |
| 2 | Serviços, celular | Os mesmos dados em cartões; a barra inferior passa a ter três itens (Catálogo, Serviços, Usuários); botão "Novo serviço" fixo acima da barra | aprovado |
| 3 | Serviço, web (tabela de faixas) | Preço único ou tabela; a tabela agrupa por tipo de equipamento, com a unidade da característica; cada linha só tem o limite superior (incluso) e o preço, e a coluna "Faixa" mostra o "Acima de" da faixa anterior, para a ausência de buraco ficar visível (ADR-3); faixa aberta opcional; aviso de que, sem ela, o equipamento acima do último limite fica sem preço automático; salvar substitui a tabela inteira; "Desativar serviço" sem confirmação | aprovado |
| 4 | Serviço, celular (tabela desatualizada) | Estado do ADR-8: a unidade do tipo mudou, as faixas antigas ficam somente leitura com a unidade antiga, o aviso diz que o tipo fica sem preço até refazer, e a ação "Refazer faixas" leva à edição; cada faixa vira um bloco com limite e preço lado a lado | aprovado |
| 5 | Novo serviço, celular, com erro | Nome repetido com ícone e texto, não só cor (ADR-10); escolha entre Preço único e Tabela; para Tabela, as faixas são montadas na tela do serviço, depois de salvar | aprovado |

## Decisões de UX que as telas propõem

- **"Serviços" é um item de menu próprio**, ao lado de Catálogo e Usuários, e não uma aba do Catálogo (que é de equipamento).
- A tabela é **editada inteira e salva de uma vez**; não há edição de linha isolada (ADR-10).
- A faixa mostra **só o limite superior**; o início é derivado da faixa anterior (ADR-3).
- Tabela desatualizada por mudança de unidade é **estado visível** com ação de correção, não erro silencioso (ADR-8).
- Administrador e Comercial editam; o Técnico só consulta (ADR-6). A tela do Técnico não foi desenhada: segue o padrão aprovado do catálogo (sem botões de edição, com o aviso de que o papel só consulta).

## O que o mockup não mostra e a implementação precisa decidir sem inventar

- **Erros de faixa:** limite menor ou igual ao da faixa anterior, limite ou preço vazio, preço zero ou negativo. A regra é do domínio (`domain-model.md`); a tela mostra o erro no campo, com ícone e texto, como a tela 5.
- **Tabela vazia de um tipo** e **serviço sem nenhum tipo** na tabela: o comportamento fecha em `usecases.md`.
- **"Adicionar tipo de equipamento"** lista só os tipos que ainda não estão na tabela; quando todos já estão, o link some.
- Só o tema escuro foi desenhado; o tema claro de campo segue a confirmar ([`README`](../../../design-system/README.md)).
- **Dados de exemplo:** só os R$ 350 e R$ 450 do reparo vêm de um comprovante real. Todos os outros valores e faixas são ilustrativos. O design system DUNAS não foi instalado no canvas: os tokens foram aplicados à mão a partir do `tokens.json`, como no `02-catalog`.

## Divergências aprovadas na implementação (2026-11-29)

Resposta do usuário ao portão da Tarefa 1 de [`2026-11-28-services-frontend.md`](../../../plans/2026-11-28-services-frontend.md):

- **Barra inferior:** o artboard 2 mostra Catálogo, Serviços e Usuários, sem Clientes. Aprovado **acrescentar "Serviços" aos itens que a casca já tem** (quatro para o Administrador: Clientes, Catálogo, Serviços, Usuários), sem remover Clientes.
- **Segmentado "Preço único / Tabela":** componente da feature (`PricingModeToggle`), botões com `aria-pressed`, 44 px.
- **Reaproveitados do que existe:** `Input` com a variante `size` (44 px na web, 48 px no celular), `NativeSelect`, `Checkbox` e `Page<T>` de `shared/api/page.ts`.
- **Novo serviço em "Tabela" (aprovada em 2026-11-29):** o artboard 5 diz que as faixas se montam na tela do serviço depois de salvar, mas o backend recusa `TABLE` sem grupo (`price_table_empty`, 422). Em "Tabela" a tela Novo serviço mostra os mesmos grupos da tela do serviço (escolher o tipo, montar as faixas) e envia tudo no `POST`; salvar abre o serviço. Não muda o domínio nem o backend. O seletor do "Adicionar tipo de equipamento" (um `select` dos tipos ativos que ainda não estão na tabela) não existe nos mockups: é derivado.
