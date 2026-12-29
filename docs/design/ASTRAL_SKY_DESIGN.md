# Astral Industries — Astral Sky

> Dynamic Celestial Rendering | Rev. 1.0 | 2026-12-06 | Expansão da Alpha.
> Coordenação: `ALPHA_MASTER_ROADMAP.md` (A04–A06, A09–A10).

## 0. Instruções de trabalho e modo econômico

Aplicar `CODEX_TOKEN_ECONOMY.md` (modo econômico padrão): consultar esta seção, o marco autorizado, suas dependências e testes, sem reler toda a documentação a cada tarefa. Expandir contexto para alterações compartilhadas, segurança ou migrações. Modo completo por solicitação. Concluir revisões atuais; implementar apenas após autorização por marco. Não duplicar mapa estelar, controlador planetário, Interferômetro de Horizonte ou sistemas de viagem. Nenhuma dependência gráfica obrigatória nova. Preservar código e saves publicados. Os parâmetros de renderização são propostas até prototipagem.

## 1. Visão e requisitos

Criar céu noturno e espacial próprio, inspirado conceitualmente no Stellar View e sua integração com Ad Astra, com identidade original e corpo celeste observável a partir de cada dimensão. Da superfície de Marte, o jogador deve conseguir identificar a Terra quando acima do horizonte e em condições de visibilidade. A Lua vê a Terra; Europa vê Júpiter; Titã vê Saturno; Tritão vê Netuno; Próxima b tem perspectiva extrassolar; Eventide vê o buraco negro. O sistema conecta visual, astronomia, viagens, megaestruturas e eventos. Implementar antes da cutscene de Eventide; reutilizar componentes para esta expansão.

- Céu personalizado no Overworld e dimensões planetárias/orbitais, com opção de desativação independente no Overworld e fallback vanilla/existente.
- Posições coerentes entre observadores, fases, movimento, rotação e luminosidade simplificados. Não exigir exatidão astrofísica; escala visual estilizada documentada. Não alterar tempo real, iluminação de gameplay ou física só por efeitos gráficos.
- Buraco negro, disco de acreção e megaprojetos visíveis conforme localização e progresso. Observação distante estilizada no Overworld, conspícua em Eventide; não apresentar isso como astrofísica real.
- Catálogo compartilhado entre mapa, céu, telescópios e descobertas. Corpos não visitáveis podem existir visualmente sem criar dimensões novas.
- Renderização predominantemente cliente, sem entidades físicas celestes, geração de chunks, shaderpack obrigatório ou dependência de Stellar View.
- Assets originais/licenciados; não copiar texturas, código, cenas ou áudio de Ad Astra, Stellar View ou Interestelar. EN-US/PT-BR; opções de acessibilidade.

## 2. AS-01/03 — Catálogo e modelo orbital

### 2.1 Dados candidatos

Um corpo possui ID estável, nome traduzível, tipo (estrela/planeta/lua/buraco negro), sistema, corpo pai, raio visual, período/raio/inclinação/fase orbital, rotação, iluminação/cor, atmosfera, anéis, recursos de renderização e destino existente opcional. Dimensão/estação tem referencial observador, orientação e perfil atmosférico. Metadados de pesquisa, viagem e recursos devem referenciar registries/serviços reais, não copiar custos que possam ficar obsoletos. IDs são candidatos; auditar namespace e loaders reais.

Dados parametrizáveis por recursos/configuração ou mecanismo existente; validação de IDs ausentes, ciclos de parentagem, valores inválidos, texturas ausentes e sincronização de versão. Dados de gameplay server-side; preferências visuais client-side. Usar defaults compatíveis para clientes/servidores com catálogo atualizado.

### 2.2 Coordenadas e tempo

Modelo inicial de órbitas circulares/inclinadas, extensível a elípticas se necessário. Calcular posição em relação ao pai a partir de época comum e tick autoritativo persistido; posição absoluta = soma de posições da hierarquia. Direção aparente = vetor corpo menos observador, normalizado no referencial local; tamanho angular aproximado a partir de raio/distância, com escala artística e limites configuráveis. Transformar para céu local usando orientação e rotação; ocultar abaixo do horizonte conforme perfil. Iluminação/fase a partir de estrela e observador, anéis com orientação consistente. Interpolação visual entre estados sincronizados; não depender de relógio local de cada cliente. Não alterar órbita por `/time set` de forma incoerente: definir política única com mundo/tempo existente e documentar relação dia visual/época orbital.

