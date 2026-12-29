# Astral Industries — Road to Beta

> Master Roadmap | Revisão 1.1 | 2026-12-09 | Planejamento consolidado dos oito documentos oficiais
> Plataforma de referência: Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25. Confirmar branch e toolchain antes de trabalhar.
> Pacote oficial em `docs/design`: roadmap mestre, economia de tokens, auditoria técnica, expansão industrial, Astral Sky, exploração planetária, Event Horizon e identidade visual.

## 0. Instrução ao Codex

Este é o documento de coordenação do pacote de expansão da Alpha. Ler AGENTS.md e instruções do repositório antes de alterar qualquer arquivo. Concluir as revisões já em andamento; a presença destes documentos não autoriza iniciar todas as implementações. O responsável autoriza os marcos individualmente. Não criar versões públicas, tags ou alterar mundos de produção automaticamente.

A decisão de 06/12/2026 substitui o planejamento anterior exclusivamente Beta. **Eventide e A.R.I.S. completos serão implementados durante a Alpha, antes da Beta.** Manter a missão original: atravessar o buraco negro com T6, coletar cinco componentes em Eventide, retornar à Terra e montar um único robô por jogador. Não criar uma geração preliminar fabricável antes de Eventide, nem adiar MK IV–V para a Beta.

Remover da documentação ativa o antigo `BETA_EXPANSION_DESIGN.md` e substituí-lo por `EVENT_HORIZON_EXPANSION_DESIGN.md` (revisão 2.0); preservar histórico no Git. Atualizar referências antigas no roadmap/instruções locais quando autorizado. Em caso de contradição, esta decisão de fase é a mais recente. Os requisitos aprovados de cada especificação continuam valendo. Os demais números e detalhes são propostas, sujeitos a validação.

### Modo de economia de tokens

Modo econômico por padrão: seguir `CODEX_TOKEN_ECONOMY.md`, carregar apenas o marco autorizado, suas dependências e critérios de aceite; usar o registro compacto de continuidade. Modo completo sob solicitação ou quando necessário para segurança, integração e migração. Nunca reduzir testes, ignorar instruções locais ou omitir riscos para economizar contexto.

## 1. Documentos complementares

| Arquivo | Responsabilidade |
|---|---|
| `CODEX_TOKEN_ECONOMY.md` | Leitura progressiva, modos de contexto e registro de continuidade |
| `ALPHA_MASTER_ROADMAP.md` | Ordem, dependências, gates e transição para Beta |
| `ALPHA25_TECHNICAL_AUDIT.md` | Auditoria técnica, correções e balanceamento da fundação (TA-00–TA-09) |
| `INDUSTRIAL_EXPANSION_DESIGN.md` | Energia, logística, bases, pesquisa, eventos, megaprojetos, progressão e balanceamento |
| `ASTRAL_SKY_DESIGN.md` | Céus dinâmicos, catálogo astronômico, renderização, observação e megaprojetos visíveis |
| `PLANETARY_EXPLORATION_OVERHAUL.md` | Biomas, minérios, estruturas, dungeons, fauna, perigos e equipamentos planetários (PE-00–PE-13) |
| `EVENT_HORIZON_EXPANSION_DESIGN.md` | Especificação integral de Eventide, ondas, missão, A.R.I.S. e mineração pós-missão |
| `VISUAL_IDENTITY_OVERHAUL.md` | Identidade artística, interfaces, áudio, otimização gráfica e material promocional (VO-00–VO-14) |

`EVENT_HORIZON_EXPANSION_DESIGN.md` (revisão 2.0) substitui integralmente o antigo `BETA_EXPANSION_DESIGN.md`. Não criar subsistemas duplicados para cumprir duas especificações. O roadmap define a sequência; as especificações de domínio definem comportamento e testes. Quando uma funcionalidade aparece em duas, reutilizar o mesmo estado, registry e serviço.

## 2. Baseline conhecido e auditoria

Referência pública consultada na discussão: [Alpha 24](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.24), [Alpha 25](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.25) e [Alpha 18](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.18). Não pressupor que são a HEAD atual.

