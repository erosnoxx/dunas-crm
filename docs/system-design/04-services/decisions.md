# Decisions: 04-services

ADRs **locais desta feature**. Decisão global ou de arquitetura do sistema não entra aqui: arquitetura vai em [`architecture.md`](../../rules/architecture.md), produto/global vai em [`00-overview.md`](../00-overview.md).

## ADR-1: subdomínio `services` no BC `registry`

**Contexto:** a tabela de preço usa o tipo de equipamento e a característica dele, que moram no `catalog`. Em um BC separado, o tipo seria `UUID` cru e a característica chegaria por integration event e projeção local, com atraso ([`architecture.md`](../../rules/architecture.md) §5.3), para um dado que muda raramente.

**Decisão:** decisão do usuário: `services` é um subdomínio do BC `registry`, pacote dentro de cada camada, com dependência de mão única `services → catalog` ([`02-catalog` ADR-1](../02-catalog/decisions.md)).

**Consequência:** a linha da tabela referencia o tipo como referência comum, gravada na mesma transação. O orçamento futuro, que vai consultar o preço de fora do BC, resolve isso quando for modelado (por `orchestration` ou por UUID cru). Reabrir seria um ADR novo.

## ADR-2: serviço é mão de obra abstrata; o preço é único ou uma tabela

**Contexto:** "Instalação" é o mesmo serviço para ar-condicionado e inversor, e o preço muda com o tamanho do equipamento. Um serviço por equipamento explodiria a lista a cada modelo novo.

**Decisão:** decisão do usuário (opção A da conversa): **um serviço tem nome e situação, e um preço único ou uma tabela**. A tabela tem linhas de **tipo de equipamento + faixa da característica do tipo + preço**. Serviço sem equipamento (visita técnica) tem preço único. Nenhum nome de serviço, tipo ou faixa fica fixo no código ([`00-overview.md`](../00-overview.md)).

**Consequência:** o orçamento tem uma linha só ("Instalação"), e o sistema escolhe o preço pelo equipamento. A tabela usa a característica que o tipo já tem; a segunda característica por tipo ([`02-catalog` ADR-3](../02-catalog/decisions.md)) é cadastro novo, sem mudar este modelo. Um serviço por tipo ("Instalação de ar", "Instalação de inversor") continua possível, bastando a tabela ter um tipo só.

## ADR-3: faixa guarda só o limite superior, inclusivo; a tabela não tem buraco

**Contexto:** os exemplos do dono vinham como "até 12 mil, de 15 a 18, de 18 a 24": com buraco entre 12 e 15 e o 18 em duas faixas.

**Decisão:** decisão do usuário ("tabela sem buracos"): cada linha guarda **só o limite superior da faixa, incluso** ("até 12.000", "até 18.000", "até 24.000"). Cada faixa começa onde a anterior termina, então não há buraco nem sobreposição por construção. A última linha pode ser **aberta** ("acima de 24.000"), com preço próprio. Valor acima do último limite, sem faixa aberta, **não tem preço automático**.

**Consequência:** o preço de qualquer valor de característica é único e determinado. Caso excepcional (equipamento de 60 ou 80 mil BTU/h) se resolve **cadastrando mais uma linha**: a tabela comporta qualquer caso, sem exceção de código. Quando o equipamento não tem preço na tabela, o orçamento aceita preço digitado (regra do orçamento, fora desta feature).

## ADR-4: o catálogo guarda só o preço vigente; o orçamento congela uma cópia

**Contexto:** a empresa reajusta preço, e um orçamento antigo precisa continuar com o preço da época.

**Decisão:** decisão do usuário: o catálogo guarda **só o preço vigente**, sem histórico (mesma decisão do `catalog`, [ADR-8](../02-catalog/decisions.md)). Quem precisa do preço da época é o **orçamento**, que grava uma cópia ao ser feito. Reajuste de preço **nunca atinge orçamento fechado**: seria injusto com o cliente.

**Consequência:** reajustar a tabela não altera orçamento já feito. Quem quiser o preço novo faz **um orçamento novo, que descarta o anterior**; o orçamento antigo não é recalculado. Essa regra (congelar, descartar e substituir) é da feature de orçamento, que a modela; este catálogo só garante que a consulta de preço devolve o valor vigente. Auditoria de mudança de preço fica fora; entra como esforço próprio quando fizer sentido.

## ADR-5: variante por escopo é outro serviço

**Contexto:** no comprovante da Master Fit, "Reparo elétrico — Elgin 80.000 BTUs" aparece com dois preços, R$ 350 (troca das borneiras) e R$ 450 (borneiras e contatora). O que muda o preço é o **escopo**, não a característica do equipamento.

