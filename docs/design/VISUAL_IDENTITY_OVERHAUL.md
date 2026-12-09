# Astral Industries — Visual Identity & Graphics Overhaul

> Design specification | Rev. 1.0 | 2026-12-06 | Alpha, antes da Beta.
> Coordenação: `ALPHA_MASTER_ROADMAP.md`. Bloco VO-00–VO-14 entre A09 e A10, sem renumerar os marcos existentes.
> Plataforma de referência: Minecraft 26.1.2 / NeoForge 26.1.2.130 / Java 25. Confirmar HEAD e toolchain.
> Status: direção aprovada para planejamento; implementação e aprovação de cada lote visual dependem do proprietário.

## 0. Contrato de execução e economia de tokens

- Aplicar `CODEX_TOKEN_ECONOMY.md` em modo ECONÔMICO por padrão. Ler AGENTS.md aplicáveis, HEAD/status, `IMPLEMENTATION_STATUS.md`, esta seção, a ficha VO autorizada, §§2–4, 6–8 conforme relevância e os contratos diretamente dependentes. Não carregar todos os oito documentos, todos os modelos ou todas as texturas a cada sessão.
- Usar inventário de assets, buscas direcionadas, hashes/diffs quando úteis e evidências compactas; referenciar caminhos e IDs. Não despejar arquivos binários, base64, logs integrais ou capturas redundantes. Processar lotes pequenos por família de assets; reaproveitar aprovações válidas. Não solicitar novamente aprovação de arte inalterada.
- Ativar modo COMPLETO para mudanças compartilhadas de renderização, riscos de compatibilidade, migração, segurança, regressão ou problemas complexos; retornar ao econômico quando resolvidos. Não reduzir testes, evidências visuais necessárias ou qualidade para economizar tokens. Esta política não altera limites nem garante economia percentual.
- Nenhum marco novo, commit, push, tag ou release sem autorização correspondente. Manter mudanças locais do proprietário. Não reescrever arte já adequada por mera padronização. Não criar dependências obrigatórias nem alterar versões da plataforma sem autorização.
- A aprovação desta especificação autoriza o planejamento, não a implementação imediata de todos os marcos nem a aprovação automática das artes resultantes.

## 1. Objetivo, escopo e dependências

Consolidar uma identidade visual e sonora coerente desde a primeira máquina até a engenharia gravitacional e o A.R.I.S.; o mod deve chegar à Beta com acabamento consistente, sem sacrificar legibilidade, acessibilidade, desempenho ou integração com modpacks.

Duas camadas: (1) desde os primeiros marcos Alpha, aplicar o gate visual da §3 a novas artes e remodelagens; (2) após A09, revisar o conjunto completo, corrigir inconsistências e obter aprovação global antes de A10. Não adiar correções visuais bloqueantes até o fim. O guia artístico pode ser iniciado cedo como atividade de planejamento autorizada; o bloco final VO não substitui testes contínuos.

Dependências: `ALPHA25_TECHNICAL_AUDIT.md` (TA-08/09), `INDUSTRIAL_EXPANSION_DESIGN.md` (A01–A03/A06/A09), `ASTRAL_SKY_DESIGN.md` (AS-01–10), `PLANETARY_EXPLORATION_OVERHAUL.md` (especialmente §8), `EVENT_HORIZON_EXPANSION_DESIGN.md` (A07/A08), roadmap e política de contexto. Reutilizar o mesmo sistema de renderização e assets aprovados; não duplicar implementações para cumprir esta revisão.

## 2. Guia artístico proposto (VO-01)

| Estágio | Direção visual | Leitura funcional |
|---|---|---|
| T1–T2 / Industrial Age | Aço, metal escovado, juntas, tubulações, mecanismos aparentes, luz discreta | Robustez, entradas/saídas e peças móveis identificáveis |
| T3–T4 / Advanced Technology | Ligas refinadas, painéis digitais, luz ciano moderada, acabamento modular | Interfaces mais precisas e especialização industrial |
| T5–T6 / Stellar Engineering | Supercondutores, contenção, materiais exóticos, luz azul/violeta controlada | Propulsão e engenharia estelar identificáveis |
| Endgame / Transcendent Technology | Materiais escuros/refinados, detalhes dourados ou violetas, efeitos gravitacionais | Energia escura, Eventide e A.R.I.S. com linguagem própria |

