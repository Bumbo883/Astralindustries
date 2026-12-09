# VO-00 — Inventário visual/sonoro inicial (baseline alpha.25)

> Início do VO-00 (auditoria) + fundação do índice de aprovação do VO §3.7.
> Este inventário **não aprova** nenhum asset: só cataloga o existente.
> Aprovação continua por lote, com evidência em jogo, conforme o gate da §3.

## Contagem por família (medido em `assets/astral_industries/`)

| Família | Arquivos | Notas |
|---|---|---|
| Texturas de bloco | 167 PNG | Máquins, minérios, cabos, terreno modular |
| Texturas de item | 127 PNG | Itens, ferramentas, materiais, módulos |
| Texturas de entidade | 12 PNG | 5 espécies (ver abaixo) + traje de pressão (2 caminhos) |
| Texturas de GUI | 24 PNG | 9 painéis de máquina, 8 destinos planetários/órbita, cargo, lançamento, interferômetro, montagem de foguete, reabastecedor |
| Modelos de bloco | 55 JSON | Inclui máquinas com camadas/estados |
| Modelos de item | 98 JSON | Itens simples; block items reutilizam modelo do bloco |
| Blockstates | 40 JSON | Um por bloco registrado com variante |
| Áudio | 0 OGG | **Gap**: nenhum som próprio (sem pasta `sounds`) |
| Partículas | 0 texturas próprias | Usa apenas recursos vanilla |
| Total de PNG | 328 | Confere com a auditoria da alpha.25 |

## Entidades e renderização atuais

- Espécies com textura própria: `basalt_grazer` (Marte), `icebreaker` (Europa), `amber_floater` (Titã), `ice_warden` (Tritão) — cada uma com variante `*_lights`; `lunar_alien` com variante `*_eyes`.
- Traje de pressão: `pressure_suit.png` presente em dois caminhos — verificar duplicidade/hash no lote de entidades.
- Renderizadores dedicados: fauna (`PlanetFaunaRenderer`, `LunarAlienRenderer`), foguete embarcável + overlay de voo, modelo de fluido de petróleo.
- Céus: ainda vanilla por dimensão (Astral Sky/AS entra no A04); nenhum renderer de céu próprio hoje.

## Telas (interfaces) atuais — 9

`MachineScreen`, `CargoLaunchScreen`, `FlightMapScreen`, `PlanetaryControllerScreen`, `RocketAssemblyScreen`, `LaunchFuelScreen`, `LaunchConsoleScreen`, `StationRefuelerScreen`, `InterferometerScreen` (+ `ConsoleButton` compartilhado).

## Gaps e verificações para os lotes VO-02–VO-11

1. **Áudio inexistente** — nenhum `.ogg`/pasta `sounds`; inventário sonoro nasce do zero (VO-11).
2. **Partículas sem textura própria** — confirmar dependência total de partículas vanilla.
3. **Duplicidade** de `pressure_suit.png` em dois caminhos — comparar hash; consolidar se idênticos.
4. **Cobertura de modelos**: cruzar registros (blocos/itens) × arquivos para achar textura/modelo faltante ou órfão (mesma rotina do inventário PE-00).
5. **Camadas emissivas** (`*_lights`, `*_eyes`): confirmar registro no renderer de cada espécie no lote VO-06.
6. Nenhum asset novo será criado sem passar pelo gate da §3 (lote pequeno, evidência em jogo, aprovação explícita registrada abaixo).

## Índice de aprovação (VO §3.7) — estado inicial

| ID | Família | Caminho-base | Revisão/hash | Evidência | Estado | Decisão do proprietário | Teste real |
|---|---|---|---|---|---|---|---|
| VO-INV-01 | Texturas de bloco | `textures/block/` (167) | baseline `8bb747f` | contagem | inventário inicial | — | contagem por família |
| VO-INV-02 | Texturas de item | `textures/item/` (127) | baseline `8bb747f` | contagem | inventário inicial | — | contagem por família |
| VO-INV-03 | Texturas de entidade | `textures/entity/` (12) | baseline `8bb747f` | contagem + lista de espécies | inventário inicial | — | contagem por família |
| VO-INV-04 | Texturas de GUI + telas | `textures/gui/` (24) + 9 telas | baseline `8bb747f` | contagem + lista de telas | inventário inicial | — | inspeção manual anterior (mapa de voo) |
| VO-INV-05 | Modelos/blockstates | `models/` (153) + `blockstates/` (40) | baseline `8bb747f` | contagem | inventário inicial | — | contagem por família |
| VO-INV-06 | Áudio | — (0 arquivos) | — | ausência confirmada | gap registrado | — | busca `*.ogg` = 0 |

## Próximo passo sugerido

Revisão visual por lote começando por VO-02 (blocos/minérios/itens): apresentar amostras em inventário e no mundo, classificar manter/ajustar/refazer e registrar a decisão de cada item identificado. Nenhuma arte nova entra neste inventário antes da aprovação do lote.