**Decisão:** decisão do usuário (sobre a minha proposta): cada escopo é **um serviço com preço único** ("Reparo elétrico: troca de borneiras" a R$ 350, "Reparo elétrico: borneiras e contatora" a R$ 450). Não existe um segundo eixo de variante dentro do serviço.

**Consequência:** o modelo fica simples (nome, situação, preço único ou tabela). Custo: a lista cresce uma linha por escopo, e reparo com preço que depende também do tamanho do equipamento pede tabela dentro do serviço de escopo. Se o uso mostrar que os escopos precisam de agrupamento, é um ADR novo.

## ADR-6: permissões iguais às do catálogo

**Decisão:** decisão do usuário (sobre a minha proposta): Administrador e Comercial cadastram e alteram; os três papéis consultam, como no [`02-catalog` ADR-6](../02-catalog/decisions.md).

**Consequência:** preço de serviço é dado comercial que o técnico precisa ler; quem altera é quem fecha venda.

## ADR-7: todo serviço é cobrado por execução

**Contexto:** o comprovante mostra "1 serv." e serviço poderia ser cobrado por hora, por metro ou por ponto adicional.

**Decisão:** decisão do usuário: o preço de um serviço é **por execução**, nunca por hora ou outra unidade. O serviço não tem unidade de cobrança; a quantidade ("2 instalações") é do orçamento.

**Consequência:** modelo mais simples. Um item cobrado por metro ou por hora não cabe aqui, e seria um ADR novo.

## ADR-8: a linha da tabela guarda a unidade junto com o limite

**Contexto:** a faixa é medida na unidade da característica do tipo (BTU/h, kW). O `catalog` só trava a unidade de um tipo que tem modelos ([`02-catalog` ADR-4](../02-catalog/decisions.md)), então um tipo sem modelos, mas com tabela de preço, pode ter a unidade trocada e as faixas passam a significar outra coisa. O `catalog` não pode consultar o `services` (mão única, ADR-1).

**Decisão:** decisão do usuário (opção 1 da conversa): cada linha guarda **a unidade em que o limite foi cadastrado**, ao lado do tipo e do limite. Na consulta, se a unidade da característica do tipo for diferente da guardada na linha, o preço devolvido é **"sem preço"** até alguém refazer a tabela.

**Consequência:** nenhum preço sai errado em silêncio, e o `catalog` continua sem enxergar o `services`. Custo: uma coluna a mais e uma tabela a refazer quando a unidade muda, caso raro (edição de Administrador). Inverter a dependência foi descartado: quebraria o ADR-1.

## ADR-9: sem consulta de preço exposta; carga inicial à mão

**Contexto:** o orçamento, único consumidor do preço, ainda não existe. Os preços reais estão com o dono.

**Decisão:** decisão do usuário: esta feature **não expõe** consulta nem simulação de preço, e o orçamento as cria quando for modelado. A regra de qual linha vale para um tipo e um valor mora no domínio do serviço e é coberta por teste unitário (*proposta minha*, para a regra não nascer sem teste). Os preços entram **por cadastro à mão**, sem seeder: dado de dinheiro não vem de suposição minha.

**Consequência:** nenhum endpoint de leitura de preço fica sem chamador. A tela de cadastro é o único lugar onde se vê a tabela.

## ADR-10: decisões menores minhas (domínio)

Decisões do usuário: "pode decidir sozinho". Cada uma é revisável no `domain-model.md`:

- **Valor em reais** com o VO `Money` do `shared`, sem moeda escolhida pelo usuário.
- **Nome do serviço único** entre os serviços, como no catálogo.
- **A tabela é editada inteira de uma vez** (substitui as linhas), em vez de linha a linha: mantém a regra "sem buraco" verificável em um único lugar.
- **Serviço desativado** continua com a tabela guardada, e não é oferecido ao orçamento. **Tipo desativado** no `catalog` não apaga as linhas dele.

## ADR-11: tipo sempre tem característica; modelo sem o valor dela fica sem preço automático

**Contexto:** a característica do tipo é única, e a definição existe sempre ([`02-catalog` ADR-3](../02-catalog/decisions.md)); só o **valor** no modelo pode faltar (`required = false`). A linha de tabela exige o valor para escolher a faixa.

**Decisão:** (*minha*, fechando a pendência) todo tipo pode ter tabela, porque todo tipo tem definição de característica e, portanto, unidade. Equipamento sem o valor da característica **não tem preço automático** (mesma saída de "acima do último limite"); o orçamento aceita preço digitado.

**Consequência:** nenhuma regra nova no catálogo. Quem quer preço automático para um tipo marca a característica como obrigatória no cadastro do tipo.
