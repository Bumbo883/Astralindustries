# Astral Industries — Planetary Exploration Overhaul

> Rev. 1.0 | 2026-12-06 | Fase Alpha, antes da Beta.
> Escopo: Lua, Marte, Europa, Titã, Tritão, Próxima b; integração posterior com Eventide.
> Referência: `astral_industries-0.9.0-alpha.25.jar` e decisões de design da discussão de exploração planetária.
> Complementa `ALPHA_MASTER_ROADMAP.md`, `ALPHA25_TECHNICAL_AUDIT.md`, `INDUSTRIAL_EXPANSION_DESIGN.md`, `ASTRAL_SKY_DESIGN.md` e `EVENT_HORIZON_EXPANSION_DESIGN.md`.

## 0. Instruções ao Codex e economia de tokens

- Modo ECONÔMICO padrão conforme `CODEX_TOKEN_ECONOMY.md`. Ler AGENTS.md, HEAD/status, `IMPLEMENTATION_STATUS.md` e somente o submarco autorizado + §§1, 3, 8, 10–12 aplicáveis; ler a ficha do planeta alvo e contratos dependentes. Não carregar todas as fichas, todos os assets ou todos os arquivos em cada sessão.
- Consultar a implementação real por buscas direcionadas. Não duplicar classes, registries, missões, assets ou regras já presentes. Modo COMPLETO obrigatório quando a mudança envolver migração, segurança, worldgen, integração transversal ou diagnóstico difícil. Não economizar em testes obrigatórios, análise de risco ou qualidade.
- Relatórios compactos com caminhos, testes e pendências; logs completos em arquivo. Apresentar prévias visuais em lotes pequenos relevantes ao planeta atual, não repetir todas as imagens a cada mensagem. Atualizar apenas um registro de continuidade.
- Trabalhar um planeta/vertical slice por vez, com aprovação por etapa e por arte definitiva. Não iniciar a próxima etapa ou publicar release sem autorização. Novas artes originais estão autorizadas para elaboração e prototipagem no escopo; a incorporação definitiva depende do gate de aprovação visual (§8).

## 1. Requisitos e filosofia

[APROVADO] Ampliar a profundidade da exploração: mais regiões, minérios com finalidade, estruturas, dungeons, equipamentos, perigos e 1–2 espécies novas por planeta. Proposta-base de duas novas espécies para cada um dos seis destinos existentes (12 novas; cinco atuais preservadas). Eventide mantém suas regras originais; fauna opcional posterior não aprovada para missão inicial.

[APROVADO] Aumentar o nível mínimo para mineração de minérios planetários para DIAMANTE; nos planetas avançados/endgame, progressão para NETHERITE. A matriz §3 é recomendação de distribuição concreta sujeita à verificação da progressão, sem reduzir o piso de diamante. Aumentar a dificuldade pela preparação, equipamento, profundidade e variedade de desafios, não apenas reduzindo a frequência de minérios.

[APROVADO] Novos modelos, texturas, animações, estruturas e dungeons com identidade própria, apresentados ao responsável para aprovação final antes de consolidar/publicar. Nenhum asset copiado de mods, jogos ou filmes; manter independência do Astral Industries.

[PROPOSTA] Quatro biomas por destino existente como meta, 24 conceitos de estruturas (quatro por destino), 12 recursos minerais/químicos novos selecionados e 12 mobs novos. Quantidade é meta de escopo, não obrigação de adicionar itens inúteis. Cada recurso deve ter aplicação, alternativa de obtenção quando necessário e demanda posterior. Validar conceito e receitas antes de implementar.

Loop: descobrir pelo Astral Sky/observatórios → explorar com scanner/Rover → recuperar amostras e dados → industrializar → automatizar rotas → retornar quando houver novos objetivos. Preservar caminho principal T1–T6 e recursos legados. Conteúdo opcional agrega recompensas, não impede arbitrariamente a viagem seguinte. Não tornar combate ou loot raro obrigatório para desbloqueio essencial.

## 2. Baseline real da Alpha 25

| Destino | Bioma de superfície | Recursos configurados (inclui vanilla) | Fauna natural configurada |
|---|---|---|---|
| Lua | moon | ferro lunar, cristal lunar, gelo lunar | lunar_alien |
| Marte | mars | hematita, cristal marciano, cobre | basalt_grazer |
| Europa | europa | sais de Europa, gelo azul | icebreaker |
| Titã | titan | composto de Titã, ferro, cobre | amber_floater |
| Tritão | triton | cristal de Tritão, quartzo | ice_warden |
| Próxima b | proxima_b | cristal de Próxima, ametista | nenhuma |

