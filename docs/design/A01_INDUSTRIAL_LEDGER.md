# A01 — Industrial ledger (baseline HEAD alpha.25, pre-rebalance)

> Ledger energético/industrial medido no código da HEAD `f6b23cd` (+ TA-01/PE-01).
> Nenhum valor abaixo foi alterado por este documento. Mudanças de valores do TA-03
> exigem aprovação prévia do responsável (auditoria TA-03, item 2).

## Geração

| Fonte | Potência | Custo | Buffer | Observação |
|---|---|---|---|---|
| Gerador a carvão | 80 FE/t (config `generatorFePerTick`) | 1 carvão = 1.600 ticks → 128.000 FE/carvão | 40.000 FE | 3 geradores = 240 FE/t brutos (custo contínuo de carvão) |
| Receptor orbital padrão | 64 FE/t (`DysonArray.STANDARD_CAPACITY`) | — (orbital) | 8.000 FE | Entrega limitada pela capacidade do receptor |
| Receptor Dyson avançado | 256 FE/t (`ADVANCED_CAPACITY`) | — | 8.000 FE | Requer esfera completa |
| Bônus Dyson | +8 FE/t por coletor, +8 FE/t por setor, +48 FE/t ao completar | 12 coletores máx. | — | Esfera completa: 96 + 48 + 48 = 192 FE/t sobre o legado |

## Armazenamento

| Item | Capacidade |
|---|---|
| Bateria MK I | 1.000.000 FE |
| Bateria de energia escura | 8.000.000 FE |
| Gerador (buffer) | 40.000 FE |
| Prensa / Fundidor de liga | 20.000 FE cada |
| Oxigenador / Controlador de pressão | 24.000 FE cada |
| Refinaria orbital | 2.000 FE (recebimento limitado a 1 FE/t) |
| Bomba de petróleo | 12.000 FE |
| Refinaria de petróleo | 16.000 FE |
| Sintetizador de antimatéria | 32.768 FE |
| Receptor orbital | 8.000 FE |
| Receptor de energia escura | 65.536 FE |
| Drone de mineração local (buffer) | 48.000 FE |

## Consumo (FE/operação = FE/t × ticks)

| Processo | FE/t | Ticks | FE/operação |
|---|---|---|---|
| Prensa industrial | 40 (config `pressFePerTick`) | 100 | 4.000 |
| Fundidor de liga | 40 | 160 | 6.400 |
| Oxigenador | 40 | 300 | 12.000 |
| Refinaria orbital | 1 | 200 | 200 |
| Bomba de petróleo | 6 | 80 | 480 / balde de petróleo bruto |
| Refinaria de petróleo | 8 | 100 | 800 |
| Síntese de antimatéria | 128 | 600 | 76.800 |
| Receptor de energia escura | 1 por unidade de trabalho | 60.000/célula | 60.000/célula (limitado pelo cap compartilhado do anel, 1–50 FE/t) |
| Drone de mineração local | 20 | 100 | 2.000 / bloco |
| Controlador de pressão (habitat ativo) | 1 | contínuo | 1 FE/t |

## Transferência e rede (TA-02)

- Teto por emissor: `transferFePerTick` = 1.000 FE/t (config, faixa 1–1000); handlers de gerador/bateria extraem no máximo 1.000 FE/t.
- Busca de rota: BFS limitada por `cableSearchLimit` = 128 cabos (config, faixa 16–2048; antes constante fixa 128).
- Antes do A01 inc. 1: o primeiro destino da ordem BFS recebia todo o orçamento do tick (ganancioso, sem rodízio).
- A01 inc. 1 (valores inalterados): cotas iguais por destino com cursor round-robin persistente (`transfer_cursor` no BE), segunda passagem redistribui sobras; contadores de busca em `EnergyRoutes` (buscas, cabos visitados, destinos, máximo) para medição antes de qualquer cache de topologia.
- Conservação: transferência transacional existente preservada (debita exatamente o aceito; battery↔battery continua bloqueado).

## Leituras de ROI (sanidade, sem alteração)

- 1 carvão (128.000 FE) ≈ 32 operações de prensa, 20 de fundidor ou 1,67 de síntese de antimatéria.
- Bateria MK I (1M FE) ≈ 7,8 carvões de energia armazenada; bateria escura (8M) ≈ 62,5 carvões.
- Síntese de antimatéria: 76.800 FE/operação ≈ 0,6 carvão — auditar ciclo síntese/aniquilação no TA-03 antes de qualquer buff.
- Receptor avançado (256 FE/t) equivale à potência bruta de 3,2 geradores contínuos, sem custo de carvão, mas exige a esfera completa.

## A01 inc. 2 — configs TA-04 (defaults inalterados) e medição TA-02

