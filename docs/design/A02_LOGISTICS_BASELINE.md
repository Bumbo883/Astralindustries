# A02 — Logistics baseline (HEAD post-A01, pre-routes)

> Inventário do que existe antes de construir rotas permanentes, estoques mínimos e
> entrega em lote (TA-06). Nenhum valor abaixo foi alterado por este documento.

## Motores de missão (reaproveitamento único — sem classes duplicadas por destino)

| Motor | Estado persistente | Guarda anti-duplo | Recuperação de restart |
|---|---|---|---|
| `PlanetaryMissionData` (satélite/rover/drone por destino/jogador) | `missions` + `planets` por destino | `putIfAbsent`; `readiness` retorna `BUSY` | `roundTrip` em teste prova sobrevivência; missões legadas sem tier completam sem recursos |
| `OrbitalLogistics` (cargas orbitais) | `shipments` + `satellites` + `habitat` | 1 voo por remetente + `hasSlot` (cap por payload e `MAX_FLIGHTS`) | `computeIfAbsent` no overworld; `update(now)` entrega ao chegar |
| `DysonArray` (6 setores) | `collectors` + `segments` + 1 `pending` por setor | `pending` presente → `BUSY`; setor completo → `FULL`; segmento sem coletor → `NEEDS_COLLECTORS` | `deliver(now)` aplica chegadas; testado contra overbooking e duplicatas |
| `BlackHoleArray` (anéis/órbitas) | pares ativos + `claimedWork` | `claimWork` limitado por pares ativos menos já reivindicado no tick | cap agregado preservado (1–50 FE/t) |
| `BoardableRocketEntity` (carga) | `cargo_target/sector/orbit/payload/departure` | slot único (máx. 1 item); revalida `READY` na contagem e na subida | restart em contagem → `parkCargo` sem consumir payload/combustível |

## Custos e durações (todos em config server-side, defaults = valores atuais)

- Satélite: `satelliteFuel=8`, `satelliteDuration=200` (+ sobretaxa do destino).
- Rover: `roverFuel=12`, `roverDuration=400` (+ sobretaxa).
- Drone remoto: `droneFuel=16`, `droneDuration=600` (+ sobretaxa); gate de módulo por destino.
- Dyson: coletor 14 combustível/240 ticks; segmento 20/360 (constantes de `Part` — ainda não em config).
- Reserva de ida e volta é exibida no mapa de voo (`round_trip`/`departure_reserve`); o débito só ocorre no `dispatch` após `readiness == READY`, e é revalidado no lançamento.

## Regras de claim (sem perda silenciosa)

- `PlanetaryControllerMenu.claim`: inventário cheio → rejeita **antes** de completar (missão preservada); claim duplo/outro jogador não duplica (testado); drone abaixo do tier completa sem recursos.
- Recompensas por tier de payload + descoberta; mapeamento 25% por setor, teto de 4 ativos por categoria.

## O que falta (próximos incrementos do A02)

1. Rotas permanentes (etapa 1 pronta no inc. 4: auto-início ao carregar com rota persistida; etapa 2 pronta no inc. 5: estoque da rota com encadeamento pós-entrega, botões guardar/retirar, lista dos 3 próximos no console).
2. Estoques mínimos por destino — NÃO (decisão do proprietário: operador decide).
3. Entrega em lote para Dyson/anel (pronta no inc. 6: até 4 peças idênticas por voo, custo ×N, 1 pending por setor/órbita; excedente rejeitado sem perda).
4. ~~`DysonArray.Part` combustível/duração ainda em constantes (não em config) — externalizar como foi feito nas máquinas.~~ concluído no A02 inc. 3 (8 chaves, defaults atuais).
5. Proteção territorial/claims na mineração local (TA-06 restante, integra A02).
6. MSPT fino dedicado do perfil de 1.020 máquinas (comando `perf`, nível owners).

## Lançamento combinado (fim do Rebalance Industrial)

Novo `.jar` com todas as funções + itens vinculados ao JEI (categorias custom + receitas vanilla automáticas + creative tab) e release no GitHub com o changelog (padrão `v0.9.0-alpha.xx`). Sem push/tag/release até a entrega.
