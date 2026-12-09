# Astral Industries — Alpha 25 Technical Audit & Foundation Hardening

> Rev. 1.0 | 2026-12-06 | Planejamento de correções pré-expansões, fase Alpha.
> Baseline: `astral_industries-0.9.0-alpha.25.jar`, Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25.
> SHA-256: `701d50dfc1e648a9cacd58987c2b81979314de629698432e058960a0ee8d54be`.
> Complementa `ALPHA_MASTER_ROADMAP.md` (A00–A03, A06, A10) e `INDUSTRIAL_EXPANSION_DESIGN.md`. A expansão planetária é especificada em `PLANETARY_EXPLORATION_OVERHAUL.md`.

## 0. Contrato de execução e economia de tokens

- [REQUISITO] Seguir `AGENTS.md` e `CODEX_TOKEN_ECONOMY.md`: modo ECONÔMICO por padrão, ler apenas seções do submarco autorizado, dependências, invariantes e critérios de aceite. Não reler todos os documentos a cada sessão.
- Conferir HEAD, alterações locais, `IMPLEMENTATION_STATUS.md` e buscar símbolos/arquivos relevantes com `rg` ou equivalente. Inspecionar contratos e chamadas completos quando necessários. Não imprimir código, logs, recursos binários, histórico ou diffs integrais sem necessidade.
- Usar modo COMPLETO para segurança, transações, migração, mudanças de arquitetura ou falhas difíceis; retornar ao econômico depois. Economia de contexto não autoriza reduzir testes, análises ou qualidade.
- Manter um único status curto (HEAD, subetapa, arquivos, decisões, testes reais, migração e próximo passo), logs completos em arquivos, resumo com caminhos. Evitar duplicar relatórios em vários documentos.
- Este documento aprova a direção de trabalho e o planejamento, não execução indiscriminada. Concluir revisões em andamento; executar um submarco autorizado de cada vez. Não publicar, criar tag ou modificar mundos reais sem autorização.
- [REQUISITO VISUAL] Novos assets e reformulações estão autorizados para elaboração no escopo aprovado. Antes de consolidar novos modelos/texturas/estruturas/interfaces, apresentar prévias identificadas em lote ao responsável e obter aprovação explícita. Não presumir que aprovar uma mecânica equivale a aprovar a arte final. Ver fluxo visual PE §8. Correções invisíveis não precisam de aprovação artística.

## 1. Evidências e limites do diagnóstico

A auditoria anterior do JAR foi estática (recursos, JSON, bytecode), não uma campanha em sobrevivência nem benchmark de servidor. A versão pode divergir da HEAD. O Codex deve verificar cada achado no código atual antes de editar; marcar `confirmado`, `corrigido`, `não reproduzido` ou `risco a medir`. Não reproduzir correções já presentes.

Baseline da auditoria anterior: 167 classes compiladas, 102 receitas, 12 dimensões, 328 PNGs, 599 JSONs, 53 advancements e 503 chaves por idioma. Avaliação qualitativa 8,3/10, não métrica de qualidade objetiva. Preservar a API transacional de energia, SavedData de missões, validações server-side, receitas JSON, limites de buscas, migrações do anel, cap compartilhado e localização EN-US/PT-BR.

Evidências rechecadas neste planejamento no JAR: hash acima; existência de `EnergyRoutes`, `MachineEntity`, `IndustrialConfig`, `DysonArray`, `BlackHoleArray`, `HabitatPressure`, `StationModule`, `RocketAssemblyRecipe`, `PlanetSpecies`, `PlanetFaunaEntity`, `SurveySiteFeature`; tags de ferramentas e biomas (PE §2–3). Os números de comportamento abaixo vêm da auditoria anterior e precisam ser revalidados na HEAD. Releases de referência: [Alpha 24](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.24) e [Alpha 25](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.25).

## 2. Priorização e gates