Rechecado nos JSONs `data/astral_industries/worldgen/biome/` e `worldgen/configured_feature/` do JAR. Europa ice pode existir como terreno, não é terceiro minério contabilizado. São seis biomas de superfície e 15 entradas de recurso, não 15 minérios exclusivos. `survey_site` aparece nos biomas Lua–Tritão, não Próxima b. Auditoria anterior encontrou dois templates lunares NBT (posto/cúpula), loot lunar e cavernas compartilhadas em vários planetas; confirmar na HEAD. A presença de uma entrada JSON não prova gameplay funcional.

Configuração anterior dos recursos principais (tentativas por chunk, tamanho de veio, faixa Y): Lua 3/4/12–56; Marte 9/6/16–50; Europa 8/6/20–50; Titã 9/6/28–57; Tritão 8/6/24–51; Próxima 4/5/18–44. Revalidar placed/configured features e distribuição real; tentativas não equivalem a rendimento garantido. Não assumir que novos biomas precisam da mesma faixa vertical.

## 3. PE-01 — Revisão obrigatória de ferramentas e dificuldade de mineração

### 3.1 Evidência de baseline

No JAR enviado, `data/minecraft/tags/block/needs_iron_tool.json` lista `lunar_iron_ore`, `lunar_crystal_ore`, `lunar_ice_ore`, `martian_crystal_ore`, `europa_salt_ore`, `titan_compound_ore`, `triton_crystal_ore` e `asterite_ore`, além de máquinas. `needs_diamond_tool.json` lista `proxima_crystal_ore`. `martian_hematite_ore` não está nessas duas tags; verificar propriedades e loot. Portanto, não afirmar que todos os recursos são coletáveis com ferro nem que todos já estão corretos. Asterita deve ser classificada pelo local real de obtenção. Preservar os requisitos das máquinas não relacionados à mineração.

### 3.2 Matriz proposta de tiers mínimos

| Destino | Ferramenta mínima para minérios/depósitos sólidos planetários | Preparação |
|---|---|---|
| Lua (T1) | Diamante | Obter na Terra antes de lançar |
| Marte (T2) | Diamante | Ferramenta existente e reserva |
| Europa (T3) | Diamante | Equipamento térmico e exploração aquática quando aplicável |
| Titã (T4) | Diamante | Preparação química/criogênica; recursos líquidos usam bomba apropriada |
| Tritão (T5) | Netherite | Obter antes de sair da Terra/estação, sem exigir minério de Tritão para fabricar a primeira ferramenta |
| Próxima b (T6) | Netherite | Mesma exigência, traje reforçado e acesso T6 |
| Eventide | Netherite | Integração após aprovação da rota; sem alterar coleta das cinco peças |

[REQUISITO] Ferro, pedra, madeira, ouro ou ferramenta abaixo do nível não podem coletar os minérios/depósitos sólidos abrangidos. A ferramenta correta ou superior/equivalente compatível pode obter drops. Quebrar um minério sem drop com ferramenta errada segue comportamento vanilla, salvo decisão posterior. Não é obrigatório tornar a quebra impossível. A matriz T5+ netherite é decisão de design proposta neste documento a confirmar no TA-01, permitida pela solicitação do responsável; não rebaixar nenhum destino para ferro.

### 3.3 Implementação e compatibilidade