Paletas são propostas, não valores definitivos. Não depender apenas da cor para diferenciar tiers ou estados: combinar silhueta, padrões, ícones e rótulos. Preservar a estética Minecraft/voxel; evitar ruído visual, brilho excessivo e resolução arbitrariamente alta. Definir guia de densidade de pixels, escala, UV, materiais, paletas, emissivos, tipografia, ícones, sons, animações e convenções de nomes, com exemplos aprovados por família. Manter identidade planetária e legibilidade de itens no inventário. Não mudar requisitos de gameplay por motivos estéticos.

## 3. Gate de aprovação artística — obrigatório em toda a Alpha

A criação de artes originais está autorizada dentro de cada marco autorizado. **A aprovação do conceito, do planejamento ou de uma arte anterior não equivale à aprovação da nova arte.** Toda criação/remodelagem relevante deve ser aprovada pelo proprietário antes da consolidação definitiva e de publicação.

1. Preparar briefing curto: finalidade, estilo, escala, paleta e referência conceitual sem cópia.
2. Produzir protótipo local original. Placeholder permitido para teste interno do marco, identificado como tal; não publicar nem declarar visual finalizado.
3. Apresentar pequeno lote de prévias com IDs/caminhos, versão ou hash, antes/depois quando houver, e capturas reais do Minecraft quando possível. Identificar claramente conceito/render externo versus captura real. Se não houver cliente disponível, registrar limitação e solicitar teste visual ao proprietário.
4. Mostrar o necessário para avaliar: itens no inventário e mundo; modelos em diferentes ângulos e escala ao lado do jogador; mobs em repouso, locomoção e ações principais; estruturas exterior/interior e layout; interfaces em uso; céus e efeitos em diferentes condições; áudio com amostra ou demonstração acessível quando possível.
5. Aguardar aprovação explícita ou ajustes. Aprovação em lote é válida se os assets estiverem identificados. Sem aprovação, manter como pendente; não avançar marco para contornar o gate.
6. Consolidar apenas assets aprovados; verificar arte em jogo e regressão funcional. Mudanças visuais materiais após aprovação reabrem o gate. Assets idênticos já aprovados não precisam de novo aceite individual; continuam sujeitos à revisão global de coerência.
7. Registrar decisões em índice curto de artes (referenciado por `IMPLEMENTATION_STATUS.md`), com ID, caminho, revisão/hash, evidência, estado (conceito/protótipo/pendente/aprovado/rejeitado), decisão do proprietário e teste real. Não inventar aprovações.

Abrange blocos, itens, minérios, ferramentas, máquinas, GUIs, mobs, animações, estruturas/dungeons, terreno/biomas, veículos, foguetes, trajes, céus, megaestruturas, efeitos, cutscenes, A.R.I.S., áudio e material promocional. Nenhum placeholder ou asset rejeitado em release sem autorização específica; a saída para Beta exige aprovação global. Usar assets originais ou devidamente licenciados, registrar origem/licença e verificar regras de distribuição e transparência antes da publicação. Inspirações (Stellar View, Ad Astra, Interestelar) não autorizam copiar modelos, texturas, personagens, diálogos ou trilhas.

## 4. Marcos VO-00–VO-14

| ID | Entrega | Critério específico de aceite |
|---|---|---|
| VO-00 | Auditoria visual e sonora de todos os assets existentes; inventário com manter/ajustar/refazer, prioridade, dependências e evidência | Catálogo rastreável; problemas reais separados de preferências; baseline gráfico e sonoro |
| VO-01 | Guia artístico oficial e amostras por tier | Guia e amostras aprovados; critérios reaproveitáveis durante toda a Alpha |
| VO-02 | Texturas de blocos, minérios, itens, ferramentas e materiais | Legíveis em inventário e mundo; coerência de escala e paleta, sem alterar drops/IDs |
| VO-03 | Modelos, estados e animações industriais (geradores, prensa, refinarias, cabos, contenção) | Estados ativo/inativo corretos; animações vinculadas ao estado real, não ao acaso; desempenho medido |
| VO-04 | Padronização das GUIs e HUDs | Componentes comuns, energia/fluido/progresso/slots/alertas coerentes; testes de escala, resolução, idiomas e interação |
| VO-05 | Foguetes T1–T6, cargueiros, Rovers, trajes e equipamentos | Silhuetas distinguíveis, proporções e animações corretas, sem regressão em colisão/viagem |
| VO-06 | Criaturas existentes e novas | Identidade por espécie/planeta, escala, UV, animações e hitbox coerentes; aprovação por espécie ou lote identificado |
| VO-07 | Terreno, biomas, estruturas, dungeons, interiores e estações | Estilo próprio por destino; legibilidade, iluminação, acesso e loot preservados; sem migração destrutiva |
| VO-08 | Astral Sky, Dyson e Anel de Acreção | Coerência orbital, visibilidade, progresso visual consistente com servidor, qualidade configurável e fallback |
| VO-09 | Eventide, buraco negro, ondas e cutscenes | Atmosfera e continuidade cinematográfica; aviso legível; efeitos não substituem estado real da missão/ondas |
| VO-10 | A.R.I.S. MK I–V, módulos, estação e interfaces | Silhueta original, estados/tarefas distinguíveis, animações e módulos coerentes, sem regressão de propriedade |
| VO-11 | Identidade sonora, ambiência, alertas, máquinas, foguetes, criaturas e A.R.I.S. | Sons originais/licenciados, volumes equilibrados, loops e alertas adequados; controles e alternativas visuais |
| VO-12 | Otimização e compatibilidade gráfica | Perfis medidos antes/depois; sem código cliente em servidor dedicado; efeitos reduzíveis e fallback testado |
| VO-13 | Identidade comercial: logo, ícones, screenshots e material promocional | Recursos aprovados, originais, representativos da build real e conformes às regras das plataformas; sem publicar automaticamente |
| VO-14 | Aprovação global da revisão | Inventário sem pendências bloqueantes, evidências e testes registrados, aprovação do proprietário; encaminhar para A10 |