| ID | Prioridade | Trabalho | Gate |
|---|---|---|---|
| TA-00 | P0 | Confirmar baseline, terminar revisões, backup e regressão inicial | Inventário dos achados e plano por subetapa |
| TA-01 | P0 | Requisitos de ferramentas planetárias (PE §3) | Diamante/netherite validados em sobrevivência e automação, sem bloqueios |
| TA-02 | P0 | Medir redes e corrigir escalabilidade/conservação | Perfis comparáveis e testes de transferência |
| TA-03 | P0 | Rebalancear energia, combustíveis, máquinas e receitas | Ledger completo e campanha sem gargalos artificiais |
| TA-04 | P1 | Configurações, tags e dados editáveis | Defaults, validação, reload e integrações verificadas |
| TA-05 | P1 | Propriedade de megaestruturas, justiça e migração | Modos global/pessoal/equipe, isolamento, cap e saves |
| TA-06 | P1 | Filas de carga e mineração genérica | Entrega única, retomada e integração A02 |
| TA-07 | P1 | Estações, docas e habitats | A03: migração e permissões |
| TA-08 | P2 | Revisão visual, metadados, guias e consistência | Arte aprovada, localização e documentação |
| TA-09 | P0 | Testes de integração e estresse | Regressão de cada entrega; bateria completa em A10 |

P0 = bloqueia início/aceite dos sistemas dependentes; P1 = alta; P2 = melhoria. Não significa que todos os TA devam terminar antes de qualquer outro marco: TA-06 integra A02, TA-07 integra A03, visuais de megaestruturas integram A04/A06. Conservar IDs A00–A10 do roadmap. TA-01/02/03/04/05 são a fundação de A00/A01; TA-08/09 são transversais. PE-00 pode começar como auditoria, mas sua geração nova vem após a base industrial/logística e antes de Eventide. Não inventar numeração de releases.

## 3. TA-00/01 — Baseline, segurança e mineração

- Reproduzir build e testes existentes na HEAD; registrar Java/NeoForge, config, seed, hardware e perfis. Inventariar registries, saves, rotas T1–T6, receitas, automação, energia e níveis de ferramenta.
- [REQUISITO] Corrigir coleta de minérios planetários: mínimo diamante, netherite para destinos endgame segundo matriz PE §3. O cristal de Próxima já está na tag de diamante; diversos minérios exclusivos estão na de ferro. A mineração precisa ser efetivamente bloqueada quanto a drops, não apenas lenta. A mudança não é global nos minérios vanilla do Overworld.
- Fonte única de regras de ferramenta: PE §3. Implementar como um submarco compartilhado, sem duplicar validações. Auditar tags, loot, drops especiais, ferramentas de outros mods, mineração por drones, explosões e rotas alternativas. Testar equivalência e preparar ferramentas/módulos antes da viagem, sem dependência circular.
- Verificar migração em mundos existentes, sem recriar dimensões nem apagar blocos antigos. Manter receitas/IDs e comunicar mudança de dificuldade.

## 4. TA-02 — Rede de energia e desempenho

Achado anterior: `EnergyRoutes` e `MachineEntity` realizam busca em cabos, com limite de 128, potencialmente repetida por emissor a cada tick. É risco de escala, não queda de TPS comprovada. Limite de transferência automática por emissor identificado: 1.000 FE/t.

1. Instrumentar buscas, tamanho de rede, alocações e tempo de tick antes de mudar a arquitetura.
2. Se o perfil justificar, implementar topologia em cache ou serviço de rede compartilhado; invalidar por inserção/remoção, mudança de face/config, load/unload de chunk e mudança de capability. Não conservar referências inválidas de block entities.
3. Preservar transações: transferência confirmada retira exatamente o que o destino aceitou; aborta sem perda. Proteger contra recirculação artificial, duplicação, overflow e consumo simultâneo do mesmo saldo.
4. Distribuição justa entre destinos ativos (ex.: round-robin com cursor persistente quando necessário), respeitando prioridades configuradas e limites; não beneficiar permanentemente a primeira posição do iterador.
5. Limitar trabalho por tick, evitar chunk loaders implícitos, varreduras globais e pacotes excessivos. Separar computação de topologia de transferências de fato.
6. Medir 100/500/1.000 máquinas, redes lineares e ramificadas, ciclos, conexão/desconexão, atravessar fronteiras de chunk e máquinas de outros mods com capability compatível.

