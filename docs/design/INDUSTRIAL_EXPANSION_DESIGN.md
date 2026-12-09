# Astral Industries — Industrial & Interplanetary Expansion

> Design specification | Rev. 1.0 | 2026-12-06 | Planejamento da Alpha, antes da Beta.
> Referência de execução: `ALPHA_MASTER_ROADMAP.md`. Não é autorização de implementação.

## 0. Regras e leitura econômica

**Modo econômico (padrão):** aplicar `CODEX_TOKEN_ECONOMY.md`; ler esta seção, o marco solicitado e seus critérios de aceite, além das dependências diretas. Não carregar todo o pacote em cada sessão. Expandir contexto quando necessário para segurança, regressão ou migração. Modo completo sob demanda ou diante de alterações transversais.

Concluir revisões em andamento e aguardar autorização por marco. Preservar IDs, saves, progressão publicada, independência do mod e integrações opcionais. Os sistemas abaixo são propostas aprovadas como direção de expansão; parâmetros numéricos e soluções técnicas permanecem experimentais. O código da HEAD não foi auditado. Reutilizar o que já existir. Aplicar regras de qualidade e gates do roadmap mestre. EN-US/PT-BR e changelog em inglês.

## 1. Objetivo e princípios

Transformar o jogador de explorador em administrador de uma civilização industrial interplanetária. Profundidade antes de quantidade: cada destino fornece recursos com demanda recorrente; a automação reduz repetição, sem remover custos, infraestrutura e escolhas. Nenhuma das funções básicas de transporte, energia e pesquisa exige A.R.I.S.; o robô otimiza redes existentes após sua obtenção em Eventide. Não antecipar sua fabricação nem dividir o robô em gerações. Não acrescentar planetas, tiers de foguetes, minérios, armas ou manutenção manual sem finalidade demonstrável.

## 2. A01 — Rebalanceamento industrial e energético

### 2.1 Auditoria e orçamento energético

- Inventariar geradores, receptores, baterias, cabos, máquinas, receitas e capacidades efetivas na branch. Registrar FE/t, FE por operação, ticks por operação, insumos, custo de fabricação, transferência por conexão/rede e custo de oportunidade.
- Comparar fontes pelo custo inicial, operação, combustível, área, automação, disponibilidade e tecnologias desbloqueadas. Considerar energia útil entregue, não apenas capacidade nominal.
- Valores históricos: carvão 80 FE/t (Alpha 2), Dyson completo 192 FE/t (Alpha 11). Não tratá-los como valores atuais. Investigar se a recompensa do Dyson justifica suas cadeias de fabricação e despachos; a ausência de combustível contínuo também conta.
- Escala discutida, **somente para simulação**: carvão 80; combustível líquido 320; nuclear 2.000; rede solar orbital 8.000; fusão 32.000; Dyson 128.000; geração avançada associada à energia escura 1.000.000 FE/t. Não implementar estes números automaticamente nem assumir que os reatores propostos já existem. Novas fontes intermediárias só após análise de lacunas, demanda e aprovação. Se o modelo atual de energia escura é produção de células, preservar sua distinção de geração elétrica: não converter sua taxa de síntese em geração de FE sem design aprovado.
- Revisar conjuntamente consumo, transferência, buffers e receitas; dimensionar máquinas úteis para cada salto energético. Evitar tornar geradores antigos inúteis na fase em que são adquiridos e evitar uma máquina que resolva toda a economia de energia.
- Verificar limites numéricos, saturação, overflow, precisão, taxas por lado/rede e conversão com APIs NeoForge/FE atuais. Usar aritmética segura e unidades explícitas. Não prometer capacidade além da interface suportada; adaptar sem perda ou truncamento silencioso.
- Antimatéria: armazenamento/propulsão de alta densidade, com custo total de síntese e recuperação coerentes; não permitir ciclos fechados com ganho líquido de energia. Energia escura: fonte/material fictício de endgame com regras explícitas de custo, produção e uso.

### 2.2 Combustíveis e receitas

Manter a cadeia de petróleo, refino, combustível convencional/criogênico, tubulação, tanques e abastecimento descrita na Alpha 18. Auditar unidades de fluido versus unidades de combustível e cápsulas, perdas, conversões e reservas de ida/volta. Calcular custos totais de cada rota e megaprojeto, incluindo combustível para retorno quando aplicável. Evitar receitas redundantes e materiais exclusivos de um único crafting; preferir tags compatíveis quando não rompem progressão. Preservar minérios e progressão originais, oferecer configurações validadas no servidor para modpacks e registrar migrações de valores.

