# W003 — Refinamento de folhagem e floresta

A versão jogável atual usa o [Color Lock](W003_COLOR_LOCK.md). Este relatório preserva a referência anterior.

As seis famílias conservam os dados de tronco, altura, galhos, copa e raízes nos 12 exemplares de referência. A galeria mantém uma variação verde e exibe vermelho, dourado, violeta, lilás, perolado, grafite, rosa, laranja, azul, turquesa e magenta nas outras onze. As onze texturas têm paleta própria de 16×16 com recorte, sem cor de folhagem aplicada pelo bioma. As folhas usam a mesma classe de vento e sombras do Fantasy Foundation.

| Região | Paleta |
| --- | --- |
| Florestas e bosques claros | Pérola, rosa, âmbar, vermelho e laranja |
| Florestas escuras | Grafite, ameixa, lilás e magenta |
| Taigas e bosques frios | Azul, turquesa, pérola e lilás |

O preset W003 aplica uma feature de decoração aos biomas listados nas tags `forest_palette_*`. Ela recolore folhagens vanilla existentes em manchas de aproximadamente 38 blocos, conservando distância ao tronco, persistência e estado de água. Uma parte das manchas mantém a vegetação original. A passagem lê uma faixa de até 18 blocos por coluna do chunk focado e usa o seed e as coordenadas para escolher as cores. As árvores-modelo receberam mais tentativas de posicionamento nas famílias comuns. A raridade da ancestral permanece na configuração anterior.

As mudanças ficam em `TreeFoundation.java`, `ForestPaletteFeature.java`, nas features, modificadores e tags W003, nos recursos dos sete novos blocos de folhas e no mapeamento de vegetação do shader. O processo roda na geração de chunks. Trate a transição entre manchas e entre chunks de versões diferentes como um ponto de revisão visual.

Crie um mundo descartável com **Fundação de Árvores (W003)** para avaliar a distribuição. A seed 42 tem um ponto de comparação perto de X 154, Z 46. Use `/toe_tree_gallery` em um mundo plano descartável, em Criativo com comandos, para comparar a forma e cor das doze árvores. Chunks já salvos conservam os blocos de folhagem que continham. Os quatro IDs originais recebem as texturas revisadas mesmo nesses chunks.

Na amostra da floresta escura da seed 42, o número de blocos de folhas coloridas passou de 677 de 14.516 para 13.629 de 14.755 em 25 chunks completos. É uma amostra de um único ponto da W003, concentrada em uma região selecionada para comparação.

## Desempenho da floresta

Janela real de 1280×720, GTX 1050 Ti, render e simulação a 12 chunks, mesmo ZIP S007, horário 6000, tempo limpo e câmera no mesmo ponto. A cópia do W003 anterior recebeu as texturas históricas via resource pack. Houve uma execução de cerca de 18 segundos por variante.

| W003 | FPS médio | 1% low | Médio / P95 / P99, ms | RAM residente / VRAM pico | MSPT |
| --- | ---: | ---: | ---: | ---: | ---: |
| Anterior | 53,1 | 32,6 | 18,84 / 22,14 / 25,06 | 1624 / 1831 MiB | 7,74 |
| Refinada | 55,2 | 34,9 | 18,12 / 21,22 / 23,17 | 1499 / 1892 MiB | 6,47 |

O resultado mostra desempenho próximo com cerca de 61 MiB a mais de VRAM global no recorte medido. A abertura de mundo novo da seed 42 durou 36,6 s nesta execução, ante 35,1 s na rodada histórica da W003. Os tempos incluem a preparação do spawn e o carregamento no cliente. A medição por chunk e a avaliação de outras florestas ficam para ensaios adicionais. [W003 anterior](../.logs/fantasy-refinement/forest-old-reopen.log) · [W003 refinada](../.logs/fantasy-refinement/forest-palette-reopen.log)

## Galeria

O teste final colocou 12 de 12 árvores. Na comparação de duas cópias da galeria ao meio-dia, com o mesmo shader e as texturas históricas no controle, a média foi de 118,1 para 118,3 FPS. O 1% low passou de 75,5 para 79,4 FPS. O quadro médio / P95 / P99 passou de 8,47 / 10,01 / 10,85 ms para 8,45 / 9,70 / 10,33 ms. A média ficou próxima ao limite de 120 FPS dessas sessões, com uma execução por lado. [Capturas pareadas](../.logs/fantasy-refinement/compare.html)
