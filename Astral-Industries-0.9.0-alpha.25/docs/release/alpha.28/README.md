A Alpha 28 transforma a Lua em um destino de expedições. As seis estruturas têm objetivos próprios e recompensas que crescem com a raridade. O **Research Bunker** é o ponto mais perigoso da progressão, com três instalações monumentais por mundo lunar.

![Fachada do Research Bunker gerado na Lua, com portal central e contrafortes](images/01-research-bunker.png)

## 🌑 Seis estruturas lunares

| Tier | Estrutura | Objetivo opcional |
| --- | --- | --- |
| T1 | Nave Acidentada | Inspecionar o baú do destroço. |
| T2 | Sítio de Prospecção | Usar o Prospector no abrigo para localizar o veio de asterita. |
| T3 | Posto Lunar | Usar o Prospector com papel para registrar os dados. |
| T4 | Cúpula Lunar | Energizar o painel com 1.000 FE e consultar o registro da estufa. |
| T5 | Complexo de Mineração | Energizar o painel com 2.500 FE e consultar o registro industrial. |
| T6 | Research Bunker | Restaurar o terminal com Dados de Prospecção Lunar e 5.000 FE para consultar o arquivo do cofre. |

O **Controlador Planetário** ganhou a aba **Expedições**, com progresso salvo por jogador. Painéis e terminais restaurados podem ser consultados por outros jogadores sem repetir o custo. Estruturas de tiers mais altos são mais raras e os baús acompanham a progressão. O T6 garante Dados de Prospecção Lunar e uma Placa de Liga de Ilmenita, inclui suprimentos e tem **50% de chance** de dar um Aço Aeroespacial.

![Átrio do bunker com galerias, escadas e colunas iluminadas](images/02-bunker-atrium.png)

<details>
<summary>Galeria das outras cinco estruturas lunares</summary>

| Nave Acidentada | Sítio de Prospecção |
| --- | --- |
| ![Casco da nave acidentada na Lua](images/07-crashed-vessel.png) | ![Abrigo fechado de prospecção com varanda lateral](images/05-survey-shelter.png) |

| Posto Lunar | Cúpula Lunar |
| --- | --- |
| ![Posto lunar com torre e passarela](images/03-lunar-outpost.png) | ![Cúpula lunar de vidro azul](images/04-lunar-dome.png) |

![Complexo de Mineração lunar com torre e salão industrial](images/06-mining-complex.png)

</details>

## 🛡️ Fauna lunar e defesa do bunker

- **Regolith Crawler.** Neutro até ser provocado. Se camufla no regolito e aparece em grupos de dois a três nos dois biomas lunares, com maior frequência perto de estruturas. O Alien Lunar também está presente na superfície.
- **Lunar Sentinel.** Guarda instalações lunares. Cada Research Bunker monumental tem **oito guardas residentes em quatro andares**, com **80 pontos de vida e 9 de dano base** cada. Sentinels derrotados no bunker não reaparecem.

| Crawler camuflado | Crawler em defesa |
| --- | --- |
| ![Regolith Crawler recolhido na superfície lunar](images/09-crawler-camouflaged.png) | ![Regolith Crawler com as quatro patas abertas em defesa](images/10-crawler-defensive.png) |

| Sentinel em repouso | Sentinel em alerta |
| --- | --- |
| ![Lunar Sentinel com os braços dobrados e visor ciano](images/11-sentinel-standby.png) | ![Lunar Sentinel ereto e com visor âmbar](images/12-sentinel-alert.png) |

## 🪐 Campos de cristal em Tritão e Próxima b

Os dois destinos ganharam regiões com maior concentração de seus cristais. As regiões aparecem em **chunks novos**. Os chunks existentes preservam o terreno já salvo.

![Campos de cristal em Tritão, com terraços de gelo azul vistos da superfície](images/08-triton-crystal-fields.png)

## 🔧 Compatibilidade e testes

**Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25.** A geração regional e os novos layouts lunares se aplicam a chunks novos. Os baús antigos mantêm suas tabelas de loot. Faça uma cópia do mundo antes de atualizar.

A versão passou pelo build offline, **70/70 GameTests** e o validador de geração **6/6**. Em cliente isolado e mudo, a seed 42 confirmou oito Sentinels em cada bunker e um ataque em sobrevivência. O primeiro bunker manteve os mesmos oito guardas após a reentrada e após reabrir o mundo. As viagens manuais de ida e volta para **Tritão (T5)** e **Próxima b (T6)**, com as cutscenes, foram validadas durante esta etapa. O percurso completo dos seis objetivos em uma Lua gerada naturalmente ainda está pendente. [Changelog completo](https://github.com/Bumbo883/Astralindustries/blob/v0.9.0-alpha.28/CHANGELOG.md)

<details>
<summary>English release summary</summary>

Alpha 28 introduces six tiered lunar structures, optional per-player expeditions, a rebalanced loot progression and two new lunar species. The three monumental Research Bunkers each house eight resident Sentinels across four floors. Triton and Proxima b gain crystal-rich regions in newly generated chunks. See the changelog for the complete change list.

</details>
