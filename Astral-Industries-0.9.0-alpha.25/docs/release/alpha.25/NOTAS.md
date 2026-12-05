A **Alpha 25** dedica um painel próprio à energia escura. O **Interferômetro de Horizonte** acompanha o Anel de Acreção. O Controlador Planetário continua gerenciando o Projeto Dyson solar.

![Interferômetro de Horizonte com 50 duplas ativas e cinco órbitas](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.25/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.25/03-interferometro-completo.png)

## Do cristal à primeira célula

1. Refine Cristais de Próxima na Refinaria Orbital para obter componentes de estabilização. Use esses componentes para fabricar o Interferômetro, os coletores e os estabilizadores. A receita do Interferômetro aparece no JEI.
2. Posicione o **Foguete de Carga Interestelar** na plataforma. No Controle de Lançamento de Carga, selecione uma órbita e despache um coletor por 24 unidades criogênicas. Após a entrega, envie um estabilizador à mesma órbita por 32 unidades.
3. Clique em **Comissionar** no Interferômetro assim que a primeira dupla estiver completa. Acompanhe as cargas em trânsito e expanda o anel de **1 a 50 duplas**, com até dez por órbita.
4. Instale o **Receptor de Energia Escura** em uma estação orbital. Conecte uma fonte de FE e forneça células energéticas. Cada célula de energia escura custa **60.000 FE**. O receptor preserva o progresso quando falta energia, insumo ou espaço na saída.

![Primeira dupla ativa no Interferômetro](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.25/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.25/01-interferometro-uma-dupla.png)

![Receita de bancada do Interferômetro no JEI](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.25/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.25/05-receita-no-jei.png)

## Produção e atualização de mundos

| Duplas ativas | Capacidade compartilhada | Tempo por célula a 20 TPS |
| ---: | ---: | ---: |
| 1 | 1 FE/t | 50 min |
| 5 | 5 FE/t | 10 min |
| 10 | 10 FE/t | 5 min |
| 25 | 25 FE/t | 2 min |
| 50 | 50 FE/t | 1 min |

Todos os receptores do mundo partilham o mesmo limite do anel. As instalações anteriores migram com as peças entregues, as cargas em trânsito e o estado de comissionamento. Os receptores preservam a fração já concluída do ciclo.

![Célula de energia escura produzida com uma dupla ativa](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.25/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.25/02-celula-uma-dupla.png)

![Receptor após concluir um ciclo com 50 duplas ativas](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.25/Astral-Industries-0.9.0-alpha.25/docs/release/alpha.25/04-ciclo-cinquenta-duplas.png)

## Instalação e validação

Use **Minecraft 26.1.2**, **NeoForge 26.1.2.130** e **Java 25**. Instale o JAR anexo na pasta `mods`. O JEI é opcional.

O build e os **44 GameTests** passaram, incluindo a migração de instalações com cargas pendentes. No cliente isolado com JEI e som mudo, foram verificados o refino, as receitas, os despachos e o comissionamento. O ensaio adiantou a chegada das cargas e retomou um ciclo preparado para validar a última etapa com uma dupla. Com o anel completo e dois receptores aptos a produzir, um ciclo partiu de zero e entregou uma única célula em **1.200 ticks**. A receita do Interferômetro apareceu no JEI e o receptor retomou o ciclo após recolocar a célula energética.

**SHA-256 do JAR** `701d50dfc1e648a9cacd58987c2b81979314de629698432e058960a0ee8d54be`
