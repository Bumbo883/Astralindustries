# Astral Industries — Beyond the Event Horizon

> **Game Design Document (GDD) + Technical Design Specification (TDD)**  
> Revisão: 2.0 | Data: 2026-12-06 | Status: expansão integral aprovada para planejamento da Alpha, antes da Beta  
> Projeto: Astral Industries | Destino sugerido: `docs/design/EVENT_HORIZON_EXPANSION_DESIGN.md`  
> Público: responsável pelo projeto e agente de desenvolvimento Codex  
> Idioma de design: PT-BR; nomes de conteúdo e identificadores técnicos propostos em inglês.

---

## 0. Instrução obrigatória ao Codex

**Revisão de fase [APROVADO]:** esta especificação substitui integralmente o antigo `BETA_EXPANSION_DESIGN.md`. Eventide, a cutscene, as ondas, a missão e o A.R.I.S. completo (MK I–V e módulos) passam para a Alpha, sem introdução antecipada do robô fora da missão e sem divisão em gerações. A Beta será voltada principalmente à validação e ao refinamento. Consultar `ALPHA_MASTER_ROADMAP.md`, `INDUSTRIAL_EXPANSION_DESIGN.md` e `ASTRAL_SKY_DESIGN.md` para dependências e integração. Esta especificação não é uma ordem para implementar tudo de uma vez: concluir as revisões em andamento e obter autorização explícita para cada marco da Alpha. Não modificar código ou saves apenas porque o documento foi anexado.

Ao receber essa autorização:

1. Ler `AGENTS.md`, instruções locais, roadmap, documentação, changelog e código da branch atual; identificar os módulos e APIs existentes e a suíte de testes. Não assumir que os exemplos técnicos deste documento correspondem ao código real.
2. Conferir a situação de foguetes T1–T6, rotas tripuladas, dimensões, pouso, combustível, estações, cargo rockets, mineração, energia, Dyson, antimatéria e controlador planetário. As notas públicas da Alpha 24 confirmam uma rota T6 para Próxima b, com propulsão avançada, traje reforçado e combustível criogênico. **A situação da branch precisa ser auditada.** Se T6 já existir, estender seu comportamento ou introduzir uma variante compatível apenas mediante aprovação; se não existir, implementar no marco apropriado. Não duplicar IDs, classes, receitas ou progressões.
3. Propor uma alteração por marco, com escopo, arquivos afetados, riscos, migração, testes e procedimento de rollback. Reutilizar as abstrações existentes e evitar reescritas gerais sem justificativa.
4. Fazer alterações em branch de trabalho, preservar a versão anterior e os mundos de teste, e manter os identificadores já publicados. Nunca sobrescrever backups ou modificar mundos de produção durante testes.
5. Compilar, executar a suíte de regressão e validar no cliente e em servidor dedicado antes de declarar um marco concluído. Registrar resultados reais, falhas e limitações. Não confundir um build bem-sucedido com uma funcionalidade validada.
6. Entregar documentação, changelog em inglês, localização `en_us`/`pt_br`, evidências reais de execução e instruções de reprodução. Nenhum release público automático sem autorização.

### Modo de economia de tokens

Aplicar `CODEX_TOKEN_ECONOMY.md` por padrão. Para cada marco EH, ler esta seção, decisões aprovadas (§1.1), seções funcionais pertinentes, segurança/persistência (§11), critérios de aceitação (§14) e integrações (§17). Consultar o roadmap mestre para autorização e dependências. Usar leitura progressiva e registro compacto de continuidade, sem reler o documento integral a cada alteração localizada; ampliar contexto quando necessário. Modo completo disponível sob solicitação ou para alterações transversais. Não reduzir testes ou garantias de segurança.

### Convenções

- **[APROVADO]**: escolha consolidada pelo responsável; não alterar sem consentimento.
- **[PROPOSTA]**: solução de design recomendada, sujeita a refinamento e aprovação durante a Alpha.
- **[VALIDAR]**: depende da arquitetura real, de protótipo ou de testes de balanceamento.
- Todos os números que não foram explicitamente aprovados são parâmetros iniciais de protótipo, não promessas de balanceamento final.
- A base histórica é Minecraft 26.1.2, NeoForge 26.1.2.130 e Java 25. Confirmar o toolchain da branch Alpha; não atualizar dependências apenas para esta expansão. JEI opcional; nenhuma dependência externa obrigatória nova.

## 1. Visão, objetivos e escopo

**Beyond the Event Horizon** (título de trabalho) transforma a progressão espacial avançada em uma expedição narrativa: atravessar uma anomalia gravitacional, sobreviver ao planeta oceânico Eventide, recuperar cinco partes de uma inteligência artificial e reconstruí-la na Terra. A.R.I.S. passa a ser uma conquista pessoal e uma camada de automação de endgame. Eventide continua relevante após o resgate por meio de recursos exclusivos e mineração remota.

Pilares: exploração cinematográfica; sobrevivência ambiental previsível e justa; descoberta guiada; automação inteligente; retorno industrial de longo prazo; estabilidade multiplayer.

Fora do escopo inicial: física relativística real, simulação de fluidos planetários, destruição de blocos pelas ondas, IA generativa ou dependente de internet, exércitos de robôs, controle irrestrito de máquinas de terceiros, port para outros loaders e alteração global de tick rate. O acesso por buraco negro e o planeta de destino constituem ficção científica, não uma afirmação sobre buracos negros reais.

### 1.1 Decisões consolidadas [APROVADO]

