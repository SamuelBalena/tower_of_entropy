# G006.10–13 e A008.1 · Revisão dos ataques de espada

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. Equipe uma espada no slot de arma, saque com **Tab** e use os ataques leves ou o ataque pesado existentes. O modo normal usa as novas regras por padrão. **Espaço**, **Shift** e **Ctrl** conservam seus controles.

## Diagnóstico

O controlador anterior tinha três golpes leves. Ele executava uma única consulta na marca de impacto e aplicava dano a um único alvo. Se o cliente indicasse uma entidade e ela deixasse de ser válida, a consulta terminava sem procurar outra. Sem entidade indicada, o fallback usava o centro da caixa, o alcance padrão de 3 blocos, o cone horizontal de 90° e a linha de visão. A margem de mira dos hostis já era configurada em 15% de largura e 5% de altura.

O avanço anterior já multiplicava as distâncias por 1,20 e 1,35 e aplicava um teto de 1,215 bloco. Os alvos mais largos e os obstáculos podiam reduzir o avanço real devido à política de colisão. A correção conserva a física e substitui a distância-alvo e sua distribuição no tempo. A locomoção usa movimento incremental e o servidor mantém seu envelope de validação. O impulso aéreo segue a política anterior.

Uma execução também reproduziu o cancelamento de um pesado antes do primeiro passo. O log mostrou o timeout do registro de poses CPM, seguido do encerramento da ação e de avanço zero. A sessão visual opcional agora pode ser encerrada sem cancelar um golpe válido já autorizado no servidor. O encerramento explícito do modo de combate continua cancelando a ação. [Reprodução do timeout](../.logs/sword-sweep-final/client.log)

## Avanço e janela ofensiva

| Ação | Distância padrão | Janela ativa após o início | Trajetória de referência |
| --- | ---: | ---: | --- |
| Leve 1 | 0,90 | 3–6 ticks | Lateral de −60° a +61° |
| Leve 2 | 1,00 | 4–7 ticks | Lateral de +64° a −58° |
| Leve 3 | 1,20 | 13–16 ticks | Diagonal descendente de −48° a +41° |
| Leve 4 | 1,40 | 4–7 ticks | Lateral ampla de +67° a −65° |
| Pesado | 1,60 | 11–14 ticks | Frontal descendente de −25° a +26° |

O quarto golpe usa o clipe existente do segundo, pois a biblioteca atual contém três clipes leves. Sua etapa, área e avanço têm parâmetros próprios. A transição volta ao primeiro golpe no fim da sequência. A fila aceita até três leves pendentes.

`SwordSweep` amostra nove posições intermediárias da lâmina por tick ativo entre as posições físicas anterior e atual. A direção é registrada no início da ação e pode incorporar uma indicação de mira válida em até 35° do rumo do jogador. Um alvo sugerido inválido deixa a direção e a varredura normais. Cada amostra testa a interseção com a hurtbox e a linha de visão do ponto de contato. O limite padrão é 3,5 blocos e a margem de lâmina é 0,28 bloco. A altura e o ângulo variam por ação. A política física dos mobs permanece existente.

O servidor registra cada entidade uma vez por ação. Um golpe pode alcançar vários mobs. O dano mantém o tipo vanilla `player_attack`, inclusive a escalabilidade STR, a mitigação, os eventos Forge e as regras existentes de XP. A adaptação da imunidade de dano consecutivo vale apenas quando o mesmo jogador acertou aquele mob no golpe leve anterior da sequência. A fonte daquele impacto expõe a tag de cooldown somente naquele contexto. Os jogadores continuam fora da busca. O knockback de hostis passa pelo multiplicador existente de 0,25. Fúria e desgaste são contabilizados uma vez por ação bem-sucedida.

## Resultados em cópias descartáveis

| Golpe | Anterior medido | Atual medido |
| --- | ---: | ---: |
| Leve 1 | 0,648 | 0,900 |
| Leve 2 | 0,810 | 1,000 |
| Leve 3 | 0,972 | 1,200 |
| Leve 4 | Ausente | 1,400 |
| Pesado | 1,134 | 1,600 |

As distâncias são posições físicas medidas no servidor integrado, sem teclado direcional, em terreno plano. As cinco ações concluíram sem correção de posição na rodada atual. Em frente a uma parede, o pesado deslocou 0,200 bloco e os três mobs do outro lado continuaram com vida cheia. [Referência](../.logs/sword-sweep-reference/client.log) · [Rodada com diagnóstico](../.logs/sword-sweep-validation/client.log) · [Rodada sem diagnóstico](../.logs/sword-sweep-extra/client.log)