Reutilizar cache de posição por tick/snapshot, cálculos sem alocações excessivas; precisão adequada para grandes distâncias (coordenadas relativas e unidades normalizadas/double quando necessário). Não enviar posições de todas as estrelas a cada frame. Catálogo estático + época + mudanças de progresso/eventos; sincronizar em join, troca dimensional e atualização relevante. Estações com observador definido pelo corpo orbitado, não coordenadas de blocos em escala real.

**Aceitação AS-01/03:** IDs válidos, parentagem sem ciclos, Terra vista de Marte em fixture de posição visível, direção coerente de perspectivas distintas, fases/movimento consistentes, relog/restart/tempo e dois clientes sincronizados; sem entidades/chunks extras.

## 3. AS-02/04/05 — Céus por dimensão

| Observador | Perfil visual |
|---|---|
| Terra / Overworld | Via Láctea, constelações, Sol e Lua sem duplicação, planetas visíveis à noite; respeitar clima e amanhecer |
| Lua | Terra em destaque, fundo estrelado mesmo durante iluminação local quando adequado |
| Marte | Atmosfera avermelhada, Terra reconhecível, Fobos/Deimos |
| Europa | Júpiter dominante e céu frio |
| Titã | Saturno com anéis e atenuação por atmosfera alaranjada |
| Tritão | Netuno em destaque, Sol distante |
| Próxima b | Próxima Centauri, fundo extrassolar próprio |
| Eventide | Buraco negro dominante, disco de acreção, horizonte oceânico |
| Estações orbitais | Espaço panorâmico, corpo orbitado e megaestruturas quando visíveis |

Implementar camadas: fundo estelar/Via Láctea, corpos iluminados, anéis, fenômenos, megaestruturas, horizonte/atmosfera e integração com sol/lua existentes. Diferenciar opacidade, cor e brilho por dimensão e clima; não mostrar todos os planetas em todos os momentos. Sol/lua existentes são substituídos ou compostos sem dupla imagem. Constelações e identificação opcional por mira/telescópio; não poluir HUD permanentemente. Tamanhos estilizados respeitam coerência e legibilidade. Suportar terceira pessoa, FOV variável, horizonte, neblina, chuva, interior e diferentes distâncias de renderização. Não deixar céu personalizado aparecer através de paredes. Se efeitos indisponíveis, usar céu seguro já existente.

**Aceitação AS-02/04/05:** screenshots reais de dia/noite e clima no Overworld e de cada destino publicado, Terra reconhecível em Marte, corpos pais corretos, ausência de duplicação do Sol/Lua, troca de dimensão sem vazamento de estados gráficos, opção Overworld off e fallback sem crash. Testar servidor dedicado sem classes de cliente.

## 4. AS-06 — Buraco negro e integração Eventide

Corpo celeste especial: horizonte escuro, disco de acreção animado, rotação, brilho, representação de lente gravitacional simplificada ou avançada opcional, tamanhos aparentes por observador. No Overworld, pequeno objeto distante estilizado com observação ampliada; em Eventide, grande presença visual e iluminação ambiental aparente. Não simular relatividade nem mudar tick rate. Distinguir buraco negro natural e Anel de Acreção artificial; relação astronômica/narrativa com anomalia de Eventide deve ser auditada e aprovada. Não duplicar megaestrutura existente.

Reutilizar renderer/assets na cutscene EH-2; estado de voo continua server-authoritative. Renderização/efeitos desabilitados não impedem a travessia, retorno ou missão. Manter efeitos reduzidos, skip visual, flashes/tremor ajustáveis e alternativa simples sem shader avançado. Não usar cenas ou trilha de Interestelar.

**Aceitação AS-06:** representação reconhecível em observação distante e próxima, fallback estático, troca de perfil e reutilização na cutscene; não alterar custo/tempo de voo, nenhuma falha gráfica prende jogador.

## 5. AS-07 — Megaestruturas visíveis