| Tema | Requisito |
|---|---|
| Mundo | Eventide, planeta predominantemente oceânico que orbita um buraco negro |
| Acesso | Buraco negro como portal; travessia cinematográfica usando foguete T6 adequado |
| Ondas | Uma a cada 3 minutos; dano e empurrão; **sem destruir blocos** |
| Missão | Recuperar cinco peças da IA; voltar à Terra para montar |
| Nome da IA | A.R.I.S. — Autonomous Robotic Intelligence System |
| Arquitetura | Híbrida: entidade física e terminal de gerenciamento |
| Progressão | Tiers e módulos expansíveis |
| Quantidade | Uma unidade por jogador, sem unidades adicionais simultâneas |
| Personalidade | Diálogos, personalidade e humor configurável |
| Pós-missão | Recursos exclusivos e mineração espacial automatizada |
| Dilatação temporal | Efeitos visuais e narrativos somente |
| Entrega | Integralmente na fase Alpha, após autorização por marco; concluir antes da Beta |

## 2. Jornada do jogador e narrativa

Fluxo obrigatório de alto nível:

```mermaid
flowchart TD
    A[Progressão tecnológica existente] --> B[Desbloquear rota e T6 compatível]
    B --> C[Preparar combustível, traje e suprimentos]
    C --> D[Selecionar anomalia no mapa estelar]
    D --> E[Lançamento e cutscene do buraco negro]
    E --> F[Pousar em Eventide]
    F --> G[Detectar sinais e sobreviver às ondas]
    G --> H[Recuperar cinco componentes]
    H --> I[Retornar à Terra]
    I --> J[Montar e ativar A.R.I.S.]
    J --> K[Instalar módulos e aprimorar tiers]
    H --> L[Desbloquear prospecção e mineração remota]
    L --> K
```

[PROPOSTA] Uma antiga expedição científica tentou atravessar uma anomalia e perdeu comunicação com a Terra. Seus módulos de pesquisa ficaram distribuídos pelo oceano. Um sinal de emergência recebido no sistema de navegação revela a rota. Mensagens de rádio e registros fragmentados explicam a missão; a história é contada por ambiente, objetos e interfaces, sem depender de NPCs ou longas cenas obrigatórias. A.R.I.S. é reconstruído a partir dos componentes recuperados e reconhece o jogador que o ativou.

Usar nomes, diálogos, modelos, texturas, sons e lore originais. A inspiração em *Interestelar* não autoriza copiar TARS, personagens, trilha, falas, cenas ou assets do filme. Não utilizar recursos de outros mods sem licença compatível e atribuição quando exigida.

## 3. Rota espacial e travessia do buraco negro

### 3.1 Requisitos de acesso

- [APROVADO] Rota exclusiva de foguete T6 adequado; T1–T5 não podem acessar Eventide.
- [PROPOSTA] Utilizar o mapa estelar e o fluxo de voo existentes. A rota pode exigir um componente de estabilização gravitacional ou carta de navegação e tecnologia de antimatéria já existente, caso isso não duplique a progressão atual.
- [PROPOSTA] Validar no servidor destino, tier, componentes, combustível, assentos, permissões e condições de pouso. Exibir custo de ida e volta e reserva antes de confirmar. Preservar combustível e nave em caso de recusa.
- [VALIDAR] Definir relação com Próxima b e a infraestrutura de buraco negro/anel de acreção já mencionada nas notas de Alpha. A anomalia de Eventide deve ser uma rota nova, não substituir o destino ou megaestrutura existente.

### 3.2 Sequência cinematográfica

| Fase | Conteúdo | Duração inicial [PROPOSTA] |
|---|---|---:|
| Lançamento | Reutilizar o lançamento existente | Conforme sistema atual |
| Aproximação | Disco de acreção, estrelas, aproximação da câmera | 5 s |
| Distorção | Curvatura visual estilizada, vibração leve, rádio instável | 5 s |
| Travessia | Escurecimento/transição, partículas e som original | 4 s |
| Chegada | Revelação de Eventide e pouso | 6 s + pouso existente, se aplicável |

O cliente renderiza a experiência; o servidor controla estado da viagem, passageiros, combustível, destino e teleporte. Preferir geometria/texturas animadas e efeitos locais a uma simulação real de lente gravitacional. Não exigir shaderpack. Prever perfil de efeitos reduzidos, opção de pular apresentação após confirmação (sem alterar tempo/custo da viagem), legendas, ajuste de tremor/flash e fallback para clientes sem suporte ao efeito.

### 3.3 Estados e recuperação [PROPOSTA]

Estados lógicos: `PREPARED → LAUNCHING → APPROACH → TRANSIT → ARRIVAL → LANDED`, com `ABORTED`/`RECOVERY` conforme sistema existente. Persistir um ID único de voo, nave, passageiros, origem/doca, destino, fase, custo debitado e tick da transição. Transições idempotentes; reenvio de pacote, reinício ou reconexão não podem cobrar, teleportar ou gerar a nave duas vezes.

O servidor deve escolher pouso seguro (plataforma ou área estável e rasa). Garantir rota de retorno e plano de emergência caso falhe o carregamento da dimensão, o jogador desconecte, morra ou a nave não seja encontrada. Não prender o jogador em câmera bloqueada. O retorno não depende de concluir a missão; usar nave/módulo de retorno com doca vinculada e reserva exibida na interface. [VALIDAR] Política de resgate e custo compatíveis com o sistema de voo atual; evitar teleporte gratuito explorável e softlocks.

**Aceitação:** acesso negado a T1–T5; T6 elegível completa ida e volta; custo debitado uma vez; retorno continua possível sem as cinco peças; cutscene não afeta outros jogadores; reconexão e reinício em cada fase recuperam estado coerente; os destinos existentes continuam operacionais.

