# Refinamento arcano, mapa e exploração aérea

As duas referências de 1672 × 941 foram abertas e analisadas. A imagem do inventário orientou a malha 4 × 2 e o desenho das asas. A imagem do mapa orientou o painel cartográfico, a legenda e os controles. O terreno e a posição do jogador são dados reais do cliente.

- [Referência do inventário](references/ui/TOE_UI_Referencia_Inventario.png)
- [Referência do mapa](references/ui/TOE_UI_Referencia_Mapa.png)

## Interface e equipamento

O provedor anterior rasterizava Cormorant Garamond em tempo de execução. A combinação de glifos pequenos e transformações fracionárias deixava as hastes irregulares nas capturas. A fonte OFL continua na mesma família e agora tem um atlas RGBA pré-rasterizado com glifos normalizados e caracteres do português brasileiro. O script `validation/arcane-hud/bake-font.ps1` gera o atlas. A interface mantém as coordenadas clicáveis nativas e aplica escala visual de 78% a modelos e decoração de pilha nos slots personalizados.

A malha especial compartilha quatro coordenadas de coluna e molduras de mesmo tamanho. Os 28 espaços comuns continuam nos mesmos índices. O menu acrescenta asas no índice 49 e persiste o item como entrada 3 de `ForgeData.TowerOfEntropyExtraInventory`. Dados anteriores de 46–48 continuam legíveis. O protocolo Forge 15 exige o mesmo esquema nos dois lados.

Shift-click prioriza ferramentas, mochila, asas, mão secundária e arma principal conforme a classificação. Uma segunda espada pode ir para a mão secundária. O algoritmo deixa o equipamento existente no lugar. Shift-click saindo de um slot dedicado procura os 28 espaços comuns. O combate ativo ainda usa a arma selecionada na hotbar. As tags `towerofentropy:main_weapons`, `offhand_equipment`, `backpacks` e `wings` estendem a classificação. Uma futura aljava pode ser classificada na segunda tag.

## Cartografia

Pressione **M** para abrir e fechar, **Esc** para fechar, **R** para recentralizar. Arraste o mapa e use a roda para ajustar o zoom em torno do cursor. O minimapa e o mapa grande usam o mesmo cache e o mesmo sistema de coordenadas. Norte é −Z e leste é +X. A seta e a bússola seguem a convenção de rotação do Minecraft.

O minimapa usa uma textura de 144 × 144 com área visível de 128 × 128 amostras. O mapa expandido usa uma textura de 256 × 160. Ele combina materiais de superfície com sombreamento calculado a partir da altura dos blocos vizinhos. O marcador ativo é o jogador. O mapa escurece áreas desconhecidas.

O cache consulta chunks já recebidos pelo cliente e amostra até dois tiles de 16 × 16 blocos por tick. Ele limita RAM a 512 tiles por sessão e usa uma fila de IO com 64 entradas para ler ou gravar em `minecraft/run/toe-cartography`. Há até 8.192 posições de disco compartilhadas, com chaves de mundo, dimensão e coordenadas gravadas no arquivo. As colisões substituem o tile antigo. Chunks ainda carregados são reavaliados periodicamente.

## Exploração aérea e quedas

O mod concede uma Elytra no slot de asas no primeiro login de personagens com tempo de jogo zero, com um indicador persistente copiado no respawn. Personagens existentes podem equipar uma Elytra obtida normalmente. O peitoral fica armado. Manter a tecla de pulo por quatro ticks permite solicitar a planagem na descida. O servidor usa a validação, a física, os foguetes e o desgaste da Elytra vanilla. O Polymesh R3 ganha uma camada de Elytra condicionada ao estado sincronizado de planagem.

`safeFallBlocks` em `serverconfig/towerofentropy-jump-server.toml` começa em quatro. O ajuste acontece no evento Forge de queda normal e mantém o cálculo nativo dos modificadores. A auditoria de `SprintJump` encontrou um impulso horizontal e nenhum aumento de velocidade vertical. O código mantém a altura de salto existente.

## Teste manual e reversão

Em `minecraft`, execute `.scriptsgradle.ps1 runClient`. Use **E** em Sobrevivência, **M** para cartografia e a tecla configurada para pular para testar planagem com Elytra equipada. As preferências de HUD ficam em `run/config/towerofentropy-hud-client.toml`. Antes de voltar ao esquema anterior, transfira a Elytra do slot dedicado para o inventário comum ou para um baú, feche o cliente e faça uma cópia do save. O cache cartográfico fica fora do save e pode ser arquivado separadamente.

## Resultados de QA