O Projeto Dyson aparece progressivamente conforme coletores, segmentos e setores efetivamente instalados. O Anel de Acreção exibe pares/órbitas conforme entrega, estabilização e comissionamento. Dados vêm dos sistemas de megaprojetos atuais, com snapshots compactos (ID, versão, progresso por setor/órbita, estados ativos). Atualizar ao chegar carga/comissionar, login, troca de observador e resync; interpolar apresentação, não inventar construção. Manter distinção de cargas em trânsito e peças instaladas. Renderizar no mapa estelar, observatórios e céu orbital apropriado; visibilidade e LOD dependem da distância. Se projeto for compartilhado por mundo/equipe, mostrar escopo correto segundo o servidor, sem vazamento de informação privada.

Usar geometria agrupada, texturas e instancing/batching se API real suportar; nenhuma entidade para cada satélite, nenhum bloco físico obrigatório. Não duplicar lógica de geração FE ou alterar capacidade por quantidade de objetos visuais. O visual pode agrupar milhares de componentes, mas o estado de gameplay permanece exato.

**Aceitação AS-07:** zero/parcial/completo, carga pendente não aparece como instalada, atualização após entrega e restart, valores de UI correspondem ao servidor, dois jogadores com visibilidade autorizada coerente, sem custo de simulação por satélite. Ver A06 em `INDUSTRIAL_EXPANSION_DESIGN.md`.

## 6. AS-08 — Telescópios, observatórios e ciência

| Equipamento candidato | Função |
|---|---|
| Optical Telescope | Ampliação e identificação de planetas, luas e estrelas |
| Radio Observatory | Sinais, cometas, destroços e dados de pesquisa |
| Orbital Observatory | Observação e descoberta de sistemas distantes |
| Gravitational Observatory | Anomalias e buracos negros; preferir ampliar Interferômetro de Horizonte existente |

Interface de observação: corpo selecionado, tipo/sistema, atmosfera, tier de foguete, recursos conhecidos, estado de exploração, dados coletáveis e requisitos. Dados dependem do mapa estelar e conhecimento real do jogador; não revelar destinos secretos automaticamente. Zoom, retículo e identificação acessíveis, controles traduzidos. Seleção por direção/catálogo, validação server-side para desbloqueios/recompensas, sem depender da resolução ou qualidade gráfica. Pesquisa descrita em `INDUSTRIAL_EXPANSION_DESIGN.md` §5. Descoberta da anomalia de Eventide sem A.R.I.S. e sem exigir evento aleatório raro.

**Aceitação AS-08:** identificação de corpo visível, registro legítimo de dados, tentativa de desbloqueio inválida recusada, progressão e cartas existentes preservadas, efeitos desligados não impedem ciência/viagem. Testar contexto de dia/noite e observadores distintos.

## 7. AS-09 - Eventos celestes (escopo Alpha38 aprovado)

O recorte aprovado em 29/12/2026 compreende eclipse solar, eclipse lunar e chuva de meteoros cosméticos no Overworld. O calendário persistente segue o relógio existente no servidor; previsão no observatório informa o próximo evento ou tempo restante. A opção visual pode ser desativada no cliente. Eclipse solar conserva o disco circular antes, durante e depois da cobertura; lunar tem tonalidade acobreada; meteoros são rastros móveis. Nenhuma alteração de tempo, dano, economia, geração/iluminação de gameplay ou progressão. Os céus planetários e ciclo de ondas Eventide são independentes.

Cometas, auroras/tempestades solares, alinhamentos, anomalias e atividade de buracos negros, oportunidades científicas adicionais e alertas A.R.I.S. para esses eventos ampliados ficam fora deste lançamento, sujeitos a decisões futuras.

**Aceitação Alpha38:** três eventos visíveis em Minecraft, sincronização autoritativa, previsão e restauração, opção visual desligada e reabertura de save QA comprovadas. Simultaneidade dedicada multi-cliente e comparação de desempenho permanecem como validações de maturação.
## 8. AS-10 — Renderização, compatibilidade e desempenho

### 8.1 Arquitetura candidata

