# RPG007.1–2 · Indicadores permanentes de criaturas

As barras anteriores usavam a criatura sob a mira, com uma busca adicional na direção da câmera. Os novos indicadores são desenhados no passe de renderização das criaturas. Um mob próximo e visível recebe nome localizado e barra mesmo com vida cheia, sem foco ou combate. O texto usa o Bold arcano, com cor de dificuldade no nível e sem sombra. A barra discreta tem preenchimento vermelho proporcional à vida atual.

`MobHealthBars` usa o topo da caixa atual da entidade e uma largura de 72% da caixa, com limites de 8 e 74 unidades do texto em mundo. Renderiza com profundidade e consulta a linha de visão da câmera a cada cinco ticks por criatura candidata. O cache de rótulos é local ao cliente. A largura independe da quantidade de HP.

Hostis, passivos e neutros implementados como `Mob` estão incluídos. Wither e Ender Dragon usam a apresentação de boss existente. As criaturas com nível territorial usam o nível sincronizado. Neutros sem atributos de RPG no Overworld recebem um nível persistente de apresentação pelo mesmo cálculo territorial, sem ajustar os atributos de gameplay. Onde o servidor não atribui nível, aparecem o nome e a vida. O bônus subterrâneo e a progressão existentes continuam valendo.

O alcance padrão é de 32 blocos. Para alternar ou ajustar o alcance, use `mobHealthBars` e `mobHealthBarRange` em `run/config/towerofentropy-hud-client.toml`.

As capturas exibem zumbi, esqueleto, creeper, aranha, vaca, porco, galinha, lobo e aldeão sem exigir foco. Os diferentes valores de largura aparecem nas criaturas pequenas e médias. [Hostis e passivos](../.logs/bow-radar-bench/screenshots/bow-idle-back-mobs.png) · [Cenário de estresse](../.logs/bow-radar-bench/screenshots/radar-fifty.png)

Para reverter, retire `MobHealthBars.java` e os deltas em `ClientRpg.java`, `HudConfig.java` e `RpgMobs.java`. A chave de apresentação adicionada a saves de desenvolvimento pode permanecer nos dados das entidades.
