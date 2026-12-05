# D011 — Combate, equipamento, coleta e masmorras

Inicie a instância habitual `minecraft/run` com `scripts/gradle.ps1 runClient --offline`, a partir de `minecraft`. A revisão é carregada por padrão e aguarda aprovação manual.

## Teste manual

- Abra **Atributos** no inventário para conferir o ganho por ponto em cada linha. Os coeficientes vêm da sincronização do servidor. Capacidade e Recuperação usam Fúria, Estamina ou Mana conforme a classe. **Títulos** fica acima do painel do personagem.
- No Arqueiro, equipe o arco no slot dedicado e saque a arma com Tab, o atalho padrão. O botão esquerdo conserva o disparo rápido. Segure o botão direito para mirar e ver a barra de carga. Solte para disparar. A configuração padrão atinge carga máxima em 25 ticks. Dano-base e custo sobem linearmente de ×1 a ×2. São 10 a 20 pontos de Estamina com a configuração padrão. Teste uma esquiva durante a mira e confira se nenhum disparo foi criado.
- No Mago, equipe o grimório no slot dedicado. Saque a arma e conjure com o botão esquerdo. O livro fica na mão esquerda e usa o novo ícone no inventário. A conjuração reaproveita `punch_cross`. O projétil parte próximo à mão direita, usa a mira, conserva a colisão e é descartado a até aproximadamente 99 blocos da origem. Essa é a configuração de alcance, que depende de trechos carregados e sem obstáculos.
- No Guerreiro, equipe o escudo e compare as poses de descanso, bloqueio, corrida e rolamento. O escudo compacto usa a geometria e o compositor de estandartes do Minecraft com transformações próprias e textura original de madeira, ferro e bronze para o escudo sem estandarte. A placa em terceira pessoa passa de 12 × 22 para 9,6 × 12,1 unidades de modelo. A defesa usa os valores anteriores. Foram consultados pacotes como [LowShield](https://modrinth.com/resourcepack/lowshield). Nenhum recurso desse pacote foi incorporado.
- Corte uma árvore natural pela base com machado. A busca anterior de troncos conectados foi reativada, com limite padrão de 256 blocos e sem carregar chunks. Ela exige copa natural e protege posições rastreadas como colocadas por jogadores. A quebra de cada tronco usa a rotina padrão de loot, durabilidade e proteção. Picareta, pá e enxada continuam trabalhando um bloco por vez. O trabalho por ciclo permanece igual e o tempo base passa de 29 para 23 ticks na picareta e de 17 para 14 nas demais ferramentas. Ajuste `gathering.gatheringDurationScale` na configuração do servidor para alterar essa proporção.
- Entre no Pântano Esquecido e no Arquipélago Afogado. Verifique mortos-vivos em áreas expostas, compare com o Overworld e confira o dano de fogo comum. O gancho atua na consulta de exposição solar do Minecraft para mobs nas dimensões temporárias. O reforço de spawn de superfície faz 12 tentativas por chamada a cada 10 ticks com limite de 16 expostos. A busca continua limitada por jogador, pela borda e por chunks em simulação.

## Escopo e reversão

Posições colocadas antes da introdução do registro global podem depender das proteções estruturais existentes e do histórico individual do D010. A proteção solar cobre mobs que usam a rotina vanilla. Dependências com implementação solar própria precisam de teste específico.

A meta de dobrar a população da D008 exige contagens em seeds e condições equivalentes. A cadência corpo a corpo, o painel de atributos finais e os sete afixos pendentes da D010 continuam em aberto.

Use um mundo descartável para teste. Para reverter, encerre o cliente e use os arquivos da revisão anterior. Use uma cópia anterior do mundo caso precise restaurar o estado salvo.

## Validação

O perfil `-PtoePlacementTest -PtoeD011Qa -PtoePlacementShaders -PtoeExternalStage=5 -PtoeCuriosBelt -PtoePlacementElytra` executa o teste em `run-placement-qa`. As capturas são gravadas em `run-placement-qa/screenshots`. A verificação de alcance usa uma pista carregada no mundo descartável e não altera o carregamento de projéteis em produção.

A pista registrou 97,08 blocos para o arco rápido e 99,00 para o projétil do grimório. No teste do machado, a árvore de quatro troncos caiu no fim da ação e consumiu quatro pontos de durabilidade. Os scripts separados passaram em 60 regras de combate e 109 verificações de esquiva.

| Dimensão | Seed | Expostos ao céu | Cobertos ou submersos |
| --- | ---: | ---: | ---: |
| Pântano Esquecido | `6407646868701867942` | 1 | 43 |
| Pântano Esquecido | `7503968456560720049` | 0 | 24 |
| Pântano Esquecido | `6950717178759578354` | 1 | 21 |
| Arquipélago Afogado | `-1234945667329894137` | 0 | 97 |
| Arquipélago Afogado | `-7738318778249092114` | 1 | 98 |

O QA confirmou o bloqueio da consulta solar e a ignição comum nas duas dimensões. O controle do Overworld confirmou combustão solar. As contagens de população foram feitas no entorno do jogador após a entrada e usam seeds distintas da referência da D008. O objetivo de população segue em aberto. Falta validar respawn após limpeza, explorar as outras dimensões e medir o impacto com um benchmark controlado.

A captura frontal da conjuração ainda não mostra o grimório com clareza. O ícone, a aceitação no slot e a conjuração por esse slot passaram. O dano em um alvo próximo com disparo rápido e a identificação imediata do segundo clipe da espada tiveram resultados intermitentes entre rodadas do QA. A pista confirmou o alcance do disparo rápido, e o QA confirmou o custo, o multiplicador e o cancelamento da carga.

O cliente habitual carregou os recursos atualizados e chegou ao menu em 71,686 segundos segundo o ModernFix. Nenhum save pessoal foi aberto. O hash de `options.txt` permaneceu igual. O Oculus regravou apenas o comentário com o horário em `oculus.properties`, verificado pelo hash original após normalizar esse comentário. As imagens do QA têm 1280 × 720 pixels.

## Arquivos principais

- `CombatInput`, `ActionNetwork`, `RpgBow`, `BowVisual` e `PlayerRendererR3` implementam entrada, carga, disparo e visual de ambas as armas à distância.
- `EquipmentSlots`, `ClassEquipment`, os modelos do grimório e os recursos de escudo ligam os itens ao inventário e à renderização.
- `BuildAttributesScreen`, `ClientRpg`, `ArcaneInventory`, `ArcaneHud` e as traduções descrevem os atributos e apresentam os controles.
- `Gathering`, `ConnectedGathering`, `PlacedTimber` e `RpgConfig` ajustam os ciclos e protegem troncos colocados.
- `DungeonSurfaceSpawns`, `TemporaryDimensions` e `coremods/dungeon_sun.js` aplicam as mudanças de população e luz solar. `D009Qa` e `TemporaryDimensionQa` contêm as verificações em jogo.