### 2.3 Aceitação A01

Planilha/tabela compacta do baseline e da proposta com tempos e custos de produção; comparação de pelo menos três cadeias reais; conclusão em sobrevivência sem insumos administrativos; regressão de FE, fluidos, receitas, voo e saves. Demonstrar que não há criação de FE/combustível por loops, limites não transbordam e receitas não tornam a progressão circular. Não efetivar rebalanceamento em massa sem aprovação.

## 3. A02 — Interplanetary Industrial Network

### 3.1 Rotas permanentes e estações de carga

Ampliar Cargo Rocket, controle de carga, módulos de abastecimento e motor de missões atuais, sem registries duplicados. Uma rota liga origem/destino e docas autorizadas; tem manifesto de itens/fluidos suportados, capacidade, combustível, política de retorno, frequência, prioridade, estoques mínimos/máximos e condições de despacho. Suportar viagem avulsa, agendada, por estoque e fila de entregas. Exemplo: solicitar cristais marcianos quando estoque terrestre <128 e houver combustível e espaço no destino. Quantidade é configurável, não regra fixa.

- Interface: nome, destinos, nave vinculada, manifesto, capacidade, reserva, ETA, estado, motivo de pausa, histórico limitado; pausa/retomada/cancelamento autorizado. Exibir custos antes do envio.
- Estados de referência: `QUEUED`, `RESERVED`, `IN_TRANSIT`, `ARRIVED`, `DELIVERED`, `RETURNING`, `COMPLETE`, `PAUSED`, `RECOVERY`. Adaptar aos estados existentes, sem duplicar motor.
- Transação: validar proprietário/permissões, nave e doca, reservar carga, combustível e destino; debitar uma vez; entregar uma vez usando ID de missão; preservar carga se destino cheio, removido ou descarregado. Definir cancelamento e reembolso por fase; nunca restituir combustível já gasto indevidamente.
- Frotas limitadas por naves, docas, capacidade, energia, insumos e concorrência. Evitar reenvio a cada tick, deadlocks e loops de entrega. Backoff em falhas. Rotas não devem depender de IA ou de o jogador permanecer online se o motor de missão suportar execução persistente.
- Abastecimento/transferência local usa inventários, fluidos e energia reais de chunks carregados. Missões abstratas persistem sem carregar dimensões remotas; entrega física aguarda disponibilidade ou usa escrow limitado explicitamente registrado. Não criar recursos de inventários descarregados por suposição.

### 3.2 Mineração automatizada

Drones, sondas e cargueiros são extensões do sistema de missão, não exércitos de entidades. Exigir descoberta/visita ou pesquisa legítima por destino, equipamento, energia/combustível, tempo, capacidade de carga e regras de acesso. Definir rendimento por recurso/tier/destino, limite de operações concorrentes, custos e estoque de saída. Não inventar minério de outro planeta nem ignorar restrições de geração/depósito existentes. Instalação física opcional para processamento/bonus, sem chunk loading implícito. Eventide tem desbloqueio próprio conforme `EVENT_HORIZON_EXPANSION_DESIGN.md` §§6/10/17.

### 3.3 Aceitação A02

Duas rotas simultâneas, gatilho por estoque, fila em lote, falta de combustível, inventário cheio, remoção de doca, cancelamento e reinício em cada estado. Concorrência entre donos/equipes, entrega e débito únicos, nenhum acesso indevido. Mineração válida e bloqueada, custo/rendimento rastreável; nenhum carregamento remoto permanente. Testar sobrevivência, cliente e servidor dedicado.

## 4. A03 — Estações espaciais e colonização

### 4.1 Estações personalizáveis

Aprimorar estações e docas atuais, preservando estações e posições que sistemas publicados exigem. Estações devem ser instalações expansíveis pelo jogador, não apenas corredores de passagem. Preferir construção livre com controladores funcionais e validação de espaço/estrutura; multiblocos rígidos apenas quando justificados. Projetar integração com plataforma de lançamento, pouso, vínculo de doca, energia, itens e fluidos.