Na reprodução do alvo indicado inválido, a revisão anterior registrou zero de três alvos atingidos. A varredura atual atingiu as duas vacas e o zumbi com armadura. O segundo golpe registrou mais três impactos e a vida voltou a cair nos mesmos alvos. O Guerreiro teve 10 pontos de Fúria após o primeiro golpe e 20 após o segundo. A espada perdeu dois pontos de durabilidade no total. O teste confirma a reaplicação de dano, a redução por armadura e o descarte de duplicatas, mas não isola todos os valores de invulnerabilidade, esquiva e defesa em combate real.

Em outra cópia, a regressão verificou arma, armadura, atributos, XP e alocação de pontos de Guerreiro, Arqueiro e Mago. A coleta de netherita deixou a pedra intacta durante a ação e removeu duas pedras ao término do ciclo, com dois pontos de desgaste. A rodada não cobriu todos os níveis de mob, todas as defesas, disparos do Arqueiro, grupos em movimento e desníveis. [Regressão de RPG e coleta](../.logs/sword-sweep-regression/client.log)

[Avanço anterior](../.logs/sword-sweep-reference/avanco-anterior.gif) · [Varredura com diagnóstico](../.logs/sword-sweep-validation/combate-debug.gif) · [Reprodução lenta](../.logs/sword-sweep-validation/combate-debug-lento.gif) · [Jogo sem diagnóstico](../.logs/sword-sweep-extra/combate.gif)

## Desempenho

As medições usaram GTX 1050 Ti, Fantasy Foundation e framebuffer de 1280 × 720 em janela. Os overlays e o rastreamento estavam desativados. Cada cenário teve três passagens, com 2 s de aquecimento e 3 s de coleta. [CSV com FPS, 1% low, frametime, P95, P99 e MSPT](../.logs/sword-sweep-extra/benchmark.csv)

| Cenário | FPS médio | P95 (ms) |
| --- | ---: | ---: |
| Grupo visível, em repouso | 88,24–150,99 | 8,15–11,30 |
| Combo em espaço aberto | 140,50–156,67 | 7,85–9,31 |
| Combo contra grupo, três janelas completas | 142,59–145,70 | 8,26–9,48 |

A primeira passagem com combo contra grupo registrou 113 frames e cobertura insuficiente da janela. Ela consta no CSV e foi substituída na comparação por uma passagem de 428 frames. Houve quatro frames acima de 50 ms nas séries completas, concentrados nas primeiras passagens. As amostras na rodada repetida registraram 1.832,5–2.374,7 MiB de RAM residente durante o jogo e 230,4 MiB de VRAM dedicada. A revisão anterior serviu de referência para avanço e acertos, sem benchmark de frametime equivalente. [Repetição](../.logs/sword-sweep-group-repeat/client.log) · [Memória do processo](../.logs/sword-sweep-group-repeat/process-memory.csv)

## Configuração e diagnóstico

Os parâmetros ficam em `<mundo>/serverconfig/towerofentropy-combat-server.toml`, na seção `[swordSweep]`. Os valores da configuração anterior que foram ajustados manualmente são migrados uma vez para as novas chaves aplicáveis. Em uma cópia de teste, acrescente `-PtoeSwordSweepTrace -PtoeSwordSweepDebug` ao comando de inicialização para registrar o diagnóstico. A trilha amarela indica pontas e posições do avanço, o vermelho amostra a lâmina ativa, o azul indica os extremos da hurtbox e o verde marca dano.

Use **F3+B** junto ao overlay para comparar a caixa física do mob com a hurtbox. O cliente habitual foi conferido até o menu com Polymesh, Embeddium, Oculus e Fantasy Foundation. O hash de `options.txt` e de `New World/level.dat` permaneceu igual. A aprovação manual permanece pendente. [Menu habitual](../.logs/sword-sweep-playable-final-title.png) · [Log habitual](../.logs/sword-sweep-playable-final.log)

Para reverter, restaure o delta desta etapa em `CombatController.java`, `CombatMove.java`, `CombatConfig.java`, `CombatConfigMigration.java`, `AttackMotionRules.java`, `SwordTargeting.java`, `ClientAttackMotion.java`, `LocomotionController.java`, `RpgEvents.java` e `build.gradle`, e retire `SwordSweep.java`. Preserve as alterações locais anteriores nos arquivos compartilhados.