- Alpha 24: progressão Lua → Marte → Europa → Titã → Tritão → Próxima b; T6 usa propulsão de antimatéria, 80 unidades criogênicas para ida/volta, carta e traje reforçado. Confirmar implementação e IDs atuais.
- Alpha 25: Interferômetro de Horizonte, Anel de Acreção expansível de 1 a 50 duplas, coletores e estabilizadores despachados por cargueiro interestelar, limite compartilhado de produção entre receptores. Célula custa 60.000 FE; notas indicam 44 GameTests aprovados na versão, não na branch atual.
- Alpha 18: cadeia de petróleo e combustível via fluidos, tanques e módulo de abastecimento. Mapear sistemas atuais para reaproveitamento.
- Valores históricos de carvão (80 FE/t na Alpha 2) e Dyson (192 FE/t na Alpha 11) são referências para auditoria, não baseline comprovado atual.

Antes de qualquer marco: inventariar classes, IDs, componentes, receitas, tipos de missão, mapas, renderização, saves, integrações FE/fluidos/itens, guias e testes; verificar o que já foi implementado. Registrar baseline de sobrevivência, desempenho e compatibilidade. Se uma mecânica já existir, aprimorá-la ou validá-la, sem duplicá-la.

## 3. Visão de produto

O diferencial não é o número de planetas, mas a construção de uma civilização industrial interplanetária. Quatro pilares: Astral Sky; Interplanetary Industrial Network; Megastructure Engineering; A.R.I.S. A progressão deve conectar indústria terrestre, exploração, logística, energia estelar e inteligência artificial pessoal. Preservar a independência do mod e compatibilidade opcional.

## 4. Ordem de execução

Marcos abaixo são identificadores de planejamento, não números de release. Dividir cada marco em builds pequenas; trabalho paralelo somente se não introduzir conflitos e após autorização. Testes e documentação são contínuos.

| Marco | Entrega | Dependência / gate |
|---|---|---|
| A00 | Foundation Review: terminar revisões atuais; auditoria de código, saves e baseline; PE-00 (inventário de worldgen, fauna, loot, ferramentas e saves); iniciar VO-00/01 | Aprovação do diagnóstico e regressão existente |
| A01 | Industrial Rebalance: energia, cabos, máquinas, combustíveis, receitas, recursos e configurações; PE-01/TA-01 (tiers de mineração) | A00; ledger energético, progressão sem bloqueios e mineração validada |
| A02 | Interplanetary Logistics: filas, rotas, estoques, mineração remota e entrega em lote | A01; operações persistentes, sem duplicação e sem IA obrigatória |
| A03 | Orbital Infrastructure: estações expansíveis, docas, habitats e módulos de colonização | A02; construção segura, pressão/oxigênio e permissões |
| A04 | Astral Sky Foundation: catálogo, céu terrestre, posições, céus planetários e orbitais | A00; pode prototipar antes de A03, com render compatível |
| A05 | Scientific Discovery: telescópios, observatórios, dados e anomalias | A04 e progressão existente; descoberta sem RNG obrigatório |
| A06 | Megastructure Engineering: Dyson/anel, entregas em lote e representação visual | A01–A05 conforme função; limites compartilhados e migração |
| **PE** | **Planetary Exploration Overhaul (entre A06 e A07): PE-02/03 infraestrutura, PE-04–09 Lua→Próxima b um destino por vez, PE-10/11 consolidações, PE-12 integrações, PE-13 regressão** | A01 e A06; PE-00/01 já em A00/A01; PE-12 antes de A07; arte aprovada por asset |
| **PEV** | **Planetary Visual Revitalization (after Alpha 31, before A07): Moon, Mars, Europa, Titan and Triton; terrain materials, decor and architecture, planet-specific visual identity** | Alpha 31 released/frozen; concept/art approval by planet, before/after real screenshots, survival, generation, migration and performance validation; preserve existing progression. |
| A07 | Beyond the Event Horizon: EH-0 a EH-5, rota T6, cutscene, Eventide, ondas e cinco peças | A04–A06 e PE-12; buraco negro renderizado, retorno seguro e missão individual |
| A08 | A.R.I.S.: EH-6 a EH-9, montagem na Terra, entidade, terminal, MK I–V, módulos, personalidade e mineração pós-missão | A02–A03 e A07; um por jogador; sem dependências circulares |
| A09 | Astronomical Events (Alpha38): eclipse solar, eclipse lunar e chuva de meteoros cosméticos no Overworld; previsão no observatório | A04-A08; sem modificar economia, dano, tempo, iluminação de gameplay ou bloquear progressão |
| **VO** | **Visual Identity & Graphics Overhaul (entre A09 e A10): VO-00/01 fundação contínua, VO-02–11 lotes por família, VO-12 otimização, VO-13 material comercial, VO-14 aprovação global** | Aprovação visual contínua desde A00; funcionalidades principais concluídas; VO-14 antes de A10 |
| A10 | Alpha Finalization: EH-10, compatibilidade, balanceamento global, migração, documentação e testes | Todos os marcos essenciais (incluindo PE e VO-14) aceitos; autorização para Beta |

