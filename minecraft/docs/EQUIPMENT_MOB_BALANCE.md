# Combate contra hostis e fauna do Overworld

O ajuste entra em vigor por padrão com `scripts/gradle.ps1 runClient --offline` na pasta `minecraft`.

## Hostis

| Nível do inimigo | Bônus de vida | Bônus de dano corpo a corpo e por projéteis |
| --- | ---: | ---: |
| 1 | 20% | 12% |
| 30 | 24,9% | 15,9% |
| 60 em diante | 30% | 20% |

Os bônus multiplicam os valores já calculados pelo nível e pela raridade da criatura. A vida atual de criaturas de saves anteriores conserva a mesma fração da vida máxima quando elas voltam a carregar. Guardiões de masmorra e bosses conhecidos ficam fora do ajuste. Os bônus iniciais podem ser ajustados pela configuração RPG do servidor, em `hostileEquipmentHealthBonus` e `hostileEquipmentDamageBonus`.

## Fauna

As categorias pacíficas naturais do Overworld têm o dobro da capacidade nos limites global e por jogador. Por exemplo, os limites de animais terrestres e ambiente passam de 10 para 20 e de 15 para 30. Os animais persistentes passam a ter duas janelas de spawn por intervalo de 400 ticks. Biomas, grupos, substrato e regras de spawn continuam determinando a população observada. Os limites dos monstros e de outras dimensões seguem os valores anteriores.

Para testar manualmente, use um mundo descartável, compare o combate contra um hostil comum com o mesmo equipamento e observe a fauna em terreno natural. Para reverter os bônus de combate, zere os dois valores em `serverconfig/towerofentropy-rpg-server.toml` no mundo e reinicie. Para reverter o limite da fauna, remova a entrada `towerofentropy_overworld_passive` de `META-INF/coremods.json` e reinicie.

O QA descartável confirmou o bônus de vida e ataque no zumbi de nível 60, a fração de vida preservada, o recarregamento sem duplicação e a vaca de controle. O log do spawner registrou ambiente 15 → 30, axolotes e criaturas aquáticas 5 → 10, fauna aquática de ambiente 20 → 40 e monstros 70 → 70. O número de animais presentes depende do mundo e do tempo de simulação.
