# W003 — Tree Foundation

Para a paleta jogável mais recente, consulte o [refinamento de folhagem e floresta](W003_FOLIAGE_REFINEMENT.md).

O preset **Tower of Entropy — Fundação de Árvores (W003)** usa uma cópia byte a byte dos parâmetros geográficos da W001.1. O filtro de posição limita as features à configuração W003 no Overworld. Os modificadores de bioma acrescentam árvores em baixa densidade, depois da vegetação vanilla. A criação e o posicionamento usam o RNG de worldgen.

| Família | Duas variações | Distribuição experimental |
| --- | --- | --- |
| Carvalho natural | Troncos e copas de tamanhos diferentes com folhagem verde | Floresta e planície |
| Bordo | Vermelho e dourado | Florestas de bétula |
| Ametista | Violeta e lilás | Floresta escura |
| Salgueiro | Copas largas, cipós e raízes superficiais | Rios e pântanos |
| Pinheiro silvestre | Coníferas mais baixas ou altas com copas em camadas | Taigas selecionadas |
| Ancestral | Tronco 2×2, galhos e raízes superficiais | Bosques escuros e bétulas antigas, rara |

As doze Configured Features usam TreeConfiguration, troncos, copas e decoradores nativos. O decorador reaproveitado pelo salgueiro e ancestral coloca raízes só sobre solo e ao lado do tronco. Quatro folhas próprias usam texturas originais de 16×16, modelo recortado, classe vanilla de folhas, tags e loot de tesoura ou Toque Suave. As mudas dessas espécies ficam para uma etapa posterior. O Fantasy Foundation identifica as folhas na mesma classe de material das folhas vanilla.

Os IDs de bloco são `towerofentropy:maple_red_leaves`, `towerofentropy:maple_gold_leaves`, `towerofentropy:amethyst_leaves` e `towerofentropy:lilac_leaves`. O preset está registrado como `towerofentropy:tree_foundation`.

## Acesso

Crie um mundo plano descartável no cliente habitual, em Criativo com comandos habilitados. Em terreno livre, execute `/toe_tree_gallery`. O chat mostra a primeira fileira. As famílias seguem a ordem da tabela, em fileiras espaçadas de 24 blocos, com duas árvores por fileira. Use os comandos vanilla de tempo e clima para ver a galeria de dia, à noite e com vento. Para testar distribuição natural, crie outro mundo com o preset W003.

Os presets Normal, W001 e W001.1 continuam disponíveis. Para encerrar a avaliação de geração, escolha um deles em outro mundo. Preserve o mod e os registros de folhas enquanto houver saves que os utilizem.

O ensaio em mundo plano criou as 12 árvores previstas e registrou a galeria em 1280×720. As capturas diurnas e noturnas ficam em `.logs/tree-sky/compare.html`.

Os três mundos de QA das seeds 42, 123456789 e −8675309 foram criados e salvos. A auditoria de 841 chunks completos da seed 42 encontrou 4743 blocos das quatro folhas registradas. As janelas auditadas das outras seeds não continham essas folhas coloridas. Na repetição da seed 42, 2944 das 3022 folhas coloridas da primeira execução reapareceram no mesmo bloco e com a mesma espécie nos chunks em comum. A auditoria compara saves após a simulação e a exploração, então o resultado ainda deixa em aberto a igualdade exata no momento da geração. Em uma cópia de save antigo, a folha de bordo soltou o próprio bloco com tesoura e decaiu sem tronco.

## Floresta de referência

O ensaio reabriu duas cópias da seed 42 e manteve a mesma câmera no ponto X 154,5, Y 100, Z 46,5, horário 6000, céu limpo e ZIP S007. Usou janela de 1280×720 na GTX 1050 Ti, render e simulação a 12 chunks, VSync desligado e cerca de 18 segundos por variante.

| Preset | FPS médio | 1% low | Quadro médio / P95 / P99, ms | RAM residente / pico de VRAM | MSPT |
| --- | ---: | ---: | ---: | ---: | ---: |
| W001.1 com árvores vanilla | 53,7 | 33,6 | 18,62 / 21,14 / 22,88 | 1421 / 1680 MiB | 6,61 |
| W003 com árvores adicionais | 54,2 | 32,8 | 18,44 / 21,94 / 24,55 | 1213 / 1677 MiB | 6,71 |

O FPS médio ficou próximo nas duas amostras, com P99 maior na W003. O TPS estimado pelo MSPT ao fim foi 20 nos dois casos. A criação e entrada no mundo seed 42 levaram 35,6 s na W001.1 e 35,1 s na W003, em uma execução por preset. Esse tempo inclui a preparação do spawn e o carregamento no cliente. A medição isolada por chunk, a travessia em movimento e a inspeção de fronteiras, vilas e encostas ficam para validação adicional. [Controle W001.1](../.logs/tree-sky/forest-control-final.log) · [Ensaio W003](../.logs/tree-sky/forest-w003-final.log)

As referências foram usadas para diversidade estrutural, convivência com a decoração vanilla e identidade de copa. A implementação usa recursos próprios e componentes nativos do Minecraft. [Regions Unexplored](https://modrinth.com/datapack/regions-unexplored) · [Oh The Biomes We've Gone](https://modrinth.com/mod/oh-the-biomes-weve-gone) · [Dynamic Trees](https://modrinth.com/mod/dynamictrees) · [Geophilic](https://modrinth.com/datapack/geophilic)
