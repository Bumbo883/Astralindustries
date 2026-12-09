A **Alpha 26** é o **Rebalance Industrial com logística**: tiers de mineração por ferramenta, energia distribuída com justiça, tudo importante em configs server-side e rotas automáticas de carga com entrega em lote para as megaestruturas.

![Tela-título com o mod carregado](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.26/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.26/00-title.png)

## Mineração por tier de ferramenta

- Lua, Marte, Europa e Titã exigem **picareta de diamante** (ferro quebra sem drop); Tritão e Próxima b exigem **netherita** (diamante quebra sem drop). Depósitos vanilla secundários (cobre, ferro, quartzo, ametista) obedecem ao tier do planeta sem alterar a mineração do Overworld/Nether.
- Explosões não destroem mais os minérios com tier, e o drone de mineração local exige o módulo equivalente ao tier.

## Rebalance industrial (sem mudar valores-base)

- A distribuição de energia agora divide o orçamento em **cotas iguais com rodízio** entre os destinos, em vez de entregar tudo ao primeiro da busca; buscas de cabos limitadas e instrumentadas.
- Receitas, capacidades, taxas FE/t, durações de trabalho, custos/durações de missão e peças de Dyson/anel viraram **configs server-side** com os valores atuais como padrão e validação por faixa.
- Receita manual de placas: 2 aços → **1 placa** (a prensa segue 1 → 1); escala-alvo de geração registrada como direção oficial para o A06, com o Dyson mantido até lá.

![Receita manual: 2 aços rendem 1 placa](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.26/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.26/02-manual-plate-2-to-1.png)

## Logística: rotas automáticas e lote

- Novo **modo de rota automática** no Controle de Lançamento: com ele ligado, carregar um payload válido com combustível inicia a contagem sozinho.
- Novo **estoque da rota** (até 8 payloads, com contagem e próximos itens no console): após cada entrega, o próximo entra na baia e o ciclo recomeça sem intervenção.
- **Entrega em lote** para Dyson/anel: até **4 peças idênticas por voo** com custo de combustível multiplicado, mantendo 1 carga em trânsito por setor/órbita; excedente é recusado sem consumir nada.

![JEI com os itens do mod e textos traduzidos](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.26/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.26/01-jei-items-lang-fixed.png)

## Teste no CurseForge

O JAR final foi instalado no perfil `teste astral industries` (Minecraft 26.1.2 + NeoForge 26.1.2.130 + JEI + MezzConfig), substituindo o alpha.25 (preservado como `.before-alpha26.disabled`).

![Título via CurseForge](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.26/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.26/03-curseforge-title.png)

O mundo abriu sem erros no log, o JEI listou os itens e as máquinas existentes renderizaram normalmente (migração de versão antiga detectada sem erros).

![Máquinas do mod no perfil CurseForge](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.26/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.26/04-curseforge-machines.png)

## Instalação e validação

Use **Minecraft 26.1.2**, **NeoForge 26.1.2.130** e **Java 25**. Instale o JAR anexo na pasta `mods`. O JEI é opcional (categorias industriais + receitas vanilla aparecem automaticamente quando instalado).

O build e os **48 GameTests** passaram (mineração × 7 tiers de ferramenta, conservação/justiça de energia, idempotência logística, rotas, estoque e lote; o teste `rocket_crewed_route` falha de forma intermitente por timing e também falha no HEAD limpo). No cliente com JEI foram verificados os itens, as traduções (incluindo a correção de um JSON de lang que escondia o pt-BR), a receita manual 2 → 1 e os tiers de mineração com ferro/diamante/netherita. No Controle de Lançamento, em mundo de teste, foram verificados manualmente o botão de rota automática, Guardar/Retirar, o estoque e o lote ×2 com custo 28. A contagem automática e o lançamento com combustível ainda são cobertos apenas pelo GameTest `auto_route`. Saves antigos continuam funcionando, sem troca de IDs.

**SHA-256 do JAR** `c63d43febccfa9e26f2854a99ae121ae87fc96c8822d19c466160a76d19fef77`

## Correções pós-publicação (próximo build)

A validação no cliente após a publicação encontrou três problemas de layout no Controle de Lançamento: o rótulo "Rota auto" ficava cortado, o aviso de status invadia os botões Guardar/Retirar e o rótulo de lote se sobrepunha à linha de custo. As correções já estão na branch principal e entram no próximo build. **Este JAR não foi alterado**; o texto acima descreve a versão publicada.