| Módulo candidato | Função |
|---|---|
| Docking | Receber, lançar, vincular e abastecer naves |
| Industrial / Propulsion | Processamento e componentes avançados |
| Energy / Storage | Distribuição de FE e estoques |
| Research / Communication | Ciência, sinais e operação remota |
| Habitat / Agricultural | Sobrevivência e cultivo |
| AI Control | Vincular terminal A.R.I.S. após missão |

Módulos têm energia, permissões, limites, estado e diagnóstico; nenhuma doca inválida autoriza pouso. Respeitar dimensões e coordenadas de receptores existentes; migrar por versão se necessário, não mover blocos de jogadores arbitrariamente.

### 4.2 Zonas habitáveis artificiais

Expandir oxigenador e controlador de pressão existentes para habitats e cúpulas. Requisitos locais: delimitação/vedação, oxigênio, pressão, temperatura e proteção radiológica onde aplicável, água e energia. Definir volumes máximos, orçamento de validação e atualização incremental; não flood-fill de dimensão inteira por tick. Em ambiente protegido, remover traje e cultivar alimentos conforme regras. Perda de energia/vedação dá aviso e reserva/grace period experimental; não matar instantaneamente ou destruir bases. Sem terraformação global nesta etapa. A agricultura funciona manualmente antes do A.R.I.S.; módulo do robô gerencia cultivos em área autorizada e carregada.

### 4.3 Aceitação A03

Construção/expansão real, dock compatível, estação antiga migrada, perda e restauração de energia/pressão, vedações válidas/inválidas, cultivo e retirada segura do traje. Limites de volume, chunks descarregados, proteção de terreno e multiplayer. Não permitir proteção fictícia contra ondas de Eventide fora das regras de abrigo daquela dimensão.

## 5. A05 — Pesquisa científica e descoberta

Unificar pesquisa já existente (ex.: dados lunares da Alpha 24) com catálogo astronômico de `ASTRAL_SKY_DESIGN.md`. Obter amostras, sinais, dados ou descobertas durante viagens, analisá-los em equipamentos adequados e desbloquear tecnologias com requisitos compreensíveis. Evitar árvore gigantesca, espera passiva longa e RNG obrigatório. Manter alternativa já publicada de pesquisa lunar em mundos sem estruturas.

| Linha | Aplicação proposta |
|---|---|
| Geologia | Prospecção e mineração remota |
| Atmosfera | Trajes, habitats e sobrevivência |
| Criogenia | Combustível e refrigeração |
| Estelar | Dyson e observação |
| Partículas | Antimatéria e propulsão |
| Gravitacional | Detecção de Eventide |
| Neural | Módulos e tiers A.R.I.S. pós-missão |

Reutilizar cartas, dados e Interferômetro de Horizonte onde adequado. Telescópios/observatórios são detalhados no Astral Sky; não criar segundo catálogo. Descoberta registrada por jogador/equipe conforme sistema existente; interface mostra pré-requisitos e método alternativo se estruturas desativadas. Não bloquear viagens por evento raro obrigatório. A.R.I.S. pode informar descobertas depois de montado, nunca ser pré-requisito de Eventide.

**Aceitação A05:** caminhos de pesquisa claros em sobrevivência, informações corretas, persistência, permissões, dados duplicados não contornam pré-requisitos, integração de cartas existentes e rota de Eventide sem circularidade.

## 6. A06 — Megastructure Engineering

### 6.1 Dyson e Anel de Acreção

Auditar estado real, receitas, setores/órbitas, entregas, receptores e requisitos de antimatéria. Preservar escala e progresso publicados salvo migração aprovada. Na Alpha 25, anel de 1–50 duplas, cada coletor custa 24 e estabilizador 32 unidades criogênicas; uma célula usa 60.000 FE, produção compartilhada de 1–50 FE/t entre receptores. No teto: 100 despachos individuais, 2.800 unidades base de combustível, 1.200 ticks/célula a 20 TPS. São referências de release, não fatos sobre HEAD. Auditar a distinção entre capacidade do anel, consumo FE de rede e produção de células.

