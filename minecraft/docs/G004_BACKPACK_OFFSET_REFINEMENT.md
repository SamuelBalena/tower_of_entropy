# G004.10 — Distância da mochila no Polymesh R3

O attachment continua na junta animada do torso. Na rota do R3, a distância local passou de 0,39 para 0,28125 bloco com o torso livre. O ajuste usa a face do modelo original do Sophisticated Backpacks 3.26.22.2264, situada três pixels de modelo à frente do centro e renderizada em escala 0,65.

Um peitoral de armadura acrescenta um pixel de folga. A planagem sem peitoral de armadura acrescenta meio pixel. Capacetes, calças e botas deixaram de acionar a compensação. A rota de renderização vanilla/CPM conserva os offsets nativos do Sophisticated Backpacks e cobre os equipamentos que o R3 ainda não renderiza.

Na pasta `minecraft`, rode `.\scripts\gradle.ps1 runClient --offline`. Em um mundo descartável, escolha uma classe, confira a mochila equipada em terceira pessoa de lado e compare com botas, peitoral e Elytra. A mochila continua no índice persistido 35 e abre com B. A mudança é local ao renderizador e dispensa migração. Para reverter, restaure somente a expressão de posicionamento anterior, `player.isFallFlying() || hasArmor(player) ? -.45 : -.39`, no método `backpack` de `PlayerRendererR3` e reinicie.

As suítes independentes passaram 60 verificações de combate, 104 de rolamento e 43 de movimento. A folga durante as dobras do torso, com peitoral e durante a planagem precisa de aprovação visual.

O cliente habitual compilou e iniciou fora do sandbox após uma falha de acesso ao cache dentro dele. O log de `minecraft/run` registrou Forge 47.4.28, os modelos R3, Sophisticated Backpacks, o pack da Elytra e o Fantasy Foundation. O ModernFix registrou 44,535 s de inicialização nesta passagem com GTX 1050 Ti. Esta amostra é uma verificação de abertura do cliente, sem comparação de desempenho.

O QA separado registrou 43 verificações aprovadas e uma falha em framebuffer de 1280 × 720. Passaram a concessão inicial de mochila e lanterna, abertura por B, desenho da mochila e planagem com mochila. A falha foi `five_combat_impact_windows_survive_damage`. A relação com a revisão anterior não foi medida. [Log](../run-placement-qa/logs/latest.log) · [Mochila equipada](../run-placement-qa/screenshots/external-qa-worn.png) · [Planagem](../run-placement-qa/screenshots/external-qa-elytra.png)

## Auditoria inicial de RPG008, RPG009 e ART003

O projeto usa `RpgData` e `RpgNetwork` para classe persistente e sincronização, `RpgEvents` para kits, recursos e defesas, `EquipmentSlots` para os slots especializados e `EffectiveEquipment` para a arma efetiva. `RpgBow` aplica o custo de Estamina e o multiplicador de DEX no disparo. `R3Armor` adapta a malha vanilla às juntas do R3, mantendo a seleção de textura e as camadas de tingimento, trim e glint da `HumanoidArmorLayer`. O escopo de novos modelos inclui o encaixe dessas malhas antes da entrega.

| Candidato | Resultado da triagem documental |
| --- | --- |
| [Actually 3D Equipment](https://modrinth.com/resourcepack/3d-equipment/version/VWdKm3Nx) | CC BY 4.0. O ZIP r1.0-beta1 declara formato base 63 e contém 108 arquivos de modelos de item. A versão lista Modefite, Entity Texture Features, Puzzle e Entity Model Features como dependências. A seleção de modelos legíveis pelo Forge 1.20.1 sem esses componentes segue pendente. |
| [Actually 3D Flowers & Plants](https://modrinth.com/resourcepack/actually-3d-plants/version/nSe6QlmI) | CC BY 4.0. O ZIP 1.1 marcado para 1.20.1 no catálogo declara formato base 55 e intervalo 34–81. A compatibilidade dos modelos individuais com o formato 15 do Minecraft 1.20.1 permanece em aberto. |
| [Fantasy Armor](https://modrinth.com/mod/fantasy_armor) | Modelos 3D, dependência de GeckoLib e licença ARR. A extração de malhas e texturas requer autorização da origem. |
| [Immersive Armors](https://modrinth.com/mod/immersive-armors) | Lista Forge e 1.20.1 com GPL-3.0-only. A auditoria de cada arquivo de arte e a compatibilidade com o R3 seguem pendentes. |
| [3D Potion](https://modrinth.com/resourcepack/3d-potion), [Slib’s 3D Books](https://modrinth.com/resourcepack/slib-3d-books) e [Fresh Food](https://modrinth.com/resourcepack/fresh-food) | Licença ARR na listagem de cada autor. A extração para distribuição requer autorização da origem. |
| [Iron’s Spells ’n Spellbooks](https://modrinth.com/mod/irons-spells-n-spellbooks/version/cBUZsds9) | O JAR 1.20.1-3.16.4 declara ARR, Forge 47.4.0+, Player Animator 1.0.2-rc1+1.20 ou superior, GeckoLib 4.8.2 ou superior, Curios 5.14.1+1.20.1 ou superior e Iron’s Lib no intervalo `[1.20.1-2,1.20.1-3)`. A [documentação da API](https://iron.wiki/developers/) descreve a integração via Maven. A compatibilidade em jogo e a contenção do conteúdo externo estão pendentes. |

Esta alteração entrega o ajuste da mochila. Equipamentos exclusivos, personalização do resultado de crafting e ferraria, os 15 conjuntos, expansão de armas, Mana integrada, conjuração e cobertura 3D continuam pendentes. A revisão de candidatos é parcial e nenhuma versão externa nova foi fixada nesta alteração.