Aceite: conservação de FE demonstrada, cap aplicado, justiça sob carga, nenhuma carga involuntária de chunks, sem regressão em redes pequenas. Comparar MSPT, alocações e picos com baseline equivalente; não prometer TPS fixo independente do hardware.

## 5. TA-03 — Rebalanceamento energético e industrial

Baseline identificado na auditoria anterior (confirmar na HEAD): gerador 80 FE/t e 128.000 FE/carvão; prensa 40 FE/t e 4.000 FE/operação; bateria MK I 1.000.000 FE; bateria escura 8.000.000 FE; receptor orbital 64 FE/t; Dyson completo 192 FE/t, receptor 256 FE/t; sintetizador de antimatéria 128 FE/t. Três geradores a carvão somam 240 FE/t: comparação de potência bruta, não de custo contínuo ou requisitos tecnológicos.

- Elaborar ledger de geração, consumo, capacidade, throughput de cabos/máquinas, tempo por operação, custo material/combustível e tempo de retorno do investimento. Incluir usos reais no endgame e perfil de modpack. Medir campanha T1–T6 sem comandos.
- Aprovar valores finais antes de aplicar mudanças extensas. Escala de propostas anteriores (carvão 80, líquido 320, nuclear 2k, orbital 8k, fusão 32k, Dyson 128k, escura 1M FE/t) é apenas hipótese de design, não configuração aprovada. Não criar reatores extras apenas para preencher a tabela; respeitar escopo e arquitetura de A01/A06.
- Dyson deve oferecer benefício proporcional ao investimento, sem invalidar as máquinas iniciais nem desbloquear energia ilimitada por exploit. Rever limites de transferência, representação numérica e compatibilidade FE; caso o cap de integração seja menor, documentar adaptadores e saturação segura.
- Antimatéria sintetizada armazena/consome energia; não permitir ciclo de síntese e aniquilação com ganho líquido gratuito. Energia escura atual é cadeia de fabricação/armazenamento: receptor consome FE para produzir células. Preservar utilidade e avaliar novos usos/geração ficcional distinta, mediante aprovação de balanceamento.
- Prensa: receita manual identificada 2 aço → 2 placas, prensa 1 → 1 com custo elétrico. Proposta: manual 2 → 1, prensa 1 → 1, prensa avançada 1 → 2 se existir/aprovada. Avaliar impacto em T1, receitas antigas e automação. A produção industrial deve compensar via rendimento, velocidade ou automação, sem obrigar grind.
- Combustível convencional/criogênico, eficiência de máquinas e descontos de A.R.I.S. precisam compartilhar regras. Nenhum desconto cumulativo deve zerar custos, gerar combustível ou tornar reserva de retorno inadequada.

Aceite: tabela antes/depois com justificativa, campanha completa e custos coerentes, nenhuma receita/ciclo produzindo recursos/energia sem custo previsto, compatibilidade de valores antigos e feedback da equipe de testes.

## 6. TA-04 — Personalização e integração de modpacks

Auditoria anterior: `IndustrialConfig` apresenta três parâmetros (`generatorFePerTick`, `pressFePerTick`, `transferFePerTick`). Há constantes em classes Java, inclusive montagem de foguetes em `RocketAssemblyRecipe`. O JAR examinado não contém tags comuns `c` de materiais industriais.