## 4. Eventide — dimensão oceânica

[APROVADO] Mundo dominado por água, com buraco negro visível no céu, ondas gigantes e instalações de pesquisa abandonadas. [PROPOSTA] Ambiente solitário e cinematográfico, sem criaturas naturais ou vegetação na primeira versão.

| Parâmetro | Referência de protótipo [PROPOSTA] |
|---|---|
| Superfície | Oceano contínuo, exceto estruturas artificiais |
| Águas rasas | Predominantemente 1–4 blocos |
| Regiões abissais | 30–80 blocos, distribuição controlada |
| Atmosfera | Não respirável; usar sistemas existentes de traje/oxigênio |
| Gravidade | Superior à terrestre; testar movimentação, natação e pouso |
| Céu | Buraco negro e disco de acreção originais, estáveis no horizonte |
| Iluminação | Fria, nebulosa, com contraste suficiente para exploração |
| Som | Vento, água, aviso de onda e ruído gravitacional originais |
| Tempo | Apenas representação narrativa/visual; sem alterar clocks do servidor |

Reutilizar registro de dimensões, biomas e geração data-driven existentes. Gerar fundo oceânico, planícies rasas e zonas profundas de forma determinística por seed. Instalações e pontos de pouso devem ter espaçamento que permita planejamento de rotas e abrigos. Não usar chunks permanentemente carregados. Alterações em geração futura devem respeitar estruturas e chunks já existentes.

[PROPOSTA] HUD de expedição com oxigênio, próximo evento de onda, scanner de sinais e registro de missão. A dilatação temporal pode aparecer em relógios, transmissões e mensagens; não acelerar plantações, missões, máquinas, redstone ou outras dimensões, nem alterar o tempo efetivamente transcorrido dos jogadores.

**Aceitação:** dimensão acessível somente pelo fluxo previsto, terreno predominantemente aquático, ponto de pouso seguro, estruturas localizáveis, céu renderizado sem shader obrigatório, regras de sobrevivência compatíveis, retorno funcional e nenhuma alteração de tempo em outras dimensões.

## 5. Ondas colossais

### 5.1 Regras de gameplay

- [APROVADO] Ciclo nominal de 180 segundos (3.600 ticks a 20 TPS), dano e empurrão, **nenhuma destruição ou substituição de blocos pela mecânica de onda**. Não adicionar opção de destruição nesta expansão. A onda não move água real, não remove máquinas, não quebra plantações nem altera terrenos.
- [PROPOSTA] Um evento sincronizado por dimensão, com frentes visuais reproduzidas na região de jogadores ativos. Não criar um cronômetro independente por jogador nem reiniciar o ciclo ao entrar na dimensão.
- [PROPOSTA] Abrigos certificados nas instalações, interior de nave segura e profundidade suficiente oferecem proteção. Construções do jogador podem proteger se obedecerem a critérios explícitos e testáveis de abrigo. Não considerar um único bloco ou teto aberto proteção integral. Definir e exibir regras antes da implementação; um abrigo não pode proteger através de paredes inexistentes.
- [PROPOSTA] O scanner gravitacional indica tempo e direção. Avisos também no HUD e áudio; não exigir scanner para perceber perigo iminente. Evitar morte inevitável logo após chegada ou reconexão (pouso seguro e janela de proteção limitada, sem imunidade explorável).

| Parâmetro | Valor inicial [PROPOSTA] |
|---|---:|
| Altura visual | 40–60 blocos |
| Largura visual de referência | 256 blocos |
| Velocidade | 4 blocos/s (0,2 bloco/tick) |
| Aviso | 30 s antes da passagem prevista |
| Dano de referência | 8 pontos de vida por impacto antes das proteções aplicáveis |
| Empurrão | Forte, limitado para evitar lançamento excessivo ou atravessar paredes |
| Frequência de verificação | A cada 5 ticks, com teste de segmento varrido |
| Impacto repetido | No máximo um dano principal por entidade e onda |

Os 180 segundos são a cadência aprovada; dano, altura, velocidade, aviso, proteção e abrangência são ajustáveis após prototipagem. Em servidor com TPS reduzido, a duração real poderá exceder 180 s; usar tempo de jogo do servidor, não relógio do cliente. Decidir com o responsável caso se deseje tempo real estrito.

### 5.2 Arquitetura técnica [PROPOSTA]

`TidalWaveManager` (nome conceitual) mantém índice do evento, origem, direção, tick inicial e parâmetros do ciclo em dados persistentes da dimensão. A posição pode ser calculada por uma frente plana: `s(t) = s0 + velocidade * ticks_decorridos`; impacto quando a entidade cruza a faixa varrida desde a última avaliação. Considerar largura, altura e terreno local. Usar regiões limitadas aos chunks carregados e uma regra espacial determinística para que clientes distantes tenham frentes locais coerentes e previsíveis. Prototipar antes de congelar o algoritmo: uma única faixa de 256 blocos não pode deixar jogadores fora da área sem eventos para sempre.

Servidor consulta apenas entidades elegíveis em áreas carregadas próximas à frente; nunca itera todos os blocos ou chunks do planeta. Registrar IDs de entidades já atingidas no evento (estrutura limitada, expirada ao final); tratar morte, mudança de dimensão e reconexão. Definir política para criaturas, itens, veículos, NPCs e A.R.I.S.; por padrão, evitar perda gratuita de itens e veículos de retorno. Aplicar efeitos uma vez, respeitar permissões e proteções aplicáveis. Não permitir pacotes de cliente solicitando dano.

