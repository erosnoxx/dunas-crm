# Comparação mockup × resultado: 04-services

Etapa de comparação da regra 7 ([`docs/CLAUDE.md`](../../../CLAUDE.md)): cada tela de serviços contra os artboards aprovados ([`README.md`](README.md); fontes em `canvas/project/*.dc.html`). Nada aqui é aceito em silêncio: o que diverge está nas seções 3 a 5, **para o usuário decidir**.

## 1. Como foi comparado

- **Mockup:** leitura do markup dos artboards (valores em estilo inline: cor, tamanho, peso, altura, espaçamento, colunas).
- **Resultado:** o stack local rebuildado com o código desta branch (backend do PR #17 incluso), aberto no Chrome. Web em 1280 de largura; **celular em 390 por um `iframe` de 390 px na mesma origem** (a janela do Chrome não estreita abaixo de ~500 px; as media queries valem para o `iframe`). Medido com `getComputedStyle` e `getBoundingClientRect` na tela do serviço com tabela (web) e conferido por captura nas telas de celular.
- **Visual:** capturas do resultado olhadas contra o markup; **nenhuma comparação pixel a pixel** com o mockup renderizado.
- Dados: serviço de preço único (Visita técnica, R$ 120,00), serviço com tabela de dois tipos (Instalação: Ar-condicionado em BTU/h com 3 faixas e faixa aberta; Inversor em kW com 3 faixas) e serviço com grupo desatualizado (tipo "Bomba solar" de W para kW). Desativar e reativar foram exercitados ao vivo.

## 2. Corrigido durante a comparação

| Achado | Onde | Correção |
|---|---|---|
| "Faixas pela btus": a característica do catálogo é "BTUs" e o texto baixava todas as letras | cabeçalho do grupo e aviso "sem faixa aberta" | baixa só a inicial quando a palavra não é sigla; teste novo |
| Faixa antiga (grupo desatualizado) sem a legenda do artboard 4 ("até 12000 W (unidade antiga)", rótulo "Limite" sem unidade) | celular | prop `legacy` na faixa; teste novo |
| Grupo desatualizado em serviço **desativado** ainda mostrava "Refazer faixas" | detalhe, somente leitura | a ação some em somente leitura; teste novo |

## 3. Medido, igual ao artboard 3 (web, 1280)

Painel 900 px, fundo `panel`, contorno `line`, padding 24, intervalo 20; título 36/40 peso 700 (Chakra Petch); campo de nome 440 × 44, fundo `ground`, contorno `line-strong`; segmentado 440 px, botões de 44 px, 14 px peso 600; grupo com fundo `nav` e contorno `line`; título do grupo 20/24 peso 600; linha de faixa em colunas 200/220/220/44, intervalo 12, padding 8/16; campos de 44 px; preço em Chakra Petch 600, limite em IBM Plex Sans 400; "Remover faixa" de 44 × 44. Sem rolagem horizontal.

## 4. Celular (390): conferido

- Lista (artboard 2), novo (artboard 5), serviço (artboard 4 e a parte sem aviso do 3): campos de 48 px na tela de formulário e de 44 px nos filtros da lista, legendas "Faixa N · acima de X unidade", limite e preço lado a lado, "Remover faixa", "Adicionar faixa", caixa da faixa aberta, "Refazer faixas em kW", barra de ação fixa com "Salvar alterações" e "Desativar serviço", barra inferior com quatro itens.
- **Sem rolagem horizontal** em nenhuma das quatro telas e **nenhum botão, link ou campo com menos de 44 px** (a caixa de marcar fica fora da conta).
- O erro de preço aparece com ícone, texto e contorno de 2 px (conferido na web; o de nome repetido tem o mesmo componente).

## 5. Divergências e estados sem mockup (decisão do usuário)

| Item | Mockup | Resultado | Situação |
|---|---|---|---|
| Barra inferior | Catálogo, Serviços, Usuários | Clientes, Catálogo, Serviços, Usuários | aprovada (portão da Tarefa 1) |
| Novo serviço em "Tabela" | só nome e texto de ajuda; faixas depois de salvar | grupos e faixas na própria tela | aprovada (o backend recusa `TABLE` sem grupo) |
| Seletor de "Adicionar tipo de equipamento" | só o link | um `select` dos tipos ativos que faltam | derivado, a aprovar |
| Milhar | limites e "acima de" como "12.000" | "12000" (o campo recusa ponto, e o valor volta sem milhar) | a aprovar |
| Preço no campo | "280,00" | "280,00" (duas casas, como o mockup) | igual |
| Aviso de salvar | não desenhado | toast "Alterações salvas" | derivado, a aprovar |
| Lista | sem paginação | uma página de 100 serviços | derivado, a aprovar |
| "Remover tipo" no celular | só desenhado na web | também no celular | derivado, a aprovar |
| Vazio, sem resultado e desativado | não desenhados | textos próprios, no padrão do catálogo | derivados, a aprovar |
| Visão do Técnico | não desenhada | aviso de que só consulta, sem botões e campos desabilitados | derivada, no padrão do catálogo |
| Serviço desatualizado na web | só o celular (artboard 4) | aviso e faixas antigas na grade da web | derivado |
| Texto de ajuda do segmentado na web | "O preço é por execução do serviço. Na tabela, ..." | igual no detalhe; no novo, o texto da divergência aprovada | derivado |

## 6. O que não foi feito

- Comparação pixel a pixel com o mockup renderizado e a medição de cada elemento do celular com `getComputedStyle` (só a web foi medida; o celular foi conferido por captura e por largura, rolagem e alvo de toque).
- Só o tema escuro (o tema claro de campo segue a confirmar no design system).
- Foco, ordem do `Tab` e leitor de tela: cobertos por teste (rótulos, `aria-describedby`, `aria-pressed`), não por navegação real.