AS-01 a AS-08 são detalhados no Astral Sky; a representação de megaestruturas liga A04 a A06. AS-09 corresponde aos eventos A09; AS-10 é contínuo e finalizado em A10. PE-00/PE-01 são antecipados para A00/A01; os demais PE ocupam o bloco entre A06 e A07. VO-00/VO-01 começam na fundação e a aprovação artística é contínua em toda a Alpha; o bloco VO entre A09 e A10 executa a revisão global e VO-14 aprova a saída. Nenhuma feature planejada de Eventide/IA, PE ou VO deve ficar deliberadamente pendente para a Beta. Não renumerar A00–A10, PE, AS, EH, TA ou VO. Ajustar sequência se auditoria justificar, sem perder a missão ou criar duplicação.

### Decisoes de 24/12/2026 - revisao pre-Eventide

A sequencia atualizada, sem alterar os IDs dos marcos, e: fechar a reformulacao e a expedicao de cada mundo; revisar modelos, animacoes e comportamentos dos mobs de Lua, Marte, Europa e Tita (preservar os consensos de Proxima b e Tritao); revisar a infraestrutura orbital A03 existente; executar a revisao visual/mecanica global antes de A07 Eventide. A auditoria VO-14 final permanece antes de A10. A.R.I.S. MK I-V continua na Alpha.

**A03 - aprofundamento da estacao orbital existente:** auditar a base que ja existe e preservar o que funciona. Dar uma identidade propria aos habitats, expansao modular, docas e acoplamento, abastecimento/propulsao, energia, pressao e oxigenio, armazenamento/logistica, pesquisa e objetivos de progressao. A estacao deve ser uma base util e significativa, nao apenas ponto de passagem. Conceitos e escopo tecnico sujeitos a aprovacao antes da implementacao; validar em sobrevivencia, multiplayer, reconexao e migracao, sem duplicacao de recursos.

**Revisao global pre-Eventide:** Overworld e todos os ceus noturnos planetarios e orbitais, itens, blocos, maquinas, interfaces e mecanicas; refazer cutscenes de lancamento/pouso, animacoes de decolagem/pouso, contagem regressiva e HUD de oxigenio com leitura de traje espacial. Preservar a identidade e as mecanicas ja aprovadas. Direcao autoral inspirada na sensacao de liberdade e solidao cosmica de Interestelar, sem copiar assets ou trilhas.

**Beta:** Lucas fara uma prova pessoal em Sobrevivencia do zero em seu modpack, substituindo os mods espaciais sobrepostos pelo Astral Industries; feedback para balanceamento, desempenho, compatibilidade e maturacao. Sem novo planeta de grande porte antes da 1.0 sem decisao especifica.

## 5. Progressão integrada do jogador

Terra → Lua → Marte → Europa → Titã → Tritão → Próxima b (T6, Dyson/antimatéria) → descoberta da anomalia → Eventide → cinco peças → montagem na Terra → A.R.I.S. MK I–V. A exploração planetária aprofunda cada destino entre A06 e A07, mantendo todos úteis no endgame; a revisão visual global consolida a identidade do T1 ao endgame sem alterar mecânicas aprovadas. Logística, bases, pesquisa e megaestruturas evoluem em paralelo. Os requisitos reais dos destinos seguem a branch; não substituir indiscriminadamente cartas, recursos e receitas existentes.