- Novas chaves server-side com defaults iguais aos valores praticados: `generatorFuelTicks=1600`, `miningDroneFePerTick=20`, `miningDroneCapacity=48000`, `miningDroneWorkTicks=100` (além de `cableSearchLimit=128` do inc. 1). Verificado no arquivo gerado `astral_industries-server.toml` em cliente dev.
- Medição de escala em GameTest (`energy_scale`): 90 blocos (30 geradores + 30 cabos + 30 baterias) por 120 ticks → ~4.700 buscas, ~38 mil visitas a cabos, máximo de 10 cabos por busca (teto 128); MSPT medido entre ~11 e ~21 ms conforme concorrência dos lotes no servidor de teste.
- Perfil isolado com 1.020 máquinas (340 geradores + 340 cabos + 340 baterias) em mundo dedicado via datapack + `/debug`: 461 ticks em 23,02 s = **20,03 TPS sustentados** (sem queda). O `/debug` do 26.1 não expõe MSPT fino e o `perf` exige nível owners; benchmark MSPT isolado em servidor dedicado continua pendente. O cenário de 1.020 no GameTest foi removido por colidir com estruturas de outros testes na grade compartilhada.

## Decisões do proprietário (TA-03/TA-04) — aprovadas

- **D1 — Escala-alvo oficial aprovada** (carvão 80; líquido 320; nuclear 2.000; orbital 8.000; fusão 32.000; Dyson 128.000; escura 1M FE/t) como **direção**, não como retcon imediato: aplica-se agora apenas o que já existe sem criar reator novo (carvão 80 já vigente). Líquido/nuclear/fusão/orbital-8k/Dyson-128k/geração-escura entram somente quando os respectivos sistemas forem construídos (A06), respeitando a regra do documento industrial de não converter síntese de energia escura em geração de FE sem design próprio.
- **D2 — Prensa (proposta da auditoria aplicada)**: receita manual `aerospace_plate.json` passou de 2 aço → **2 placas** para 2 aço → **1 placa**; prensa segue 1 → 1 (4.000 FE/operação); prensa avançada não existe e ficou fora. Impacto: manual vira caminho de emergência; a prensa passa a render o dobro de placas por aço.
- **D3 — Dyson mantido**: esfera/receptor seguem nos valores atuais (bônus 192 FE/t; receptor avançado 256 FE/t) até o rework do A06.
- **D4 — Antimatéria sem ciclo gratuito (invariante aprovada)**: auditoria do ciclo concluiu que hoje **não existe** caminho de conversão de cápsula em FE/combustível — a cápsula só é consumida como material no núcleo de propulsão avançado. Síntese: cristal de Tritão + cápsula de contenção → cápsula de antimatéria a 76.800 FE/operação. Qualquer uso futuro por aniquilação deve custar mais que a síntese (sem ganho líquido).
- **D5 — Expansão de configs aprovada (defaults atuais)**: inc. 4 adiciona `generatorCapacity=40000`, `batteryCapacity=1000000`, `darkEnergyBatteryCapacity=8000000`, `satelliteFuel=8`, `roverFuel=12`, `droneFuel=16`, `satelliteDuration=200`, `roverDuration=400`, `droneDuration=600`.

## Pendências restantes do A01

1. ~~Externalizar durações de trabalho (ticks por receita) — taxas FE/t já configuráveis no inc. 5~~ concluído no inc. 6 (8 chaves de duração); tags comuns além de `c:ores/iron` somente com equivalência verificada.
2. MSPT fino em servidor dedicado via comando `perf` (exige nível owners) para o perfil de 1.020 máquinas.
3. Aplicar os tiers da escala-alvo (D1) quando líquido/nuclear/fusão/orbital/Dyson forem construídos (A06), sem reatores criados só para preencher a tabela.

## A01 inc. 5 — taxas FE/t configuráveis + tag comum verificada

- Novas chaves server-side (defaults = valores atuais): `alloySmelterFePerTick=40`, `oxygenatorFePerTick=40`, `orbitalRefinerFePerTick=1` (custo e limite de recebimento), `oilRefineryFePerTick=8`, `oilPumpFePerTick=6`, `antimatterSynthesisFePerTick=128`, `darkEnergyFePerWorkUnit=1`, `habitatPressureFePerTick=1`. As constantes das classes de receita permanecem como defaults documentados; os pontos de consumo leem a config.
- Tag comum verificada contra o NeoForge 26.1.2: apenas `astral_industries:lunar_iron_ore` entrou em `c:ores/iron` (dropa ferro bruto vanilla — equivalência exata). Hematita (item próprio), aço aeroespacial e ligas próprias **não** foram declarados equivalentes a materiais comuns.
- MSPT no GameTest de escala passou a usar o profiler do servidor (`startTimeProfiler/stopTimeProfiler`); as seções por path não são populadas pelo runner de GameTest (`top=n/a`), então o valor registrado segue o relógio de parede da janela (observado ~11–49 ms conforme concorrência de lotes/cliente aberto).

## A01 inc. 6 — durações configuráveis (TA-04 restante → concluído)

- Novas chaves server-side (defaults = valores atuais): `pressWorkTicks=100`, `alloySmelterWorkTicks=160`, `oxygenatorWorkTicks=300`, `orbitalRefinerWorkTicks=200`, `oilPumpWorkTicks=80`, `oilRefineryWorkTicks=100`, `antimatterSynthesisWorkTicks=600`, `darkEnergyWorkPerCell=60000`. `Kind.workTicks()` lê a config; o construtor mantém os defaults para dimensionar slots; progresso em voo é clampado ao novo total no reload (sem crash, pode encurtar/alongar a operação corrente).