Cliente recebe snapshot do evento ao entrar e atualizações compactas de sincronização. Renderizar malha animada, crista, espuma, spray e névoa com LOD, descarte fora do campo de visão e distância configurável. Não criar entidades/blocos por coluna da onda. Um perfil de qualidade baixo deve preservar direção, aviso e área de perigo. O servidor dedicado não pode carregar classes de renderização.

**Aceitação:** ciclo a cada 3.600 ticks a 20 TPS; dois jogadores próximos veem a mesma fase/direção; perigo visual e colisão são coerentes; exposto recebe dano e empurrão, protegido não; nenhum bloco é destruído ou trocado; onda não atinge outra dimensão; reinício e entrada tardia sincronizam o ciclo; nenhuma geração massiva de chunks nem crescimento ilimitado de entidades.

## 6. Missão das cinco peças

[APROVADO] Cinco peças distintas, obtidas em Eventide e montadas exclusivamente na Terra. [PROPOSTA] Cinco instalações/destroços com desafios próprios, sem dependência de sorte em loot genérico.

| Nº | Peça (EN / PT-BR) | Local | Desafio |
|---|---|---|---|
| 1 | Artificial Intelligence Core / Núcleo de IA | Centro de pesquisa | Restaurar energia e acessar terminal |
| 2 | Robotic Chassis / Chassi robótico | Instalação industrial | Recuperar estrutura danificada |
| 3 | Autonomous Power Core / Núcleo energético autônomo | Estação submersa | Exploração subaquática e oxigênio |
| 4 | Mobility Module / Módulo de mobilidade | Destroços de nave | Rastrear sinal e alcançar destroços |
| 5 | Neural Memory Unit / Unidade de memória neural | Arquivo científico remoto | Planejar deslocamento e sobreviver às ondas |

O scanner revela direção/distância de sinais e a interface informa peças obtidas (0/5), sem exigir busca infinita. [PROPOSTA] Ordem flexível após o primeiro sinal; desafios curtos e claros. Todas as instalações fornecem pistas ou acesso a abrigo adequado. A missão permite múltiplas viagens.

### 6.1 Persistência, multiplayer e anti-softlock

- Registrar por UUID de jogador peças desbloqueadas, recuperadas, montagem concluída e estado de reemissão. Não usar um baú global consumível como única fonte da peça.
- Instalações são públicas, mas a recompensa de missão é individual, validada no servidor por interação legítima com terminal/estrutura. Dois jogadores podem concluir a mesma missão independentemente. [PROPOSTA] Cooperação permitida nos desafios; progresso e propriedade continuam individuais.
- Os itens físicos podem ser exibidos no inventário, mas o registro pessoal é a autoridade. Vincular peças da missão ao proprietário ou validar posse e elegibilidade na montagem. Impedir transferência que permita pular a missão ou duplicar a IA. A decisão sobre itens vinculados deve respeitar regras existentes do projeto.
- [PROPOSTA] Se uma peça for perdida por morte, lava ou descarte, oferecer recuperação controlada após a descoberta legítima. Invalidar emissão anterior ou validar tokens únicos para evitar duplicação. A recuperação não repete a missão completa.
- Separar progresso da missão, desbloqueio de mineração e identidade de A.R.I.S. para preservar ambos em atualizações.

**Aceitação:** cada desafio entrega exatamente uma peça elegível; cinco peças diferentes são necessárias; dois jogadores podem completar a missão; sair/reentrar mantém progresso; perda de peça recuperável sem duplicar recompensa; montagem fora da Terra ou com peças inválidas é recusada.

## 7. A.R.I.S. — entidade e estação de montagem

**A.R.I.S. = Autonomous Robotic Intelligence System.** Aparência original: robô geométrico industrial-futurista, painéis metálicos articulados, detalhes de luz, silhueta própria, animações de marcha e repouso. Não copiar o desenho específico de TARS. [PROPOSTA] Nome de exibição personalizável; identidade interna imutável.

### 7.1 Montagem e propriedade

- [APROVADO] Uma unidade por jogador, construída na Terra com as cinco peças.
- [PROPOSTA] `AI Assembly Station` consome as cinco peças válidas, materiais avançados compatíveis com a progressão existente e energia. Custo e duração a definir após testes. Exibe requisitos e progresso; inicialização com animação e diálogo original.
- [PROPOSTA] Registro global autoritativo `owner UUID → unit UUID`, persistente entre dimensões e sessões. Entidade física, terminal e eventual item de transporte são representações da mesma unidade; nunca podem criar um segundo registro ativo.
- Montagem deve ser atômica: validar proprietário, insumos e inexistência de unidade; reservar/consumir insumos; criar registro e ativar entidade/estado; permitir recuperação segura de transação interrompida. Não perder materiais em caso de falha sem política de restituição.
- [PROPOSTA] Se destruído/perdido, permitir reconstruir ou chamar a mesma unidade em estação autorizada, mediante custo e cooldown ajustáveis. Manter identidade, tiers e módulos; invalidar representação antiga antes de materializar outra. Perder o robô não obriga refazer as cinco peças. Não permitir clonagem por creative pick, NBT, itens, morte, teleportes, chunks descarregados ou reinício em jogo normal; comandos administrativos de teste documentados e auditáveis.
- Jogadores offline não perdem propriedade. Em servidor, proprietário autoriza terminal e tarefas; outras pessoas não podem retirar itens, alterar rede ou assumir controle por padrão.

### 7.2 Modos de operação [PROPOSTA]