As especializações industrial, energética e científica devem permitir escolhas opcionais sem criar três campanhas obrigatórias redundantes. Todo planeta deve continuar útil no endgame. Automação elimina viagens manuais repetitivas, não os custos e a necessidade de infraestrutura.

## 6. Regras de implementação e qualidade

- Preservar IDs, saves e comportamento publicado; versionar migrações e testar backups e rollback em cópias. Manter branch e JAR anterior recuperáveis.
- Separar cliente/servidor; servidor é autoridade de custos, permissões, inventários, energia, viagens e missões. Nunca depender de renderização para gameplay.
- Usar transações ou mecanismo equivalente validado na branch. Reservar recursos e registrar operações com IDs idempotentes; impedir perdas silenciosas, duplicações e acessos de terceiros.
- Nada de chunk loaders implícitos, varreduras globais por tick ou simulação maciça de blocos/entidades. Missões abstratas não carregam planetas. Medir MSPT/TPS, memória, entidades e tráfego.
- Assets, modelos, sons, diálogos e texturas próprios; não copiar Stellar View, Ad Astra ou Interestelar. Revisar licenças de dependências/recursos. Mod independente, JEI e integrações opcionais.
- EN-US e PT-BR, changelog em inglês, guias e receitas legíveis. Configurações server-side para gameplay e client-side para gráficos. Não oferecer configurações que violem requisitos aprovados (por exemplo, destruição de blocos pelas ondas).
- Testar em sobrevivência, não apenas criativo com insumos preparados. Registrar claramente quando uma fixture ou aceleração de tempo for usada. Não reportar testes não executados.

## 7. Gates para encerrar a Alpha

Todos os marcos essenciais aceitos e integrados; não basta compilar. Lista mínima:

- [ ] Progressão integral Terra → Eventide → A.R.I.S. MK V concluível em sobrevivência, sem comandos, sem dependências circulares ou RNG obrigatório.
- [ ] Minérios planetários exclusivos exigem diamante (T1–T4) e netherite (T5–T6/Eventide) conforme PE §3, validados em sobrevivência e automação, sem alterar a mineração vanilla global.
- [ ] Cada destino possui biomas, recursos, estruturas, dungeons, perigos e 1–2 espécies novas com utilidade recorrente; PE-04–PE-13 aceitos e integrados a A02–A06.
- [ ] Energia, receitas, combustíveis, estoque, transportes, mineração remota, estações e bases funcionam juntos com custos coerentes e planetas relevantes.
- [ ] Dyson e anel visíveis de modo coerente, automação em lote e limites compartilhados corretos.
- [ ] Astral Sky em Overworld, planetas, luas e órbitas; Eventide com buraco negro; configurações e fallback funcionais.
- [ ] Ondas a cada 3.600 ticks a 20 TPS, sem destruição de blocos; missão individual completa, recuperação segura de peças, retorno independente.
- [ ] Um A.R.I.S. por jogador, todos os tiers e módulos previstos funcionais, recuperação sem duplicação, personalidade e humor configuráveis.
- [ ] Eventos astronômicos e descobertas testados; nenhuma perda destrutiva aleatória de infraestrutura.
- [ ] Suíte preexistente e novos testes aprovados; cliente e servidor dedicado, concorrência, reinício, reconexão e migração de saves testados.
- [ ] Benchmark comparável ao baseline; qualidade gráfica configurável, sem regressão material não explicada; problemas de compatibilidade documentados.
- [ ] VO-00–VO-14 concluídos, identidade visual/sonora coerente do T1 ao endgame, assets pendentes aprovados e nenhum placeholder em build candidata.
- [ ] Documentação, permissões, guias, traduções, changelog e lista de limitações revisados.
- [ ] Aprovação explícita do responsável para transição de fase.

## 8. Beta e lançamento

