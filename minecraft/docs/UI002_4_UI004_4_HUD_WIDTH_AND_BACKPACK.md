# UI002.4 + UI004.4 — Largura da HUD e mochila equipada

`PlayerResources` aumentou a largura lógica das barras de vida e fome de 76 para 108 unidades e reduziu a altura de 17 para 15. `ArcaneHud` usa até 19% da largura disponível para manter a escala semelhante e dar espaço ao comprimento adicional. Os ícones, o preenchimento, a ausência de números e a barra condicional de classe continuam no mesmo fluxo.

`ArcaneInventory` aplica um passo de 18 unidades à malha principal. Arma, escudo e mochila ficam na primeira linha sob o retrato. As ferramentas ocupam a linha seguinte e se alinham às colunas do armazenamento ao lado. Os 25 espaços comuns formam um retângulo de 5 × 5. A fabricação 2 × 2 e sua saída única ficam acima. Character conserva vida, armadura, nível e XP, e a hotbar conserva cinco slots.

Um dos dois índices de reserva voltou ao armazenamento comum. O índice nativo 35 passou a equipar exclusivamente o item `towerofentropy:backpack`. A filtragem de `BackpackSlot` e `coremods/quick_slots.js` vale no cliente e no servidor. As buscas de coleta e reposição automática ignoram esse índice. Itens já salvos nele permanecem acessíveis para retirada. O NBT e o protocolo continuam nativos.

`TowerOfEntropy` registra a mochila. O sprite de slot e a textura do item são gerados por `validation/arcane-hud/bake.ps1`. Foram adicionados o modelo, as traduções e a receita de sete couros e uma linha na bancada. A mochila é equipável e persistente. A implementação não atribui capacidade extra nem um contêiner ao item.

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient` e abra o inventário de sobrevivência com **E**. A receita segue o padrão `LSL / L L / LLL`, onde **L** é couro e **S** é linha. Criativo mantém sua tela nativa. Para reverter só o layout de um mundo que já contém mochilas, preserve o registro do item. Para voltar integralmente à versão anterior, use uma cópia do mundo anterior à introdução da mochila.

## Verificação no cliente habitual

- Em 1280 × 720, a amostra horizontal do preenchimento rubi cheio passou de 147 para 211 pixels. Conferi dia, noite, terceira pessoa e F1. HUD e inventário foram capturados em 854 × 480, 1280 × 720 e 1600 × 881. [Dia](../.logs/ui004-4/day.png) · [Noite](../.logs/ui004-4/night-low.png) · [Inventário em 854 × 480](../.logs/ui004-4/inventory-854.png)
- Retirei cobre legado do índice 35, movi-o à grade comum e tentei colocá-lo de volta. O slot permaneceu vazio. Equipei, retirei e recoloquei a mochila. Também retirei e recoloquei arma, escudo e quatro ferramentas. O servidor integrado confirmou os destinos. [Slot vazio](../.logs/ui004-4/backpack-empty.png) · [Mochila equipada](../.logs/ui004-4/backpack-equipped.png)
- O crafting 2 × 2 produziu quatro tábuas em uma única saída. Salvar e reabrir manteve a mochila equipada e o cobre na grade. O `level.dat` existente, `options.txt`, a configuração do Oculus e o ZIP do shader mantiveram os hashes originais. [Crafting](../.logs/ui004-4/crafting-result.png) · [Mundo reaberto](../.logs/ui004-4/world-reopened.png) · [Log](../.logs/ui004-4/client.log) · [Hashes](../.logs/ui004-4/preservation.json) · [ZIP com 16 capturas](../.logs/ui004-4/UI002.4-UI004.4-capturas.zip)

A verificação usa servidor integrado. Esta revisão não inclui nova medição de FPS.