- Inventariar TODOS os minérios planetários existentes e novos, blocos secundários e loot, ferramentas corretas e obtenção alternativa (hematita, asterita, gelo mineral etc.). Verificar os mecanismos efetivos de tool tier/incorrect-for-tool da versão real de Minecraft/NeoForge; não presumir que existe uma tag vanilla `needs_netherite_tool`. Diamante e netherite podem compartilhar capacidade de mineração vanilla; criar restrição específica verificável quando necessário. Não basta mudar uma tag ou aumentar hardness.
- Usar tags/contratos de ferramenta compatíveis, validação server-side de colheita/drop para casos que exigirem diferenciação; permitir ferramentas modded de capacidade equivalente/superior por critérios documentados, não somente ID de picareta vanilla. Evitar conflito com `Silk Touch`, Fortune, loot de estruturas, mineração por área e outros mods.
- Minérios vanilla gerados nos planetas (ferro/cobre/quartzo) também precisam ser auditados. Preferir variantes planetárias compatíveis com drops/tags comuns, ou regra de contexto dimensional segura para minérios já gerados. Não alterar globalmente as tags vanilla e não endurecer minério normal do Overworld/Nether. Gelo de terreno, rochas de construção, blocos decorativos, líquidos e máquinas não entram automaticamente nessa regra; depósitos sólidos de recurso entram. Diferenciar ametista decorativa de depósito mineral explorável.
- Preservar IDs existentes, aplicar a regra também aos blocos antigos em saves; se houver variantes novas, documentar migração e compatibilidade, sem conversão global destrutiva de chunks. Controlar explosões, coleta com pistão/queda, quebra de área, loot especial e mineração automática: não criar bypass trivial do requisito. Comandos criativos/admin são exceção explícita, não parte da campanha.
- Drones locais exigem módulo de mineração equivalente ao tier do minério e respeitam proteção territorial. Mineração remota usa capacidade do módulo, desbloqueio e custo de missão, não uma picareta fictícia; não entregar recurso de tier ainda bloqueado. Materiais para o primeiro módulo devem estar disponíveis antes do destino. Compartilhar regra com A02/TA-06.
- Informar no guia/tooltip/JEI/mapa de preparação qual nível é necessário, principalmente antes de lançar T5. Não criar jogador preso sem recurso de retorno. Revisar recipes e advancements, sem usar minérios do planeta como pré-requisito da ferramenta que os coleta. Obter netherite pelo Nether é aceitável e não exige outro mod.
- Ajustar hardness, distribuição e tempo de extração como parâmetros experimentais após os gates de coleta. Não adicionar minutos artificiais de mineração a cada bloco.

### 3.4 Testes obrigatórios

Para cada minério/depósito e tier em sobrevivência: ferramenta vazia/errada, madeira, pedra, ouro, ferro, diamante, netherite, ferramenta modded compatível quando disponível; resultado de quebra, drop, Fortune e Silk Touch corretos. Para T5/T6/Eventide, provar que diamante falha em coletar e netherite funciona. Testar dimensões, blocos antigos e novos, explosão, mineração automatizada, perda/restart e ausência de alteração da mineração vanilla fora do escopo. Testar progressão com equipamentos obtidos antes de cada viagem, sem comandos. Registrar tabela de esperado/observado e divergências. TA-01 e PE-01 são o mesmo gate de mineração, não duas implementações.

## 4. PE-02/03 — Worldgen, recursos e dungeons comuns

- Biomas regionais com identidade de relevo, materiais, céu, perigos e fauna. Usar o mecanismo de geração compatível com a versão, preservando IDs das dimensões e biomas legados. Novos recursos/estruturas em chunks novos por padrão; verificar transições, altura, caves, estruturas em água e distância do primeiro pouso. Não regenerar áreas existentes automaticamente. Testar múltiplas seeds e pousos/retornos.
- Recursos comuns (indústria inicial), especializados (biomas/profundidades) e exóticos (regiões raras, dados/estruturas). A raridade deve criar exploração dirigida, não grind. Todos os materiais propostos precisam de receitas e demanda recorrente documentada. Prospectores e satélites informam locais aproximados sem varredura/carga excessiva de chunks.
- Estruturas de quatro categorias: comuns (postos/destroços), incomuns (laboratórios/observatórios), raras (complexos), especiais (dungeons/minibosses). Distribuição conceitual 55/28/13/4% dos encontros, não chance por chunk; calibrar spacing/separation, tamanho, terrenos válidos e desempenho com seeds. Configurar frequência e loot por dados.
- Dungeons modulares, com salas e variações próprias do destino, iluminação, sinais de abandono, passagens e desafios tecnológicos: restaurar FE, abrir portas por dados/cartões, reparar sistemas, enfrentar/desativar segurança, recuperar pesquisa. Permitir caminhos alternativos razoáveis, não blindar tudo nem tornar um puzzle obrigatório para progresso. Reutilizar templates NBT/jigsaw quando adequado; não copiar a mesma dungeon com outra cor.
- Loot previsível para componentes essenciais; dados/blueprints raros opcionais. Estrutura única em conceito pode ter múltiplas instâncias ou recompensas por jogador/equipe; não tornar servidor impossível após o primeiro loot. Proteções e transações anti-duplicação, sem reaparecimento abusivo.
- Evitar que a rota seguinte dependa de uma dungeon raríssima ou spawn específico; manter alternativas atuais para mundos com estruturas desativadas. A missão de Eventide conserva as cinco peças e regras próprias, sem substituição.