Auditar APIs do NeoForge efetivamente instalado. Investigar `CustomSkyboxRenderer`, `RegisterCustomEnvironmentEffectRendererEvent`, `ExtractLevelRenderStateEvent`, `RenderLevelStageEvent.AfterSky` e resource packs como candidatos citados na discussão; nomes/assinaturas não são garantia de disponibilidade. Confirmar no código/Javadoc da versão real antes de usar. Preferir integração pública e evitar mixins invasivos ou substituição global de pipelines; fallback compatível quando conflito. Separar inicialização cliente, estado imutável de render e serviço server-side de gameplay. Liberar buffers/texturas e restaurar estado gráfico em troca de mundo, reload e shutdown. Não criar chamadas de rede/render por entidade ou frame.

### 8.2 Perfis gráficos

| Opção | Low | Medium | High | Ultra |
|---|---|---|---|---|
| Planetas e anéis | Sim | Sim | Sim | Sim |
| Estrelas / Via Láctea | Simples | Detalhado | Avançado | Avançado |
| Disco de acreção | Estático | Animado | Detalhado | Avançado |
| Lente gravitacional | Não | Não | Simplificada | Avançada |
| Megaestruturas | Simples | Média | Detalhada | Detalhada |
| Partículas | Mínimas | Moderadas | Altas | Altas |

Perfis configuráveis por cliente, overrides para brilho, movimento, flashes, partículas, Via Láctea e céu Overworld, opção de desligar renderer. Definir perfil padrão após benchmark. Opções visuais jamais dão vantagem/desvantagem em requisitos de gameplay; alertas textuais/sonoros acessíveis, seleção de alvo independente do efeito. LOD, frustum/culling quando aplicável, cache, batching, limites de textura/partículas. Não recalcular catálogo inteiro por frame. Qualidade Ultra opcional, não requisito de entrega de visual básico.

### 8.3 Matriz de testes

- Vanilla NeoForge, JEI opcional, Sodium/Iris/shaders quando disponíveis e compatíveis com versão real; outros renderizadores/sky packs quando relevantes. Sem promessa de suporte universal. Documentar conflitos, precedência e fallback; não exigir desinstalação sem diagnóstico.
- Medir FPS/frame time (p50/p95), uso VRAM/memória, MSPT/TPS e tráfego com mesmo hardware, resolução, seed, câmera, mods, configurações e cena; baseline renderer desligado vs. perfis. Medir em Overworld, estação com megaprojeto e Eventide com onda/cutscene quando disponível. Fixar metas depois do baseline e aprovação.
- Reload de recursos, troca de dimensão, relog, pausa, alteração de FOV, clima, múltiplos jogadores, servidor sem dependências cliente; catálogo inválido e texturas ausentes. Nenhum crash, vazamento persistente, estado gráfico corrompido, entidades ou chunks adicionais causados pelo céu.
- Capturas reais por dimensão; não usar referências conceituais como evidência. Executar regressão e documentar resultados, limitações e configurações.

## 9. Ordem e critérios de conclusão

| Marco | Entrega | Coordenação |
|---|---|---|
| AS-01 | Catálogo e dados | A04 |
| AS-02 | Céu noturno do Overworld | A04 |
| AS-03 | Posições orbitais | A04 |
| AS-04 | Céus planetários | A04 |
| AS-05 | Céus orbitais | A04 |
| AS-06 | Buraco negro reutilizável | A04/A07 |
| AS-07 | Megaprojetos visíveis | A06 |
| AS-08 | Observatórios e descoberta | A05 (pode preceder AS-07) |
| AS-09 | Eventos astronômicos | A09 |
| AS-10 | Desempenho, fallback e compatibilidade | Contínuo, gate A10 |

Não bloquear a Alpha por efeito avançado de lente se um fallback convincente e requisitos essenciais estiverem aprovados. Todos os céus, identificação relativa, megaestruturas, ciência/eventos e compatibilidade básica devem estar validados antes da Beta. Eventide segue `EVENT_HORIZON_EXPANSION_DESIGN.md`; nenhuma mudança na missão de cinco peças. Números de marcos não são tags de release.

Referências de conceito: Stellar View / addon de Ad Astra citado pelo responsável, discussão de 06/12/2026 e releases [24](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.24), [25](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.25). Não foram verificados o código HEAD, assinaturas das APIs nem compatibilidade prática nesta especificação. Prototipar e auditar antes de implementar.