Executar VO-00/01 como fundação; VO-02–11 em lotes autorizados com regressões por família. VO-12 é transversal e final; VO-13 só após visual representativo; VO-14 depende dos demais. Não renumerar A00–A10, PE, AS, EH ou TA. Estes IDs não são versões de release.

## 5. Requisitos transversais de apresentação

### 5.1 Interfaces e acessibilidade

Padronizar slots, barras, tipografia, tooltips, ícones, estados de erro, números/unidades FE e fluidos, menus e feedback. Reusar componentes quando possível sem reescrever menus/protocolos funcionais apenas pela aparência. Testar GUI scale, diferentes resoluções, PT-BR e EN-US, textos longos, contraste, foco e feedback por texto/ícone além de cor. Não ocultar informações de custos, segurança, pressão e oxigênio. Oferecer redução de flashes, partículas, movimento de câmera e efeitos de tela quando pertinente, preservando informações essenciais. Cutscenes devem respeitar os mecanismos de recuperação e controle definidos no design Event Horizon.

### 5.2 Animações e áudio

Animações industriais devem refletir estados reais, com interpolação no cliente e sem mensagens de rede redundantes. Foguetes: ignição, fumaça e transições conforme mecânicas existentes. Rovers: rodas e suspensão coerentes. Mobs e A.R.I.S.: repouso, locomoção, interação e ações distintas, sem necessidade de nova dependência obrigatória. Dyson/anel: representação do progresso registrado, não milhares de entidades. Não alterar gameplay por frame ou adicionar colisões indevidas.

Áudio: máquinas, alarmes, motores, fauna, atmosferas e ondas; diferenciar avisos críticos de ambientação. Em vácuo, considerar áudio abafado ou transmitido pelo traje como escolha artística, sem ocultar alertas. Controlar volume, loops, alcance e sobreposição; respeitar preferências do jogador e oferecer sinais visuais/textuais para avisos críticos. Não reutilizar músicas/sons de filmes sem licença.

### 5.3 Ambientes e continuidade

Preservar os conceitos de cada ficha planetária, inclusive oceano subterrâneo de Europa e hidrocarbonetos de Titã; não uniformizar todos os destinos. Astral Sky deve respeitar observador, iluminação e atmosfera; Eventide mantém isolamento, ondas sem destruição de blocos e buraco negro dominante. A.R.I.S. permanece obtido após as cinco peças em Eventide e montagem na Terra, um por jogador, MK I–V completos na Alpha. Nenhuma alteração de regras aprovadas por mera revisão visual.

## 6. Desempenho e arquitetura (VO-12)