## 5. Catálogo de planetas — fichas de implementação e artes

Os nomes e conceitos a seguir são propostas de conteúdo discutidas e aprovadas como direção geral. Receitas, geometria, spawn, raridade, comportamento detalhado, loot e arte final precisam de validação. Não implementar todos os itens de todos os planetas numa única build. Para cada ficha: primeiro worldgen/recursos, depois estrutura vertical slice, mobs, loot, equipamentos e integração; testar antes de seguir.

### PE-04 — Lua / The First Frontier (T1)

- Identidade: primeira fronteira, baixa dificuldade relativa. Biomas: crateras, planícies lunares, montanhas, polos congelados. Perigo: micrometeoritos ocasionais sem destruição de bases por padrão; cobertura e avisos.
- Recursos atuais: ferro, cristal e gelo lunar. Novos: ilmenita (ligas aeroespaciais) e Hélio-3 (captura/refino e aplicação em futura fusão ou cadeia aprovada). Manter receitas de T1/T2 e dados lunares. Diamante mínimo para depósitos sólidos.
- Estruturas: Abandoned Lunar Colony (habitação e suprimentos); Lunar Mining Complex (mineração subterrânea); Crashed Exploration Vessel (salvamento); Lunar Research Bunker (dungeon inicial, energia/portas/dados). Preservar posto e cúpula existentes.
- Fauna existente: Lunar Alien; aprimorar arte/comportamento com aprovação. Novos: Regolith Crawler, neutro camuflado nas rochas, defesa ao ser provocado, fragmento de carapaça; Lunar Sentinel, robô de segurança de instalações, componentes eletrônicos. Limitar spawn de guardas a áreas pertinentes; sem perseguição interminável.
- Conexão: primeiros registros da expedição desaparecida, introdução a prospecção, estruturas e refino de materiais. Scanner ou mapa facilita objetivo obrigatório.

### PE-05 — Marte / The Red Wasteland (T2)

- Identidade: exploração terrestre e uso de Rover. Biomas: desertos vermelhos, cânions, regiões vulcânicas, cavernas cristalinas. Perigo: tempestades de poeira com redução de visibilidade e proteção, sem destruição permanente.
- Recursos atuais: hematita, cristal marciano, cobre. Novos: titânio (ligas/estrutura) e sílica de alta pureza (eletrônica). Diamante mínimo; revisar hematita e cobre gerado em Marte.
- Estruturas: Martian Research Facility; Underground Industrial Colony; Canyon Observatory; Ancient Excavation Site (dungeon profunda, escavações e câmaras). Não repetir layouts lunares.
- Fauna existente: Basalt Grazer, passivo, possível indicador geológico e amostras térmicas. Novos: Dune Burrower, emboscador subterrâneo em areia, membrana antiabrasão; Crimson Stalker, predador territorial em cânions/cavernas, carapaça resistente. Comportamento subterrâneo sem quebrar blocos indiscriminadamente.
- Conexão: eletrônica avançada, prospecção, base industrial, módulos de Rover e demanda recorrente por componentes.

### PE-06 — Europa / Beneath the Ice (T3)

- Identidade: superfície gelada e exploração vertical/aquática. Biomas: planícies congeladas, fissuras glaciais, oceanos subterrâneos, fontes hidrotermais. Perigos: frio extremo, pressão subaquática. Validar geração de camadas de gelo, água e fundo oceânico, acessos naturais sinalizados e zonas seguras de pouso.
- Recursos atuais: sais de Europa, gelo azul, gelo de terreno próprio. Novos: criolita e cristais criogênicos para refrigeração, componentes/combustíveis. Diamante mínimo para depósitos, não indiscriminadamente para gelo decorativo.
- Estruturas: Cryogenic Research Station; Ice Mining Facility; Submerged Observatory; Frozen Laboratory (dungeon parcialmente inundada, compartimentos congelados e energia). Testar colocação subaquática e loot acessível.
- Fauna existente: Icebreaker, hostil. Novos: Cryolume, passivo bioluminescente aquático, amostra luminosa coletável sem matar; Abyssal Hunter, predador de águas profundas, membrana resistente à pressão. Modelos/animações de natação próprios e spawn em fluido válido.
- Conexão: módulo de traje subaquático, oxigênio e proteção disponíveis antes dos desafios; Europa prepara o jogador para Eventide sem antecipar sua missão. Preservar sais/gelo utilizados na cadeia criogênica existente.