O cliente Forge habitual carregou Fantasy Foundation e Polymesh R3. O servidor integrado confirmou a Elytra no novo slot junto ao peitoral, a persistência após reiniciar, o encaminhamento da segunda espada à mão secundária por Shift-click e o estado de planagem após segurar Espaço. As capturas foram feitas em janelas de 854 × 480 e 1280 × 720 e em fullscreen de 1600 × 900.

Um mundo novo de Sobrevivência, criado pela interface habitual, concedeu uma Elytra equipada. O servidor verificou a contagem inicial de uma unidade, o consumo de um foguete durante a planagem e a ausência de nova Elytra no respawn com `keepInventory=false`.

- [Comparação do inventário](references/ui/TOE_UI_Comparacao_Refinamento.png)
- [Comparação do mapa](references/ui/TOE_UI_Comparacao_Mapa.png)
- [Ampliação tipográfica antes e depois](../.logs/ui-refinement/font-before-after.png)
- [Planagem em terceira pessoa](../.logs/ui-refinement/flight.png)
- [Inventário em fullscreen](../.logs/ui-refinement/fullscreen-inventory.png)

Na plataforma de pedra, o jogador partiu de 20 pontos de vida e a regeneração natural ficou desativada. A vida restante foi medida pelo servidor.

| Queda (blocos) | 1 | 2 | 3 | 4 | 5 | 6 | 8 | 10 | 20 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Vida após pousar | 20 | 20 | 20 | 20 | 19 | 18 | 16 | 14 | 5 |

### Desempenho

GTX 1050 Ti, Fantasy Foundation, framebuffer de 1280 × 720, GUI de 427 × 240 e câmera fixa na costa. Cada linha agrega três passagens de cinco segundos, com dois segundos de aquecimento por passagem. Nas duas linhas do mapa expandido, a tela de mapa ficou aberta e o diagnóstico alternou o minimapa da HUD.

| Cenário | FPS | 1% low | Média (ms) | P95 (ms) | P99 (ms) | Quadros ≥33,3 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Costa sem minimapa | 81,66 | 67,87 | 12,246 | 13,527 | 14,028 | 0 |
| Costa com minimapa | 81,44 | 65,72 | 12,279 | 13,866 | 14,568 | 0 |
| Mapa aberto sem minimapa | 81,09 | 64,80 | 12,332 | 13,938 | 14,768 | 0 |
| Mapa aberto com minimapa | 81,19 | 65,62 | 12,318 | 14,143 | 14,815 | 0 |

Na costa, a diferença média observada com minimapa foi de +0,033 ms. Um instantâneo registrou 1.907,5 MiB residentes, 670 MiB de VRAM dedicada e 53 MiB de memória gráfica compartilhada. A cópia de QA acumulou 561 tiles e 631.125 bytes antes da última execução.

As medições isolam a presença do minimapa em cenas paradas. A comparação pareada com a revisão anterior, as medições de CPU e IO por tile e o benchmark durante planagem e entrada em novos chunks ainda precisam de coleta. Também seguem pendentes os modificadores de queda, colisão aérea, zoom e arraste em várias resoluções, e sincronização em servidor dedicado. Os controles M, Esc, roda, arraste e R foram exercitados em 1280 × 720.

## Arquivos da entrega

| Área | Pontos principais |
| --- | --- |
| Recursos gráficos | `assets/towerofentropy/font/arcane.json`, atlas `arcane_glyphs.png`, sprites e scripts `validation/arcane-hud/bake-*.ps1` |
| Inventário e HUD | `ArcaneInventory`, `ArcaneSkin`, `SlotItemScale`, `PlayerHotbar`, `EquipmentSlots`, `ExtraStorage`, `BackpackSlot`, `arcane_inventory.js` e `quick_slots.js` |
| Cartografia | `Cartography`, `SurfaceMap`, `WorldMapScreen`, `HudConfig` e traduções EN/PT-BR |
| Gameplay | `AerialExploration`, `GlideInput`, `PlayerRendererR3`, `SprintJump` e protocolo de `ActionNetwork` |

Os hashes SHA-256 de `New World/level.dat`, `options.txt` e `oculus.properties` permaneceram iguais aos registrados antes dos testes. Os dois mundos descartáveis e seus 955 tiles, somando 1.077.203 bytes, foram arquivados fora de `run/saves`. O Gradle concluiu `test runClient` com sucesso e informou `test NO-SOURCE`. A aprovação visual do desenvolvedor permanece pendente.

- [Capturas F2](../.logs/ui-refinement/TOE_Arcane_Refinement_Capturas.zip)
- [Log dos testes de planagem e queda](../.logs/ui-refinement/revised-runtime.log)
- [Log da concessão inicial e da revisão final](../.logs/ui-refinement/release-runtime.log)
