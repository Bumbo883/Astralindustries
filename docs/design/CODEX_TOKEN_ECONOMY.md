# Codex — Economia de tokens e continuidade

> Política de trabalho | Rev. 1.1 | 2026-12-09 | Aplicável a todo o pacote Road to Beta.
> Cobre os oito documentos oficiais, incluindo Planetary Exploration (PE) e Visual Identity (VO).
> Esta política organiza o contexto; não altera configurações internas do Codex, limites de uso ou preços. Não garante percentual de economia.

## 1. Modos

**ECONÔMICO (padrão):** leitura progressiva, um marco autorizado por vez, mudanças localizadas e relatórios curtos. Não reler toda a documentação nem o repositório a cada mensagem. A economia é de contexto redundante, não de raciocínio, correção, testes ou segurança.

**COMPLETO:** ativar por pedido do responsável ou quando a mudança atravessar sistemas, alterar schema/IDs, envolver segurança, migração, regressão, conflito de requisitos ou falha difícil de diagnosticar. Ler as dependências e seções necessárias integralmente, inclusive arquivos completos quando a compreensão exigir. Retornar ao modo econômico depois de resolver o caso. Não esconder informações relevantes por economia.

## 2. Entrada mínima por sessão

1. Ler instruções aplicáveis do repositório (`AGENTS.md`, inclusive instruções locais), tarefa atual e `git status`/HEAD. Não substituir instruções existentes nem ignorar mudanças do usuário.
2. Consultar `ALPHA_MASTER_ROADMAP.md`: §§0–1 e linha do marco autorizado em §4; gates relevantes em §§6–7. Usar o registro compacto da sessão anterior, se existir e estiver atualizado.
3. Abrir a especificação do domínio e as seções indicadas na tabela abaixo; localizar títulos/IDs com busca pontual. Ler as seções completas necessárias, não apenas trechos desconectados. Abrir dependências diretas e critérios de aceitação antes de editar. Se uma referência estiver ausente, contraditória ou desatualizada, ampliar a leitura e avisar.
4. Buscar classes, métodos, registries e testes relacionados à tarefa por caminhos e símbolos. Inspecionar implementação e contratos completos quando necessários; evitar dumps de todos os arquivos, logs ou dependências. Conferir referências, chamadas e invariantes antes de alterar código.
5. Apresentar plano breve quando necessário (escopo, arquivos, riscos e testes); implementar somente o marco autorizado. Não pedir autorização repetida para ações já claramente autorizadas dentro do mesmo escopo. Não iniciar próximo marco automaticamente.

## 3. Roteamento por marco

Todos os marcos usam regras do roadmap mestre e a seção 0 da especificação pertinente. Para as etapas de Eventide, ler sempre decisões aprovadas §1.1, arquitetura/segurança §11 e testes §14 relevantes; consultar §17 para integração. O índice abaixo orienta a leitura, não substitui requisitos.

| Marco mestre | Especificação | Seções principais |
|---|---|---|
| A00 | Roadmap / ALPHA25_TECHNICAL_AUDIT / PLANETARY_EXPLORATION_OVERHAUL | §§0–4, 6–7; TA-00–TA-09; PE §§2, 11 (PE-00) |
| A01 | INDUSTRIAL_EXPANSION_DESIGN / PE | §§1–2, 8–9; PE §3 (PE-01/TA-01) |
| A02 | INDUSTRIAL_EXPANSION_DESIGN | §3 e §§8–9; A01 quando custos envolvidos |
| A03 | INDUSTRIAL_EXPANSION_DESIGN | §4, §9 e contratos de logística §3 |
| A04 | ASTRAL_SKY_DESIGN | §§1–4, 8–9, conforme AS-01–06 |
| A05 | INDUSTRIAL_EXPANSION_DESIGN / ASTRAL_SKY_DESIGN | Industrial §5; Sky §§2, 6, 8–9 |
| A06 | INDUSTRIAL_EXPANSION_DESIGN / ASTRAL_SKY_DESIGN | Industrial §6; Sky §§2, 4–5, 8–9 |
| PE (A06→A07) | PLANETARY_EXPLORATION_OVERHAUL | §§0–4, 8, 10–12; ficha do planeta alvo em §5; PE-10/11 em §§6–7; PE-12 em §9; dependências Industrial/Sky |
| A07 | EVENT_HORIZON_EXPANSION_DESIGN | EH-0–5: §§1–6, 11–17; Sky §4; Industrial §5; PE §5 (PE-EH) |
| A08 | EVENT_HORIZON_EXPANSION_DESIGN | EH-6–9: §§6–12, 13–17; Industrial §§3–4, 8 |
| A09 | INDUSTRIAL_EXPANSION_DESIGN / ASTRAL_SKY_DESIGN | Industrial §7; Sky §§7–9; IA §9 de Event Horizon |
| VO (A09→A10) | VISUAL_IDENTITY_OVERHAUL | §§0–9; VO-00/01 contínuos desde A00; VO-02–14 por lote autorizado |
| A10 | Todos os documentos afetados | Gates, testes e migrações; PE e VO incluídos; modo completo quando necessário |