| Modo | Comportamento |
|---|---|
| Companion | Entidade acompanha o dono, reage ao ambiente e conversa; sem automação industrial remota |
| Worker | Tarefas físicas delimitadas por região e permissões; usa energia, respeita obstáculos |
| Administrator | Ancorado à AI Control Station, administra rede de máquinas compatíveis; lógica de tarefas no servidor |
| Standby | Sem tarefas produtivas; repouso ou recarga |

Apenas um modo efetivo por vez. Terminal é uma estação de controle e não um segundo robô. [PROPOSTA] Transição física↔ancorada mantém UUID, inventário e estado. Não forçar chunks carregados para acompanhar dono; se destino está descarregado, suspender ação ou usar recuperação explícita sem duplicar unidade. Limitar pathfinding, recálculo e raio de seguimento; nunca atravessar paredes arbitrariamente.

### 7.3 Energia e tarefas

Usar a API de energia existente. [PROPOSTA] bateria inicial de 100.000 FE, consumo base 20 FE/t enquanto ativo, custo incremental por módulo ou operação e modo standby de consumo reduzido/nulo conforme balanceamento. Recarga em estação compatível. Ao faltar energia, pausar tarefas sem perder recursos, preservar fila e indicar motivo. Números experimentais.

A IA é um planejador determinístico por regras: filas, prioridades, condições, reservas, execução e resultados. Não usar LLM, serviços externos, chaves de API, internet ou coleta de conversas. Uma tarefa passa por `QUEUED → RESERVED → RUNNING → COMPLETED`, ou `PAUSED/FAILED/CANCELLED`. Registrar ID, alvo, custos, reserva, dono, progresso e resultado; limitar fila, tentativas, frequência e trabalho por tick. Recursos movimentados atomicamente com API compatível; sem criar itens ou FE. Descarregamento, ausência de permissão, falta de energia, inventário cheio e mudança de bloco são condições normais de pausa/falha.

**Aceitação:** um jogador não consegue ativar duas unidades; dois jogadores podem ter uma cada; todos os modos funcionam e respeitam propriedade; recuperação não duplica; tiers/módulos sobrevivem à troca de modo e reinício; falta de energia pausa; não há tarefa de outro jogador sem permissão.

## 8. Tiers, módulos e balanceamento

[APROVADO] Tiers e módulos expansíveis. [PROPOSTA] Cinco tiers, com melhorias na unidade existente, nunca criação de outro robô. Tier determina capacidade de processamento, slots de módulos e eficiência máxima; módulos habilitam funções específicas. Melhorias exigem energia, componentes industriais e recursos de Eventide, evitando desbloquear todo o endgame imediatamente.

| Tier | Slots iniciais de módulo | Redução máxima no Cargo Rocket* | Foco proposto |
|---|---:|---:|---|
| MK I | 2 | 10% | Tarefas locais e combustível |
| MK II | 3 | 20% | Agricultura e rotas |
| MK III | 4 | 30% | Logística e missões |
| MK IV | 5 | 40% | Gestão industrial e energética |
| MK V | 7 | 50% | Administração integrada de endgame |

\* Redução somente com módulo de otimização instalado/ativo, energia disponível, modo e permissão válidos; os valores são tetos experimentais. Não acumular descontos de vários robôs, equipes, terminais ou múltiplos módulos. Respeitar capacidade e custos mínimos da nave. Não aplicar retroativamente a missões em trânsito.

### 8.1 Catálogo funcional [PROPOSTA]

| Módulo | Função mínima | Limites e regras |
|---|---|---|
| Agricultural Management | Colher plantas maduras, armazenar e replantar | Área marcada, sementes reais, saída disponível, permissões; inicialmente crops vanilla em chunks carregados |
| Fuel Management | Monitorar reservas e transferir combustível a veículos/estações elegíveis | Não criar combustível; respeitar tipo, capacidade, mínimos e reserva configurada |
| Flight Optimization | Reduzir consumo de missões de Cargo Rocket | Um desconto por missão; não aplicar a voo tripulado por padrão |
| Mission Control | Agendar missões não tripuladas de carga/mineração | Reutilizar motor de missões, reservar combustível/carga e respeitar limites |
| Industrial Management | Monitorar insumos, saídas e estado de máquinas; iniciar operações suportadas | Somente APIs explícitas; sem alterar receitas ou ignorar requisitos |
| Energy Management | Monitorar rede e configurar prioridades onde houver suporte | Não gerar energia adicional; sem desligar redes de terceiros |
| Resource Management | Estoque mínimo/máximo, transferências e solicitações de reposição | Inventários autorizados, transações e limites; sem loops entre dois destinos |

Primeira entrega funcional recomendada: Fuel Management + Flight Optimization + Agricultural Management (liberação por etapas, respeitando slots). Demais módulos somente após validação do modelo de tarefas. Compatibilidade com mods de terceiros é opcional e exige integração específica; não prometer controlar toda máquina FE.

### 8.2 Cálculo de combustível

Para custo inteiro e desconto em pontos percentuais:

```
preco = max(custo_minimo, ceil(custo_base * (100 - desconto_percentual) / 100))
```

Exemplo de protótipo: 32 unidades com 30% = 23 unidades. Fazer cálculo em inteiro de capacidade adequada, arredondar para cima, limitar desconto e validar custo mínimo. Calcular no servidor uma única vez na confirmação, armazenar custo e bônus efetivamente aplicados na missão. UI mostra base, desconto, custo final e reserva. Cancelamento/reembolso deve obedecer ao motor existente, sem gerar saldo extra.

## 9. Interface, personalidade e diálogos