### PE-07 — Titã / The Hydrocarbon World (T4)

- Identidade: paisagens químicas, atmosfera alaranjada. Biomas: dunas orgânicas, lagos de hidrocarbonetos, montanhas congeladas, planícies químicas. Perigos: neblina e atmosfera tóxica com proteção específica.
- Recursos atuais: composto de Titã, ferro, cobre. Novos: metano líquido e depósitos de compostos orgânicos. Usos em combustível/polímeros; criar alternativa industrial ao petróleo terrestre, não torná-lo inútil. Diamante para minérios sólidos; metano exige bombeamento e armazenamento compatíveis, sem fonte infinita não intencional.
- Estruturas: Hydrocarbon Refinery; Chemical Processing Plant; Atmospheric Research Tower; Abandoned Fuel Depot (dungeon subterrânea com tanques/controle de segurança). Revisar interação de fluidos, fogo e explosão de forma segura e configurável; sem catástrofe aleatória.
- Fauna existente: Amber Floater, passivo. Novos: Methane Crawler, anfíbio territorial próximo aos lagos, membrana química; Vapor Wraith, predador aéreo da neblina, compostos para filtros. Anfíbios/voadores com pathfinding limitado, evitar sufocamento e spawn inválido.
- Conexão: produção de propelente, tubulação e logística automatizada; revisão do custo de extração/produção em TA-03.

### PE-08 — Tritão / The Frozen Frontier (T5)

- Identidade: fronteira do Sistema Solar e criogenia extrema. Biomas: desertos de nitrogênio, cânions congelados, gêiseres, cavernas cristalinas. Perigos: gêiseres com aviso/áreas evitáveis, frio extremo.
- Recursos atuais: cristal de Tritão, quartzo. Novos: nitrogênio congelado e depósitos supercondutores para criogenia, antimatéria e engenharia estelar. Netherite mínima proposta para depósitos sólidos; permitir preparação na Terra antes do primeiro voo T5. Preservar acesso ao cristal para síntese e T6.
- Estruturas: Deep Space Relay; Frozen Particle Laboratory; Cryogenic Vault; Triton Research Complex (dungeon avançada). Dados de partículas e comunicação de longa distância.
- Fauna existente: Ice Warden, hostil. Novos: Crystal Skitter, pequeno neutro próximo de depósitos, indicador de minério; Frost Colossus, encontro raro de grande porte/miniboss opcional, componentes criogênicos. Limitar dano a blocos, área de combate e spawns; recompensa não obrigatória para T6.
- Conexão: componentes de supercondutividade, antimatéria e Dyson; manter utilidade industrial depois da viagem interestelar.

### PE-09 — Próxima b / Beyond the Solar System (T6)

- Prioridade de conteúdo muito alta: destino de alto custo com pouca exploração atual. Biomas: florestas cristalinas, desertos de pedra-negra, regiões de anomalias, cavernas luminosas. Perigos: radiação estelar e anomalias localizadas com equipamentos de proteção obtidos antes.
- Recursos atuais: cristal de Próxima e ametista. Novos: Xenoalloy Ore e Resonant Crystal, materiais exóticos para estabilização, energia escura e pesquisa gravitacional. Netherite mínima proposta; cristal já exige diamante no baseline, subir a exigência sem quebrar o retorno. T6 já existe; reutilizar.
- Estruturas: Interstellar Research Outpost; Ancient Monolith; Xenotechnology Laboratory; Gravitational Research Vault (dungeon endgame, segurança e anomalias). Introduzir sinais científicos de Eventide, sem desbloquear a viagem antes de requisitos próprios.
- Fauna atual: nenhuma configurada no bioma. Novos: Prismatic Grazer, passivo cristalino que fornece pequenos fragmentos sem farm infinito; Void Guardian, hostil guardião de estruturas com componentes exóticos. Não exigir loot raro para a rota principal; oferecer fonte alternativa de componentes essenciais.
- Conexão: recompensas proporcionais ao esforço de Dyson/antimatéria/T6, rota econômica e industrial posterior com Eventide e A.R.I.S. Não deixar destino descartável após obter o primeiro cristal.