- Medir antes/depois em cenários reproduzíveis (mesma build de referência, máquina, resolução, configurações e mundo/semente quando aplicável). Registrar FPS, frametime e picos, memória/VRAM quando disponível, tempo de carregamento/reload; MSPT/TPS, entidades e chunks em servidor. Não inventar métricas nem metas universais. Definir orçamento por hardware/perfil com aprovação após baseline.
- Limitar geometria, resolução de texturas, emissivos, partículas, draw calls e animações por custo real; aproveitar cache, batching, culling e LOD quando adequados. Evitar alocações por frame/tick, buscas globais e carregamento de chunks para decoração.
- Perfis Low/Medium/High/Ultra conforme Astral Sky, com fallback simples e opções por efeito; manter aviso de ondas, perigos, estados e interação em todos os perfis. Opção de céu Overworld desativável conforme AS; nenhuma configuração gráfica muda simulação, dano, combustível, loot ou autoridade do servidor.
- Isolar código client-only; servidor dedicado inicia e opera sem classes gráficas. Testar reload de recursos, mudança de dimensão, reconexão e encerramento; limpar caches e recursos adequadamente.
- Testar vanilla/NeoForge sem extras e integrações opcionais de renderização/shaders disponíveis para a versão real; registrar versões, incompatibilidades e fallback. Não prometer suporte a todos os shaderpacks sem teste. Evitar dependência obrigatória de Iris, Sodium, Stellar View, Ad Astra ou outros mods.
- Preservar IDs, saves e esquemas. Se mudança de geometria, worldgen ou colisão exigir ajuste funcional, tratar como mudança separada autorizada, com migração e testes; não substituir estruturas existentes em chunks de produção automaticamente.

## 7. Matriz de validação

| Área | Evidências mínimas quando aplicável |
|---|---|
| Assets e build | Validação de referências, modelos, texturas, animações, sons, licenças, traduções, compilação e reload; sem missing textures/modelos |
| Máquinas/GUI | Estados ativo/inativo, energia/fluido/progresso, slots e tooltips; clique, teclas, escala de GUI e ambos idiomas |
| Veículos e fauna | Spawn, movimentação, escala, clipping, colisão, animações e sincronização; multiplayer e diferentes distâncias |
| Ambientes | Visita em sobrevivência a cada destino e órbita; iluminação, clima, biomas/estruturas, transição de dimensão e saves de teste |
| Astral Sky/megaestruturas | Dia/noite, diferentes observadores, fases/progresso, perfis de qualidade, resource reload e fallback |
| Eventide/A.R.I.S. | Cutscene/retorno, avisos e ondas, missão, recuperação, estados do robô e módulos; baixa qualidade não elimina alertas nem muda mecânica |
| Som | Volumes, loops, distância, alertas acessíveis, ausência de vazamentos de áudio entre dimensões |
| Performance | Capturas e medições reproduzíveis, cliente/servidor, modpacks e shaders opcionais disponíveis; comparar baseline |
| Regressão | GameTests e testes funcionais proporcionais; progressão, persistência, permissões e mundo existente preservados |

Registrar teste realmente executado, ambiente, resultado e referência de evidência. Compilar não equivale a validar visualmente. Se não houver ambiente gráfico, solicitar teste ao proprietário e manter pendente. Usar mundos isolados e backups. Não alegar FPS/TPS ou compatibilidade não medida.

## 8. Definition of Done e integração com A10

- [ ] Inventário de assets e guia artístico aprovados; recursos adequados preservados.
- [ ] VO-02–11 concluídos ou itens comprovadamente não necessários com justificativa aceita pelo proprietário.
- [ ] Todos os novos assets e alterações relevantes aprovados e rastreáveis; nenhum placeholder/rejeitado em build candidata sem autorização específica.
- [ ] Identidade visual coerente da Terra ao endgame; interfaces e alertas legíveis em PT-BR/EN-US.
- [ ] Astral Sky, megaestruturas, Eventide, ondas, cutscenes e A.R.I.S. revisados sem regressões de gameplay.
- [ ] Áudio e efeitos ajustáveis; perfis gráficos e fallback funcionais.
- [ ] VO-12 medido e validado conforme orçamento acordado; riscos de compatibilidade documentados.
- [ ] VO-13 aprovado; nenhum material promocional publicado automaticamente.
- [ ] VO-14: aprovação global explícita e regressões registradas; bloqueios resolvidos antes de A10/Beta.

Ao fim de cada lote: marco, IDs/arquivos, aprovação pendente ou concedida, testes e evidências, riscos, próximo passo; atualizar `IMPLEMENTATION_STATUS.md`. Manter relatório compacto. A10 executa a validação final integrada, incluindo campanha completa em sobrevivência e gates de todos os documentos. A Beta requer autorização explícita do proprietário; não avançar por número de releases.

## 9. Ação de integração documental

Na primeira execução do prompt mestre, acrescentar este oitavo documento ao roadmap e ao roteamento de contexto; inserir VO após A09 e antes de A10. PE permanece entre A06 e A07, com PE-00/01 antecipados em A00/A01. A aprovação visual contínua vale desde o primeiro marco. Preservar referências existentes, registrar conflitos e não iniciar implementação sem autorização. Não duplicar o pacote em outro diretório sem necessidade/autorização. Este documento não registra alterações no código, testes executados ou aprovação de assets ainda não produzidos.