- Priorizar configurações server-side de energia, armazenagem, taxa e custos de missão, mineração, combustível, limites de rede, megaestruturas, eventos, A.R.I.S. e perigos. Client-side para efeitos gráficos. Usar validação de faixa, defaults e política clara de reload/restart; não aceitar valores que violem invariantes.
- Manter receitas em dados editáveis; avaliar serializer/data pack para montagem de foguetes preservando IDs, JEI e receitas publicadas. Tags comuns `c` verificadas contra convenções da versão instalada, sem declarar equivalência incorreta de materiais (ex.: aço aeroespacial não é necessariamente aço comum).
- Respeitar datapacks, KubeJS, AllTheOres e APIs NeoForge compatíveis quando instalados; nenhuma dependência obrigatória nova. Testar instância limpa e modpack representativo. Expor limites e permissões de automação sem bypass de proteção territorial.
- Configuração não deve contradizer requisitos aprovados, como não destruir blocos pelas ondas ou permitir múltiplos A.R.I.S. por jogador. A regra de ferramentas mantém os mínimos definidos, salvo futura decisão explícita do responsável.

Aceite: defaults reproduzíveis, valores inválidos rejeitados, documentação de cada opção, recipes/tags carregando corretamente e nenhuma regressão de IDs.

## 7. TA-05 — Megaestruturas e multiplayer

Achado: `DysonArray` e `BlackHoleArray` usam dados globais no mundo principal; `BlackHoleArray.claimWork()` pode favorecer a ordem de solicitação por tick. É um risco de justiça, não um exploit comprovado. Alpha 25: 1–50 duplas de coletor+estabilizador, cap de 1–50 FE/t compartilhado, 60.000 FE por célula; 100 despachos e 2.800 unidades criogênicas para 50 duplas aos custos 24+32, sem descontos. Preservar cap agregado.

- Propor escopos configuráveis Global (default legado), Personal e Team. Definir autoridade, identidade estável, permissões, cooperação, equipes sem mod externo obrigatório e regras de mudança de grupo. Não duplicar ativos ao dividir/mesclar equipes. Se migração automática for ambígua, exigir estratégia aprovada e manter backup.
- Associar receptores, entregas, progresso e comissionamento a seu projeto. Distribuição justa e auditável entre receptores aptos; impedir multiplicação de cap por receptores, reinicialização, dimensão ou desconexão.
- Salvar remessas em trânsito e fração de processamento em migrações. Não atribuir automaticamente projeto global a todos os jogadores individualmente.
- Integrar A06 e Astral Sky: renderizar o progresso da estrutura correspondente ao observador/permissão, não uma representação falsa global. Dados server-side são autoridade; cliente apenas representa.

Aceite: 2+ jogadores/equipes, 2/5/10 receptores, concorrência, migração de instalações e remessas antigas, restart no meio do ciclo; cap, justiça, permissões e conservação comprovados.

## 8. TA-06 — Logística e mineração genérica

Achado: drone lunar de 20 FE/t, 48.000 FE de buffer, 100 ticks/2.000 FE por operação; busca em raio pequeno no chunk e busca periódica possivelmente antes de checar energia. Confirmar na HEAD. Reaproveitar motor de missões e não desenvolver classes duplicadas para todos os destinos.

- Verificar energia, saída, permissões, módulo e elegibilidade do recurso antes de buscas. Limitar orçamento de busca, cache e frequência; sem varrer chunks remotos.
- Diferenciar mineração local (blocos reais, ferramentas/tiers e proteção territorial) e missão remota abstrata (recompensa por dados, sem carregar chunks, custo/tempo/cap). Ambas respeitam PE §3, desbloqueio e capacidade de equipamento equivalente.
- Filas de lançamento, reservas de combustível e carga, lotes de entregas Dyson/anel, rotas permanentes e estoques mínimos. Estado persistente, ID idempotente, sem perda silenciosa em saída cheia ou restart. Sem A.R.I.S. obrigatório para automação básica; IA futura usa o mesmo serviço.
- Testar 10/50/100 drones e missões concorrentes; impedir duplo processamento ou manipulação de custo, propriedade e inventário. Integrar A02 e A06.