## 4. Implementação e evidências eficientes

- Usar busca dirigida (`rg` ou equivalente), `git diff --stat` e diffs de arquivos afetados; evitar copiar arquivos inteiros na conversa. Alterar apenas o necessário, sem reformatar ou renomear em massa.
- Executar primeiro testes direcionados para diagnóstico; executar todos os testes de regressão e gates exigidos antes de declarar marco concluído. Não reduzir testes para economizar tokens. Não repetir builds idênticos sem motivo quando a mesma HEAD e o mesmo ambiente já têm evidência válida.
- Capturar logs completos em arquivo local quando apropriado; apresentar somente resumo, erros relevantes, caminhos e comandos de reprodução. Ler contexto suficiente dos erros; preservar logs brutos para investigação. Nunca omitir falha ou afirmar execução não realizada.
- Evitar repetir em respostas a especificação, changelog anterior, histórico integral ou grandes blocos de código já gravados. Referenciar caminho e seção. Não imprimir binários/base64, dumps de cache, diretórios de build ou dependências sem necessidade.
- Não usar saídas compactas como substituto para revisão de código, permissões, consistência transacional ou recuperação de saves.
- Preferir uma unidade de trabalho coesa por sessão; se ficar grande, encerrar em checkpoint seguro e registrar estado real. Usar compactação nativa da ferramenta quando disponível, sem depender de comandos específicos não confirmados.

## 5. Registro de continuidade recomendado

Após cada marco ou interrupção relevante, criar/atualizar **um** arquivo curto `docs/design/IMPLEMENTATION_STATUS.md` no projeto, quando autorizado. Não criar um arquivo novo por mensagem. Este pacote não fornece um status fictício; Codex deve preencher a partir da branch real. Referenciar logs/changelogs em vez de copiá-los. Meta flexível de 10–25 linhas, expandir quando necessário.

Modelo:

```md
# Implementation status
- HEAD / branch:
- Modo: econômico | completo
- Marco autorizado / subetapa:
- Estado: planejado | em andamento | bloqueado | validado
- Seções de design consultadas:
- Alterações / arquivos relevantes:
- Decisões novas (e aprovação, se houver):
- Testes executados / resultado / referência do log:
- Migração, rollback e riscos:
- Pendências / próximo passo autorizado:
- Bloqueios ou confirmação necessária:
```

O registro não substitui o Git, design aprovado, relatório de regressão ou evidências. Se HEAD divergir do registro, conferir diff e atualizar o status antes de retomar. Não gravar segredos, dados pessoais ou logs gigantes nele.

## 6. Resposta padrão ao responsável

Relatório curto: marco + resultado; arquivos/artefatos; testes reais e falhas; riscos/migração; próximo passo ou decisão necessária. Changelog em inglês quando houver entrega publicável. Explicar detalhadamente se solicitado ou se a complexidade exigir. Não preencher respostas com porcentagens arbitrárias de progresso, listas repetidas ou estimativas de tokens sem medição. Não publicar, criar tag ou iniciar próximo marco sem autorização.

## 7. Integração opcional com AGENTS.md

Se autorizado, acrescentar apenas este trecho ao `AGENTS.md` existente (não sobrescrever o arquivo nem outras instruções):

```md
## Astral Industries — context efficiency
Default to the economical workflow in docs/design/CODEX_TOKEN_ECONOMY.md.
Read the master roadmap and only relevant design sections, plus dependencies,
acceptance criteria and applicable repository instructions. Expand context
whenever correctness, security, compatibility or migration requires it.
Never skip required tests. Work only on the authorized milestone.
```

O modo é uma convenção de trabalho, não um controle de orçamento do produto. Se o responsável solicitar modo completo, seguir essa opção. Nenhuma redução de requisitos aprovados é autorizada por esta política.