### PE-EH — Eventide (integração A07/A08, não antecipar a missão)

- Preservar integralmente `EVENT_HORIZON_EXPANSION_DESIGN.md`: cutscene, planeta oceânico, ondas a cada 3 min, dano/empurrão sem destruir blocos, cinco peças, montagem na Terra, um A.R.I.S. por jogador, MK I–V e mineração pós-missão durante Alpha.
- Complementos: plataformas científicas, destroços, cavernas profundas e depósitos gravitacionais (tier netherite para minérios sólidos), dados/recursos pós-missão. Não adicionar biomas ou instalações que eliminem o isolamento ou a pressão das ondas.
- Horizon Ray (passiva luminosa) e Eventide Leviathan (encontro abissal raríssimo) são apenas ideias opcionais FUTURAS, não autorização para alterar a regra de ausência inicial de fauna. Apresentar proposta separada ao responsável; manter as regiões da missão sem fauna adicional salvo revisão expressa.

## 6. PE-10 — Comportamentos, ecologia e balanceamento de mobs

- Preservar as cinco espécies e IDs existentes. Aproveitar `PlanetSpecies` e `PlanetFaunaEntity` quando a arquitetura servir; separar comportamentos aquático, voador, emboscador, neutro e guardião quando necessário. Não duplicar classes para simples mudança de textura.
- Definir ficha por espécie: bioma, habitat, altura, grupo, spawn weight/cap, hitbox, atributos, locomoção, ataque/defesa, comportamento social, loot e alternativa não letal quando adequada. Valores experimentais; ajustar após testes de sobrevivência, não escalar apenas HP por planeta.
- Mobs não devem sufocar, afundar, spawnar em blocos inválidos, invadir abrigos arbitrariamente, destruir construções ou fazer pathfinding ilimitado. Limitar buscas e atualizações, respeitar dificuldades e proteções, controlar farms e drops. Modelos/hitbox/animação coerentes, feedback visual e sonoro dos ataques.
- Não colocar todos os novos mobs como hostis. Diferenciar encontros, utilidade e comportamento. Chefes/minibosses são opcionais. Não introduzir armas/combate como foco principal nem loot obrigatório aleatório.

## 7. PE-11 — Equipamentos, recompensas e tempo de exploração

Equipamentos propostos: Advanced Planetary Scanner (recursos/estruturas/anomalias), Orbital Mapping Satellite (evoluir reconhecimento existente), Rover Modules (carga, autonomia, oxigênio, luz, prospecção), Portable Habitat (abrigo pressurizado, limites definidos), Biological Analyzer (amostras/fauna), Seismic Scanner (cavernas/depósitos/estruturas soterradas). Reutilizar serviços de scanner, mapa, pesquisa e habitats em A02/A03/A05; não criar sete sistemas de detecção redundantes.

Recompensas opcionais: Fuel Efficiency Chip, Advanced Rover Module, Reinforced Suit Module, Extended Oxygen Tank, Gravitational Sensor, Industrial Blueprint, Mining Optimization Chip e Neural Data Fragment. Cada efeito tem custo, cap, compatibilidade e condição de desbloqueio. Descontos somados nunca zeram combustível nem eliminam reserva de retorno. Dados de IA podem ser recuperados antes de Eventide, mas não habilitam A.R.I.S. antes das cinco peças. Loot raro oferece atalho/recompensa, não a única via de progresso; alternativas por pesquisa/crafting previsível.

Metas experimentais de conteúdo significativo incluindo atividades opcionais: Lua 2–4h, Marte 3–6h, Europa 4–8h, Titã 4–8h, Tritão 5–10h, Próxima b 6–12h, Eventide 6–12h (total 30–60h, não duração garantida). Caminho crítico pode ser mais curto. Medir sessões reais e distinguir tempo de navegação, mineração, dungeon, pesquisa e espera. Não forçar essas horas via baixa chance de drop, deslocamento vazio ou timers.

## 8. Gate de aprovação das novas artes (obrigatório e explícito)