## 9. TA-07 — Estações e habitats

Achados da auditoria anterior: classes `OrbitalStation`, `PlanetaryStations`, `StationModule`, `StationModuleKitItem`, `HabitatPressure`; três módulos iniciais (armazenagem, combustível, laboratório), posições fixas de alguns equipamentos, incluindo receptor orbital. Pressurização limitada a 147 células de ar, raio horizontal 4/vertical 2.

Evoluir o sistema existente no A03: ID estável de estação/doca, registro de posição e dono, múltiplas instalações, módulos livres, volume pressurizado delimitado com cache e limites, invalidação em abertura/fechamento e chunk unload. Não recalcular habitats inteiros por jogador a cada tick. Validar oxigênio, gravidade, pressão, permissões e retorno seguro. Migrar coordenadas legadas sem apagar estruturas. Integrar logística, pesquisa, agricultura e IA sem criar sistemas paralelos.

## 10. TA-08 — Visual, metadados e documentação

- Padronizar interfaces, indicadores, resoluções, estados ativo/repouso, efeitos de propulsão e acessibilidade. A textura `horizon.png` foi identificada com 1264×960 e ~1,39 MB descompactada; medir orçamento de memória e renderização, sem reduzir qualidade apenas por tamanho isolado.
- [REQUISITO] Toda nova arte definitiva de mob, estrutura, dungeon, item, equipamento, máquina, GUI, céu ou megaestrutura deve passar pelo gate visual de PE §8. Produção de conceitos, modelos e testes locais permitida no marco autorizado; aprovação final registrada antes de considerar o asset pronto para release.
- Atualizar descrição desatualizada de `neoforge.mods.toml`, guias, JEI, localizações EN-US/PT-BR e changelog EN. Não anunciar funcionalidade apenas planejada. Revisar procedência/licença de todos os assets.

## 11. TA-09 — Matriz de testes e saída

| Cenário | Cobertura proposta |
|---|---|
| Build e GameTests | Suite existente + testes focados em cada alteração; regressão integral antes de release |
| Energia | Redes de 100/500/1.000 máquinas, justiça, transações e overflow |
| Carga/mineração | 10/50/100 missões e drones, restart, destino cheio, proteção e tier |
| Multiplayer | 2/10/20 jogadores ou carga simulada claramente identificada; donos e equipes |
| Megaestruturas | 2/5/10 receptores, cap agregado e migração |
| Saves | Cópias de versões Alpha anteriores, upgrade e rollback a partir de backup |
| Longa duração | Sessão de 24 h como meta de teste antes da Beta; medir MSPT/TPS, memória e chunks |
| Sobrevivência | Terra → T6 → Próxima b; Eventide/A.R.I.S. após seus marcos; sem comandos ou fixtures ocultas |

Registrar hardware, JVM, seed, configurações, número de entidades e ambiente para comparação. Distinguir execução real, simulação, revisão estática e teste não executado. Não declarar sucesso sem evidência. Definir critérios quantitativos de desempenho antes do teste com o responsável, evitando garantias universais.

## 12. Aceite final e integração com o roadmap

A00/A01 encerram com baseline, correção de ferramentas e fundação industrial verificadas; A02/A03/A06 incorporam seus subgates correspondentes. O `PLANETARY_EXPLORATION_OVERHAUL.md` define expansão dos planetas e é dependência adicional antes de A07/A08. A10 exige todos os gates e aprovação visual, campanha completa, migração, cliente/servidor e compatibilidade. Eventide e A.R.I.S. completos permanecem na Alpha conforme decisão anterior. Não alterar a missão original nem antecipar obtenção do robô.

Próximo passo: relatório compacto de TA-00/TA-01 na HEAD e autorização para o próximo submarco. Este arquivo não altera código, configurações ou saves e não registra testes novos executados no Minecraft.