Beta: public testing, gameplay refinement, compatibility/performance, migração, correções e release candidate. Priorizar feedback público, testar configurações de modpacks e servidores reais; mudanças grandes somente mediante nova aprovação. Não fixar número de Alphas nem data artificial. O release 1.0 depende de estabilidade e critérios de aceitação definidos após Beta. Nenhuma publicação automática.

## 9. Registro por marco

Antes: escopo, dependências, arquivos afetados, baseline, riscos e rollback. Depois: commits/artefato, comandos efetivamente executados, resultados, testes manuais, evidências, migração, limitações, tarefas pendentes, changelog EN e próxima proposta. Aguardar autorização para iniciar novo marco; não confundir aprovação do design com aprovação de código.

Estado deste pacote: especificações de design consolidadas (revisão 1.1, 2026-12-09). Nenhuma alteração funcional, compilação ou teste do mod foi executado nesta consolidação documental. Auditoria de HEAD e valores finais continuam necessárias antes de cada marco.

### Atualizacao de 25/12/2026 - Alpha 34 / Echoes of Ice

- Tritao e a revitalizacao de 11 mobs aprovados visualmente. O Ice Warden de Tritao entrou no rebrand com autorizacao explicita; Vault Custodian e os dois mobs de Proxima b permanecem com os modelos aprovados.
- Proxima etapa: revisao da infraestrutura orbital existente e revitalizacao global do Overworld, incluindo mecanicas, animacoes de decolagem/pouso, HUD/contagem regressiva, itens, blocos e maquinas, ceus noturnos de todos os mundos e bases orbitais.
- A auditoria global de oxigenio fica para o final desta revisao, antes de A07 Eventide / A08 A.R.I.S., sem alterar os IDs dos marcos.

**Correcao pendente (24/12/2026, relato de Lucas) - oxigenio:** na Lua, clicar com o botao direito em qualquer lugar aparentemente recupera oxigenio. Reproduzir em Sobrevivencia com oxigenio parcialmente gasto, mao vazia e itens/blocos comuns; medir antes/depois, incluindo mao secundaria e outros mundos. Corrigir para reabastecer apenas por fonte legitima (recipiente consumido, recarga, habitat/estacao pressurizada conforme regra existente), sem prejudicar interacoes normais. Incluir regressao de uso incorreto, uso correto, multiplayer e modpack na auditoria mecanica global pre-Eventide. Ainda nao investigado nem corrigido.


## Decisão de 29/12/2026 - Alpha38 e transição para Beta

Lucas aprovou o recorte final A09: exclusivamente eclipse solar e lunar, chuva de meteoros no Overworld e previsão no observatório. Cometas, auroras, alinhamentos, anomalias gravitacionais, atividade de buracos negros e oportunidades científicas adicionais ficam fora deste lançamento, sujeitos a decisão futura. Sem obrigação de novo planeta ou sistema antes de Beta.

A Alpha38 encerra o escopo de funcionalidades Alpha aprovado por Lucas. A aprovação da fase não significa que todo teste ideal foi executado: provas comparativas de desempenho, campanha Survival integral e concorrência dedicada multi-cliente continuam como trabalho de maturação. O primeiro marco planejado da Beta é o Manual de Campo Astral nativo, bilíngue e progressivo; iniciar implementação somente após aprovação específica.

## Beta 1 - Manual de Campo Astral

Primeiro marco Beta autorizado: manual nativo, bilíngue, opcional, 31 páginas e 98 referências de receitas. A progressão existente permanece intacta. Validação isolada e smoke de integração concluídos; Survival integral, multiplayer dedicado simultâneo e benchmarks comparativos continuam pendentes. Próximos marcos somente após aprovação.

## Beta 2 - First Field Feedback

Correções oriundas da primeira prova orgânica: tutorial e navegação direta de receitas, tradução, catálogo Criativo/JEI, ícones e escala/rotação celeste do Overworld. Nenhuma nova mecânica, alteração de proteção de trajes, alteração de receitas ou calendário. Provas isoladas e modpack completo aprovadas, campanha integral e multiplayer dedicado/performance permanecem etapas da Beta.