**A elaboração de novas artes originais está aprovada no escopo da expansão. A aprovação do conteúdo/ideia não dispensa aprovação do resultado visual pelo responsável.** Aplicar também aos assets da auditoria técnica e outros módulos Road to Beta quando houver novos visuais.

1. Por planeta/vertical slice, preparar briefing curto: identidade, paleta, silhuetas, resolução, estilo industrial/futurista, integração com mundo existente e referências de inspiração sem cópia.
2. Apresentar prévias de cada mob novo (modelo frente/lado/3/4, textura, escala ao lado do jogador, estados e animações principais) e cada espécie existente remodelada. Mostrar diferenças de silhueta e função, não recolorir o mesmo modelo.
3. Apresentar prévias de estruturas/dungeons (exterior, interior, salas, layout e escala, estado normal/abandonado), minérios/itens/blocos (inventário e mundo), equipamentos, partículas, sons/GUI quando aplicável. Capturas reais em Minecraft após protótipo são preferidas; rotular imagens conceituais e placeholders, não apresentá-los como implementados.
4. Entregar lote pequeno com IDs e versões dos assets, caminho dos arquivos e capturas comparativas. O responsável marca aprovado ou solicita ajustes. Aprovação pode ser em lote; registrar qual versão/asset foi aprovado em `IMPLEMENTATION_STATUS.md` ou índice visual curto referenciado por ele. Não pedir nova aprovação para asset idêntico já aceito.
5. Após aprovação, consolidar arte, testar iluminação, animação, clipping, colisão, LOD, resolução, escala, localização e desempenho. Alterações visuais materiais após aceite retornam ao gate. Nenhum placeholder ou arte rejeitada entra em release público sem autorização específica.
6. Enquanto houver revisão artística pendente, o Codex pode usar placeholders explicitamente locais para testes de mecânica dentro do mesmo marco autorizado; não declarar a entrega visual finalizada. Não iniciar próximo marco automaticamente para contornar aprovação.
7. Assets próprios ou devidamente licenciados; registrar origem/licença, não copiar TARS, Interestelar, Stellar View, Ad Astra ou outros mods. Respeitar regras da plataforma de distribuição e transparência de uso de IA aplicáveis, verificadas antes de publicação. Não confundir aprovação interna com aprovação de moderação externa.

Economia de tokens no gate: apresentar somente artes novas/alteradas, uma folha de contato ou conjunto pequeno de screenshots por família, caminhos e decisões curtas; não repetir assets aprovados nem enviar PNGs/base64 como texto. Nunca deixar de mostrar uma arte nova apenas para reduzir consumo de contexto.

## 9. PE-12 — Integrações com o restante do mod

- Astral Sky (A04): céus próprios, corpos celestes e perigos visuais coerentes com biomas. Mapa/observatório A05 compartilha catálogo de destinos e pontos de interesse. Não criar segundo relógio ou catálogo orbital.
- Logística A02: depósitos identificados viram oportunidades de mineração e rotas; recursos antigos e novos têm demanda posterior. Drones/missões respeitam tier, custo, permissões e progresso. Sem chunk loaders implícitos.
- A03: bases, pressão, oxigênio, agricultura, docas e Rover; preservar pontos de retorno. A06: Dyson e anel utilizam dados e materiais já existentes; expansão da exploração não reverte progressão atual.
- A07/A08: concluir PE nos seis destinos antes da missão de Eventide. A.R.I.S. só após cinco peças; integra prospecção, gestão e rotas, não substitui exploração legítima. A09 usa perigos e eventos sem duplicar mecânicas de ondas ou calendário.

## 10. PE-13 — Testes, migração e desempenho

