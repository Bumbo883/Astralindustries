# Astral Industries 0.9.0-alpha.27 — Céus astrais e exploração planetária

O voo entre planetas ganhou uma vista externa do foguete durante o trânsito. A Alpha também amplia a prospecção na Lua, em Marte, em Europa e em Titã, introduz a pesquisa estelar e dá a cada piloto mais controle sobre suas estações orbitais.

![O módulo de pouso se separa do T4 perto de Titã, com Saturno ao fundo](images/01-separacao-tita.png)

## Viagens tripuladas e mapa de voo

- A cutscene mostra o planeta de partida ficando para trás e o destino se aproximando. Na rota para Titã, Saturno entra no quadro antes da descida.
- Quando a aproximação confirma o uso do módulo de pouso, a câmera mostra a separação e volta à cabine durante a descida.
- **K** pula a câmera cinematográfica e mantém a contagem de trânsito. A tecla pode ser remapeada. A duração, o combustível e a lógica de pouso continuam os mesmos.
- O mapa estelar ganhou linhas separadas para trânsito, Dyson, anel de acreção e requisitos de equipamento e mineração. O botão de embarque tem espaço próprio, inclusive com o JEI aberto.

![Mapa de voo de Titã com combustível, trânsito e requisitos em linhas separadas e JEI aberto](images/03-mapa-jei.png)

## Exploração planetária

As novas regiões aparecem em chunks recém-gerados. Terrenos já explorados continuam gravados no mundo.

| Destino | Nova região | Recurso favorecido |
| --- | --- | --- |
| Lua | Campos de gelo lunar | Gelo lunar |
| Marte | Campos de hematita | Hematita marciana |
| Europa | Campos de sal | Sal de Europa |
| Titã | Campos de composto | Composto de Titã |

A prospecção orbital agora usa **12 setores por destino**. Cada satélite mapeia três setores, enquanto rovers avançam conforme o tier. O controlador mostra quanto falta para liberar missões de rover e drone, além do avanço até a próxima descoberta. A cobertura salva no formato anterior é convertida ao abrir o mundo.

![Transição de terreno na fronteira dos campos de sal em Europa, em uma cópia de mundo](images/04-campos-europa.png)

## Céus astrais e pesquisa

- O céu muda conforme o mundo e a posição do observador. As dimensões espaciais ganharam fases, planetas texturizados e referências como os anéis de Saturno e a Terra vista da estação orbital. No Overworld, o céu astral pode ser ativado nas configurações do cliente.
- O **Telescópio Óptico** registra descobertas por jogador. O **Observatório de Rádio** e o **Observatório Orbital** usam energia para registrar observações e alimentar a pesquisa estelar.
- A pesquisa oferece melhorias como **Radio Array**, que reduz o custo energético do escaneamento, e **Deep Field**, que amplia a faixa de observação do telescópio. O telescópio e os observatórios receberam modelos próprios.

![Painel de observações aberto na estação orbital](images/06-observatorio-orbital.png)

## Indústria, estações e megaestruturas

- A **Forja Aeroespacial** produz aço aeroespacial a partir de ferro e carvão. A **Prensa Industrial** transforma o aço em placas. A receita inicial da prensa foi revisada para poder obtê-la antes das placas que ela própria fabrica.
- A **ilmenita lunar** passa a ser gerada no lugar do ferro lunar em terreno novo. Depósitos antigos de ferro continuam registrados. A ilmenita é fundida e prensada para fabricar placas de liga usadas na progressão dos foguetes tripulados.
- As **estações orbitais** passam a ter espaços por piloto e controle de instalação de módulos por proprietário. Em uma estação sua, kits também podem ser instalados sobre blocos de ferro, na direção em que você estiver olhando.
- **Drones de mineração locais** passaram a proteger o acesso do proprietário e dividir a área de busca com drones vizinhos. A busca só começa com energia, módulo e espaço para os recursos.
- A **esfera de Dyson** agora distribui a geração entre todos os receptores por meio de um orçamento compartilhado. Dyson e **anel de acreção** mostram peças e combustível restantes, e o mapa de voo exibe o progresso instalado. O console de carga também recebeu correções de leitura para rotas automáticas e lotes.

O novo exterior da Forja tem acabamento em grafite e cerâmica, duas entradas frontais e uma câmara gradeada que acende durante a produção.

| Forja ociosa | Forja em operação |
| --- | --- |
| ![Forja ociosa no jogo](images/09-forja-ociosa.png) | ![Forja em operação no jogo](images/10-forja-ativa.png) |

## Compatibilidade e testes

**Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25.** A integração com JEI foi conferida no perfil de teste do CurseForge.

O build final passou **59/59 GameTests**. A Forja foi capturada em repouso e durante uma receita de aço, e voltou ao repouso após produzir o lingote. O percurso **Terra → Titã → Terra** foi concluído no CurseForge com um T4 e repetido com o JAR final em um cliente isolado com JEI e som mudo. A separação do módulo e o atalho **K** funcionaram, e o foguete voltou à doca 5×5 original, com combustível criogênico de **40 → 20 → 0**.

Em mundos existentes, faça uma cópia do save antes da atualização. A geração regional foi verificada em cópias de mundos. A expansão regional desta Alpha chega até Titã.

<details>
<summary>Mais capturas do voo</summary>

![A Terra ficando para trás na cutscene de ida a Titã](images/02-saida-terra.png)

![Cutscene de retorno com o atalho K disponível](images/07-antes-de-k.png)

![Indicador de trânsito após pular a cutscene com K](images/08-depois-de-k.png)

</details>
