# UI004.1 — Inventário e estrutura de equipamento

`ArcaneInventory` reaproveita `InventoryScreen` e `InventoryMenu`, incluindo a fabricação 2×2, o livro de receitas, os cliques e a sincronização de recipientes. O painel ao lado mostra vida atual/máxima, armadura, nível e XP atual/necessário no nível. O restante usa o atlas Fantasy Arcane e o renderizador de personagem que o inventário já usa.

| Posição | Índice nativo | Comportamento |
| --- | ---: | --- |
| Cinco slots rápidos | 0–4 | Seleção por roda, teclas 1–5 ou pick block |
| Arma | 5 | Área de reserva. Mova a arma ou use 1–5 sobre o slot para colocá-la na mão principal |
| Picareta, machado e enxada | 6–8 | Três posições dedicadas no painel de ferramentas |
| Pá | 9 | Quarta posição do painel de ferramentas |
| Escudo | Mão secundária | Usa a mão secundária real, inclusive o atalho de troca entre mãos |
| Mochila | 10–35 | 26 posições sem designação |

O painel reaproveita posições existentes e mantém a capacidade total de 36 posições mais a mão secundária. As posições dedicadas têm finalidade e rótulo próprios e preservam a flexibilidade de armazenamento dos índices vanilla. Um item de save antigo continua no índice original. Ele pode ser retirado, trocado ou guardado de novo. A mão secundária continua aceitando os itens que o Minecraft já permite. O criativo segue com sua tela habitual.

Para integração futura, `inventory/QuickSlots.java` centraliza os índices de arma e de ferramentas. Um sistema de mineração pode consultar esses índices para escolher a ferramenta e usar o fluxo servidor já previsto para a quebra. Esta entrega conserva as regras de equipamento, consumo, combate e mineração existentes.

A instalação consiste nos arquivos do próprio mod, sem migração de NBT. Reverter o código devolve o layout original e os nove índices selecionáveis. As pilhas ficam nos mesmos índices nativos. Faça a reversão com o cliente fechado.

## Validação

Usei no `runClient` habitual uma cópia da seed 42 produzida pela UI002 com itens nos nove índices. A poção no índice 5 permaneceu disponível no primeiro acesso. Mudei os cinco itens de arma e ferramentas pelo mouse e retirei e recoloquei o escudo. O servidor confirmou os seis destinos. A reabertura manteve a arma, o escudo e as quatro ferramentas. Também foram registrados fome baixa, cooldown da pérola, morte e respawn. [Inventário legado](../.logs/ui004/inventory-legacy.png) · [Inventário equipado](../.logs/ui004/inventory-equipped.png) · [Reabertura](../.logs/ui004/inventory-reopened.png) · [Cooldown](../.logs/ui004/pearl-cooldown.png) · [Respawn](../.logs/ui004/respawn.png)

O livro de receitas usa a visualização nativa. Em uma GUI estreita, ele abre sozinho. Em uma GUI larga, fica ao lado do inventário com os dois painéis inteiros. [Livro em 1280 × 720](../.logs/ui004/recipe-compact-final.png) · [Livro lado a lado em 1280 × 480](../.logs/ui004/recipe-wide-final.png)

O `level.dat` do save existente, `options.txt`, as preferências do Oculus e o ZIP do Fantasy Foundation mantiveram o mesmo SHA-256. A fixture foi arquivada fora da lista de mundos depois da validação. [Preservação](../.logs/ui004/preservation.json) · [ZIP com as 18 capturas](../.logs/ui004/UI002.1-UI004.1-capturas.zip)

A transformação não toca na renderização do Polymesh R3. A captura do inventário confirma o modelo com equipamento. O log também registrou o timeout intermitente do registro de locomação do CPM já presente na UI002. A homologação desta etapa se limita à interface e à integração de seus slots. [Log da UI002](../.logs/ui002/client-final.log) · [Log da UI004.1](../.logs/ui004/client.log)

## Arquivos

- `client/ui/ArcaneInventory.java` organiza e desenha a tela. A classe ajusta posições de slots somente enquanto a tela está aberta.
- `client/ui/ArcaneGraphics.java` reaproveita o atlas na moldura compacta. `ArcaneTheme` ajusta a largura da hotbar.
- `client/ui/ArcaneHud.java`, `PlayerResources.java`, `PlayerHotbar.java`, `HudData.java`, `ClassResource.java` e `HudDiagnostics.java` implementam a HUD compacta e a demonstração de recursos por classe.
- `inventory/QuickSlots.java`, `coremods/quick_slots.js` e `META-INF/coremods.json` integram a seleção, os atalhos e a largura do livro à versão 1.20.1.
- `assets/towerofentropy/lang/en_us.json` e `pt_br.json` traduzem o painel e as dicas. Este documento, a página UI002.1 e os roadmaps registram a entrega.