[APROVADO] Diálogos, personalidade e humor configurável. [PROPOSTA] AI Control Station com identidade, modo, tier, carga energética, slots de módulos, estado da rede, fila, últimos resultados, configuração de regiões, limites, diagnóstico e opções de personalidade. GUI usa o padrão visual atual do mod, com informações legíveis e componentes acessíveis. Ações e alterações verificadas no servidor.

Parâmetros sugeridos: humor 0–100%, frequência de diálogos (desligado/baixa/normal/alta), mensagens em chat ou HUD e nome de exibição. Humor altera somente seleção/frequência de falas, nunca segurança, eficiência, custo ou probabilidade de concluir uma tarefa. Personalidade base: pragmática, levemente sarcástica, confiável. Diálogos localizados via chaves de tradução, com cooldown por evento e sem flood no chat.

Exemplos originais (não finais):

- Ativação: “Sistemas operacionais. Recomendo que mantenhamos os pés longe de anomalias gravitacionais.”
- Combustível baixo: “A reserva está abaixo do limite. Suspendi novos despachos.”
- Colheita: “Ciclo agrícola concluído. As plantas continuam sendo excelentes em ficar paradas.”
- Energia crítica: “Energia insuficiente. Priorizei a integridade dos dados.”

Sem voz sintetizada obrigatória; sons originais são opcionais. Não imitar voz, falas ou personalidade específica de personagem de filme.

## 10. Eventide após a missão

[APROVADO] O planeta deve oferecer recursos exclusivos e mineração automatizada, além da expedição das cinco peças. [PROPOSTA] Desbloquear rota de mineração remota depois de exploração tripulada e da recuperação das cinco peças; construção dos tiers superiores de A.R.I.S. demanda materiais locais. A montagem inicial não depende de mineração remota, evitando ciclo de dependências.

| Recurso candidato | Aplicação |
|---|---|
| Gravitational Crystal | Processadores e estabilização gravitacional |
| Temporal Alloy | Liga fabricada para componentes avançados; sem alterar ticks |
| Event Horizon Fragment | Tecnologia gravitacional fictícia |
| Neural Data Fragment | Aprimoramentos de memória e módulos |
| Abyssal Mineral | Materiais resistentes e infraestrutura de exploração |

[VALIDAR] Reduzir/reutilizar catálogo se houver recursos equivalentes no mod. Definir geração, receitas, loot, raridade, tempos, custos e usos claros antes de introduzir cada item. Recursos não devem servir apenas como enchimento nem trivializar planetas anteriores.

Reutilizar Cargo Rocket/missões de mineração existentes; não manter drones ou planetas carregados para simular extração. Persistir missão, dono, recursos elegíveis, custos, tempo e entrega. Definir retornos por tabelas configuráveis e impedir geração duplicada por reinício, reenvio ou inventário cheio. A.R.I.S. pode otimizar e agendar missões, mas mineração básica em Eventide não deve exigir simultaneamente todos os módulos da IA. Evitar dependência circular de crafting.

**Aceitação:** rota remota bloqueada antes do desbloqueio; extração consome recursos/custos previstos; resultado entregue uma vez; saída cheia mantém carga pendente; upgrades têm uso efetivo dos recursos; missões antigas permanecem funcionais.

## 11. Arquitetura, persistência e segurança multiplayer

Nomes abaixo são **conceituais**, não exigem uma classe nova para cada função. Mapear aos padrões reais do projeto.

| Responsabilidade | Dados persistentes mínimos |
|---|---|
| Viagem | ID de voo, nave, passageiros, origem/destino, fase, reserva e custo aplicado |
| Ondas | Seed/índice, tick de referência, direção, parâmetros e impactos necessários à recuperação |
| Missão | UUID do jogador, cinco flags de descoberta/resgate, tokens/estado de montagem e desbloqueios |
| Identidade A.R.I.S. | UUID da unidade/dono, tier, modo, localização/âncora, módulos, energia, inventário, revisão |
| Tarefas | IDs, estados, alvos, reservas, custos, progresso, cooldown e resultados pendentes |
| Mineração/carga | Reutilizar dados atuais de missão, com IDs e entrega idempotente |

Utilizar mecanismos de dados persistentes e versionamento existentes (ou SavedData/componentes/BlockEntity conforme compatibilidade real), marcar estado alterado para salvamento, incluir versão de esquema e testes de migração. Resolver divergências após crash de forma conservadora, priorizando não duplicar itens, energia, combustível ou robôs. Não reinicializar registros existentes ao carregar mundo antigo.

Rede: servidor autoritativo; cliente recebe somente o necessário. Validar pacotes por dono, distância, dimensão, menu aberto, modo, existência do alvo e limites de entrada. Rate limit para ações repetitivas; não confiar em energia/custo/UUID informado pelo cliente. Permissões locais, regiões autorizadas e integrações de proteção de terreno quando disponíveis. Sem forçar chunks, sem varrer inventários alheios, sem tarefas offline em regiões descarregadas. Tarefas abstratas já suportadas pelo motor de missões podem continuar com as regras atuais de persistência, sem carregar o planeta.

Separação client/server, sem classes de render em servidor dedicado. Não usar threads assíncronas para modificar mundo diretamente. Orçamento limitado por tick para waves, pathfinding, scans e execução de tarefas; perfis gráficos independentes do gameplay. Medir desempenho antes/depois com cenário reproduzível, mesma máquina, seed, mods e número de jogadores. Meta de referência: manter 20 TPS em condições de teste adequadas e evitar regressões materiais de MSPT/memória; fixar limites numéricos de aprovação após baseline, não prometer desempenho universal.

## 12. Conteúdo e IDs candidatos

Usar namespace real do mod (historicamente `astral_industries`) após conferir registries. Nomes abaixo são candidatos, não IDs já registrados:

- Dimensão: `eventide`; rota: `eventide_black_hole`.
- Peças: `ai_core`, `robotic_chassis`, `autonomous_power_core`, `mobility_module`, `neural_memory_unit`.
- Equipamentos: `gravitational_scanner`, `ai_assembly_station`, `ai_control_station`, `aris` (entidade).
- Módulos: `agricultural_module`, `fuel_management_module`, `flight_optimization_module`, `mission_control_module`, `industrial_management_module`, `energy_management_module`, `resource_management_module`.
- Recursos: `gravitational_crystal`, `temporal_alloy`, `event_horizon_fragment`, `neural_data_fragment`, `abyssal_mineral`.
- Não registrar duplicatas do T6, combustível, sistemas de energia, controlador planetário ou estruturas existentes. Avaliar IDs estáveis, tags compartilhadas, receitas e localização antes de publicar.

## 13. Roadmap de execução na Alpha

Os números são marcos da expansão, não tags oficiais nem compromisso de calendário. Executar apenas após autorização; uma etapa por vez, com regressão e aprovação antes da próxima.

| Marco | Entrega | Gate de aceite |
|---|---|---|
| EH-0 — Audit | Auditoria de branch, T6, APIs, saves, baseline de testes e performance | Plano técnico e dependências confirmados |
| EH-1 — Navigation | Rota de Eventide, elegibilidade T6, estado de voo e retorno; dimensão de teste mínima | Ida/volta e recuperação sem duplicação |
| EH-2 — Cinematic | Cutscene e transição dimensional | Cliente, servidor, reconexão e efeitos reduzidos |
| EH-3 — Ocean World | Dimensão completa, terreno, céu, pouso, sobrevivência | Geração, oxigênio e retorno testados |
| EH-4 — Tidal Waves | Ciclo, render, aviso, dano, empurrão e abrigo | 180 s a 20 TPS; blocos intactos; multiplayer sincronizado |
| EH-5 — Recovery | Cinco estruturas, scanner e progresso individual | Duas contas recuperam todas as peças sem exclusão ou duplicação |
| EH-6 — A.R.I.S. | Montagem na Terra, identidade única, entidade, estação, modos e recuperação | Um por jogador, persistência, energia e GUI |
| EH-7 — First Modules | Agricultura, combustível, otimização de cargo, tarefas e personalidade inicial | Operações reais, economia correta, permissões e sem loops |
| EH-8 — Administration | Gestão industrial, energética, estoques e missões | Integrações nativas testadas, falhas tratadas |
| EH-9 — Endgame | Recursos de Eventide, mineração automatizada e tiers restantes | Progressão completa sem dependências circulares |
| EH-10 — Hardening | Balanceamento, acessibilidade, localização, migração, QA e documentação | Regressão completa e aprovação do responsável |

Em EH-1 a dimensão mínima é somente infraestrutura de teste, não substitui a geração final EH-3. Não liberar uma rota pública sem pouso/retorno seguros. Se um marco apresentar riscos não resolvidos, corrigir ou manter atrás de flag experimental desativada por padrão; não declarar estável.

## 14. Plano de testes e Definition of Done

### 14.1 Matriz mínima de regressão

| Área | Casos obrigatórios |
|---|---|
| Build | Toolchain real, compilação e recursos/registries válidos, suíte preexistente integral |
| Viagem | T1–T5 recusados; T6 válido; reserva insuficiente; ida/volta; reconexão/reinício em fases; passageiros; nenhuma duplicação |
| Render | Cutscene pulada/reduzida; falha de efeito; diferentes distâncias; servidor sem classes cliente |
| Mundo | Seeds variadas; chunks antigos/novos; pouso; estruturas alcançáveis; oxigênio; retorno sem missão |
| Ondas | 3.600 ticks; abrigo/exposição; dois jogadores próximos e distantes; mudança de dimensão; reinício; impacto único; comparação de blocos antes/depois |
| Missão | Cinco peças distintas; duplicata recusada; perda e recuperação; cooperação; inventário cheio; montagem só na Terra |
| Identidade | Segunda montagem negada; entidades/terminal concorrentes; morte; chunk unload; recuperação; relog; duas contas com unidades distintas |
| Tarefas | Sem energia, sem insumo, saída cheia, alvo removido, sem permissão, cancelamento, retomada, reserva e transferência atômica |
| Combustível | Todos os tiers; módulo desativado; limite mínimo; arredondamento; dois robôs não acumulam; reinício; reembolso correto |
| Mineração | Desbloqueio; custo; saída cheia; entrega única; persistência; sem carregamento de chunks remotos |
| Compatibilidade | Receitas, energia, rotas e missões existentes; saves antigos; JEI opcional; EN/PT-BR |
| Performance | Baseline vs. nova build, 1/2/5/10 jogadores quando viável, ondas e robôs ativos, chunks descarregados, logs de MSPT/TPS, memória e entidades |

Automatizar invariantes e lógica com testes unitários/GameTests conforme infraestrutura real; testar render, GUI, áudio e experiência manualmente. Em servidor dedicado, usar contas distintas e testar concorrência, desconexão, crash simulado em mundo descartável e recuperação. Não usar números de GameTests de releases anteriores como evidência de aprovação desta expansão.

### 14.2 Checklist de entrega por marco