- Geração: múltiplas seeds, biomas e minérios em alturas válidas, estruturas acessíveis sem sobreposição problemática, pouso/retorno em terreno não carregado e fronteiras de chunks antigos. Avaliar distâncias e variedade real. Usar testes automáticos onde viável e exploração em cliente para validar visual.
- Mineração: cumprir integralmente §3.4; compatibilidade de ferramentas e mods, sem bypass ou regressão vanilla. Equipamentos/tier visíveis antes de lançamento.
- Mobs: spawn/ausência por bioma, dificuldade, IA e navegação, dano/drops, água/voo/solo, reinicialização, cap, performance. Estruturas: loot, portas, energia, alternativas, destruição razoável e progressão multiplayer.
- Dados: manter IDs, saves e registries; sem apagar/regerar dimensões. Testar backups, migração e rollback em cópias. Recursos novos geralmente aparecem em chunks novos; orientar jogadores que já exploraram planetas. Não tornar mundo antigo incapaz de progredir.
- Testar progressão em sobrevivência por destino e integral, com materiais obtidos legitimamente, e servidor dedicado; JEI opcional e integração com datapacks. Medir MSPT/TPS, memória, custo de worldgen, entidades, render e rede; nenhum número de FPS/TPS sem ambiente e método. Não declarar teste que não foi executado.
- Aceite visual de cada novo asset conforme §8. Changelog inglês e localização PT-BR/EN-US. Preservar independência, sem dependência obrigatória de outros mods.

## 11. Ordem de implementação — Road to Beta

| Submarco | Entrega | Pré-requisito |
|---|---|---|
| PE-00 | Inventário de geração, fauna, loot, ferramentas e saves | TA-00 / A00 |
| PE-01 | Ferramentas diamante/netherite, contratos e testes | TA-01 / A00–A01 (executar cedo) |
| PE-02 | Base de biomas e recursos, compatibilidade | A01; TA-04 |
| PE-03 | Templates, dungeons e loot compartilhado | PE-02; pesquisa/logística conforme necessário |
| PE-04 | Lua completa, vertical slice e arte aprovada | PE-03 |
| PE-05 | Marte completo | PE-04 validado |
| PE-06 | Europa, oceano subterrâneo | PE-05 validado |
| PE-07 | Titã, lagos e cadeia química | PE-06 validado |
| PE-08 | Tritão, gêiseres e miniboss opcional | PE-07 validado |
| PE-09 | Próxima b, estruturas e pesquisa gravitacional | PE-08 validado |
| PE-10 | Revisão transversal de fauna e comportamento | Mobs introduzidos por planeta; não duplicar |
| PE-11 | Equipamentos, recompensas e progressão | Introdução incremental conforme fichas |
| PE-12 | Integrações com Sky/ciência/logística/megaestruturas | A02–A06 conforme dependência; antes de A07 |
| PE-13 | Regressão, balanceamento, arte, multiplayer | Todos os PE essenciais |

Incluir PE como novo bloco entre A06 e A07 no roadmap mestre, sem renumerar A00–A10. PE-00/01 antecipados em A00/A01; protótipos de geração podem ser autorizados antes se isolados. PE-10/11 são consolidações transversais, não motivo para adiar mobs/loot de cada planeta. Se dependência mudar na HEAD, justificar, atualizar o roteiro com autorização e preservar gates. Próxima b tem maior déficit atual, mas a ordem de progressão Lua→T6 facilita testar a campanha e evitar bloqueios. Eventide/A.R.I.S. completos permanecem na Alpha.

## 12. Checklist de aceite e decisões pendentes

- [ ] Todos os minérios planetários abrangidos têm tier mínimo testado; diamante como piso; netherite T5+ conforme matriz validada, sem mudanças vanilla globais.
- [ ] Cada destino possui diversidade regional, estruturas e atividades exclusivas com utilidade industrial recorrente.
- [ ] Cada destino existente recebeu 1–2 espécies novas (meta: duas), existentes preservadas, com comportamento e arte aprovados.
- [ ] Oceanos de Europa, lagos de Titã e exploração de Próxima b oferecem desafios e equipamentos adequados, sem bloqueio de retorno.
- [ ] Dungeons, recompensas e dados são previsíveis para progresso crítico e seguros em multiplayer.
- [ ] Nenhuma arte nova definitiva sem aprovação registrada; assets de origem/licença verificadas.
- [ ] Worldgen, compatibilidade de saves, performance, regressão e campanha em sobrevivência validados.
- [ ] Integração com A02–A06 e preparação de A07/A08, sem antecipar o A.R.I.S. ou alterar a missão de Eventide.

Pendências para decisão por marco: valores de raridade/custos/drops, modelo final de cada mob e estrutura, número exato de biomas/recursos, método técnico de enforcement de netherite, parâmetros de perigos, alternativas de recursos e distribuição de tempo. Todas exigem validação na HEAD; a aprovação de conceitos não significa aprovação automática de parâmetros ou arte. Nenhuma nova implementação ou teste de Minecraft foi realizado ao redigir esta especificação.