- Adicionar fila/lote com reserva explícita, requisitos de ordem, prioridade e capacidade de nave/doca. Não lançar sem insumos. Exibir entregas pendentes, em trânsito e instaladas, custo acumulado, gargalo e estimativa de progresso. Automação sem A.R.I.S.; robô pode priorizar, otimizar e alertar depois.
- Limites compartilhados autoritativos; múltiplos receptores não multiplicam produção. Definir política de divisão/justiça e preservação de progresso por receptor. Não consumir insumo/energia indevidamente se saída cheia; retomar quando possível.
- Visual: renderer e catálogo únicos de Astral Sky; enviar snapshots compactos de progresso real (instalado/ativo, não apenas despachado). Mapa estelar, céu orbital e locais coerentes. Sem milhares de entidades/blocos físicos.
- Migração: conservar instalações, coletores legados, setores, cargas pendentes, comissionamento e frações de ciclo; testar versões suportadas. Não reiniciar megaprojetos para mudar UI.

**Aceitação A06:** lote com custos equivalentes às missões avulsas (salvo desconto explícito); ordem respeitada, repetição/restart sem duplicação; múltiplos receptores dividem capacidade; visual reflete progresso real, inclusive após relog. Regressão da síntese de antimatéria e rota T6.

## 7. A09 — Eventos astronômicos

Integrar scheduler persistente e catálogo de Astral Sky. Eventos oferecem decisões, não destruição aleatória de infraestrutura ou espera obrigatória.

| Evento | Efeito de gameplay candidato |
|---|---|
| Tempestade solar | Radiação configurável e eficiência temporária; proteção e aviso |
| Cometa | Missão de coleta temporária, não essencial à campanha |
| Sinal desconhecido | Destroços, dados científicos, coordenadas |
| Anomalia gravitacional | Oportunidade de pesquisa ou recursos exóticos |
| Eclipse | Redução de geração solar local quando aplicável |
| Chuva de meteoros | Coleta opcional sem griefing |
| Alinhamento | Bônus opcional de custo de rota, limitado |
| Atividade do buraco negro | Observação/pesquisa especial |

Servidor decide início, duração, escopo, elegibilidade e recompensa; cliente apresenta efeito e avisos. Definir frequência, cooldown, chance, limite de eventos, acessibilidade e configurações server-side. Avisos pelo painel e A.R.I.S. sem spam. Não criar punição para jogadores offline, não alterar tick rate, não interferir no ciclo obrigatório de ondas de Eventide. Evitar empilhar bônus de rota até custo zero. Nenhum evento pode impedir retorno seguro.

**Aceitação A09:** início/fim/restart sincronizados, recompensas únicas, efeito visual desativável sem mudar regra de jogo, ausência de destruição, proteção funcional e campanha possível sem eventos raros.

## 8. Relevância planetária e caminhos de progressão

| Destino | Especialização sugerida, não substitui recursos atuais |
|---|---|
| Terra | Indústria convencional, petróleo e montagem A.R.I.S. |
| Lua | Estruturas e dados aeroespaciais |
| Marte | Componentes eletrônicos e materiais industriais |
| Europa | Criogenia e refrigeração |
| Titã | Química e propelentes |
| Tritão | Antimatéria |
| Próxima b | Estabilização e energia escura |
| Eventide | Recursos gravitacionais e IA |

Mapear demanda recorrente por recurso nas receitas posteriores. A mineração remota evita viagens manuais repetidas após exploração legítima. Preservar eixo de progressão existente Terra → Lua → Marte → Europa → Titã → Tritão → Próxima b e incluir Eventide após requisitos aprovados. Permitir especialização industrial/logística, energética/estelar ou científica/exploração em paralelo, sem três campanhas redundantes. Não criar ciclos de desbloqueio. A.R.I.S. MK I–V e missão integral são definidos no documento de Eventide; slots, descontos e tarefas experimentais devem passar pelo rebalanceamento global. Um robô por jogador; não substitui fábricas, docas, energia ou permissões.

## 9. Qualidade transversal e referências

Seguir gates A00–A10 do roadmap; testes de regressão, sobrevivência, cliente e servidor, concorrência, saves antigos, crash/restart, permissões, orçamento de tick, limites de fila e telemetria. Benchmark com baseline comparável, sem promessa universal de 20 TPS. Integrações JEI, FE, itens/fluidos e futuras APIs externas opcionais, documentadas e testadas; sem dependências obrigatórias novas. Changelog EN e guias PT/EN. Assets originais.

Fontes de baseline: releases [18](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.18), [24](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.24), [25](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.25); decisões de design de 06/12/2026. Nenhum código ou teste foi executado para este documento. Auditoria e aprovação por marco são obrigatórias.