- [ ] Escopo autorizado e requisitos mapeados.
- [ ] Implementação preserva IDs, funcionalidades e saves anteriores.
- [ ] Testes novos executados e regressão integral registrada.
- [ ] Cliente e servidor dedicado validados quando aplicável.
- [ ] Casos de falha, reconexão, reinício e concorrência cobertos.
- [ ] Nenhum exploit conhecido de duplicação ou acesso indevido permanece sem documentação/bloqueio.
- [ ] Medidas de desempenho e limites verificados.
- [ ] Texturas/modelos/sons originais, permissões e localização revisados.
- [ ] Changelog em inglês, documentação e instruções de teste atualizados.
- [ ] Backup, migração e rollback testados em cópias.
- [ ] Responsável revisou e autorizou avanço.

## 15. Riscos e decisões ainda abertas

| Risco / decisão | Mitigação |
|---|---|
| T6 já existente ou removido na revisão | Auditar branch; reutilizar ou criar apenas conforme necessidade |
| Ondas visuais caras / dano divergente | Protótipo EH-4, LOD, snapshot, frente matemática e validação de colisão |
| Expedição impossível devido a oxigênio/ondas | Pouso e abrigos seguros, scanner, retorno independente e testes em sobrevivência |
| Um robô por jogador e entidade duplicada | Registro global autoritativo, transições atômicas, recuperação e testes de concorrência |
| Duplicação de peças/cargas/energia | Tokens, reservas, IDs de operação, persistência e transações |
| Automação excessiva ou impossível de usar | Limites de slots, energia, tiers, permissões e interface diagnóstica |
| Descontos desbalanceados | Tetos experimentais de 10–50%, custo mínimo e sem stacking |
| Compatibilidade de saves | Migração explícita, backups, sem alterações destrutivas |
| Propriedade intelectual e publicação | Identidade e assets próprios; revisar licenças e políticas de distribuição vigentes |

Permanecem abertas para decisão durante cada marco: receitas/custos exatos, requisito do T6, duração final de cutscene, algoritmo espacial das ondas, regras geométricas de abrigo, oxigênio e gravidade, raio e custo de tarefas, tier de desbloqueio de cada módulo, recuperação da unidade, rendimento de mineração, integração opcional com outros mods e versão final do toolchain. Nenhuma delas deve substituir as decisões [APROVADO] sem consentimento do responsável.

## 16. Referências internas e estado da especificação

- Decisões do responsável e discussão de design de Eventide/A.R.I.S. nesta conversa, consolidadas na seção 1.1.
- Repositório histórico informado: https://github.com/Bumbo883/Astralindustries
- Release de referência atualizado para o T6: https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.24
- Revisão do Anel de Acreção: https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.25
- Link de sessão Codex fornecido anteriormente: https://chatgpt.com/s/cx_6b132262f5ac819181fcbb8bd775b8a5 (conteúdo não verificado; não utilizado como fonte técnica).

Este documento não resulta de inspeção da branch atual e não confirma que classes, APIs, IDs, recursos ou testes propostos já existam. Não foi executada compilação ou alteração do mod. A auditoria técnica do marco EH-0 deve resolver essas lacunas.

**Diretriz final: executar a expansão integral durante a Alpha, seguindo os marcos e autorizações do responsável. Não adiar Eventide, A.R.I.S. MK IV–V ou seus módulos para a Beta. A transição para Beta depende dos gates do roadmap mestre.**

## 17. Integrações com o pacote Road to Beta (revisão 2.0)

- **Astral Sky:** reutilizar catálogo celeste, referencial do observador e renderer do buraco negro em Eventide e na cutscene. Usar assets próprios; fallback gráfico não altera viagem ou ondas. O buraco negro natural e a megaestrutura construída são camadas distintas. Validar a relação astronômica e narrativa entre o anel existente e a anomalia antes de registrar novo corpo.
- **Descoberta:** investigar o uso do Interferômetro de Horizonte existente para detectar a anomalia após a progressão de Próxima b e energia escura. Reutilizar dados e cartas; não tornar observação rara ou evento aleatório um bloqueio obrigatório. O requisito exato de acesso permanece [VALIDAR].
- **Logística:** as missões remotas e filas de cargo básicas funcionam antes do robô. A.R.I.S. usa as mesmas rotas, reservas, permissões e custos; não duplica a infraestrutura nem ignora capacidade física. Eventide segue desbloqueio específico após recuperação das cinco peças.
- **Estações e habitats:** a AI Control Station pode integrar módulos de estações e instalações planetárias; a montagem inicial continua exclusiva da Terra. Não conceder proteção contra ondas sem satisfazer os critérios de abrigo da seção 5.
- **Energia e balanceamento:** tratar todos os números de protótipo da IA como candidatos sujeitos ao rebalanceamento global. Não somar descontos a ponto de eliminar combustível; conservar custo mínimo e definir regra central para combinação de bônus.
- **Eventos:** A.R.I.S. pode informar eventos astronômicos quando dados válidos estiverem disponíveis. Ondas de Eventide permanecem regulares e independentes de eventos opcionais. Diálogos não criam requisitos de progressão.
- **Ordem:** auditoria EH-0, infraestrutura logística/científica e render do buraco negro validados antes dos marcos que dependem deles. Concluir EH-1 a EH-10 na Alpha; não substituir a missão por fabricação convencional nem disponibilizar MK I–III antes de Eventide. Os marcos EH são locais ao documento e não números de release.

*Industrialize. Automate. Explore. Transcend.*


## Alpha 37 implementation record (2026-12-29)

EH0–EH9 were implemented and approved for the Alpha37 expansion; the approved runtime behavior supersedes provisional values in this historical specification. See [release notes](../release/alpha.37/RELEASE_NOTES.md) for tested scope, exact features, numerical values and explicit limitations. EH10 and remaining roadmap acceptance are not claimed complete.
