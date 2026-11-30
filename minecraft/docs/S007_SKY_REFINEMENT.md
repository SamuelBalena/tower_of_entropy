# S007 — Refinamento do Fantasy Sky

A atmosfera aprovada continua sendo a base do céu. O fundo cósmico anterior usava ondas senoidais que apareciam como listras paralelas. O refinamento usa uma textura original de 512×512, com regiões irregulares de nebulosa e uma concentração galáctica difusa. Os três canais armazenam densidade das nebulosas, concentração galáctica e pigmento.

A projeção usa a direção do mundo no hemisfério visível. Uma amostra filtrada é suficiente nos fragmentos com contribuição cósmica. O efeito perde intensidade no horizonte, sob chuva e com o sol alto. O crepúsculo preserva a transição quente junto ao sol e aprofunda o violeta azulado nas regiões mais altas. O cálculo fica atrás das nuvens, aurora, estrelas e discos celestes. A geometria, a composição e os parâmetros de iluminação das nuvens conservam seus arquivos anteriores.

Em **Shader Packs → Fantasy Foundation → Céu de Fantasia**, permanecem os controles de céu cósmico, nebulosas, faixa galáctica e intensidade cromática. O ZIP habitual é preparado pelo `runClient`. O ZIP anterior fica em `.logs/fantasy-refinement/baseline/` para comparação.

Arquivos do céu envolvidos na revisão incluem `shaders/lib/fantasy_sky.glsl`, `shaders/shaders.properties`, `shaders/textures/fantasy/cosmos.png` e os metadados de filtragem. O gerador original do mapa e das texturas de folhas fica em `validation/tree-sky/bake-refinement.cjs`. [Referência de texturas personalizadas do Iris](https://shaders.properties/current/reference/buffers/custom_textures/)

## Desempenho

GTX 1050 Ti, Equilibrado, janela real de 1280×720, render 8 e simulação 5, com VSync desligado. Cada cena teve 240 ticks de aquecimento e 360 de medição, com uma repetição por variante.

| Cena | FPS anterior → refinado | 1% low | Médio / P95 / P99 anterior, ms | Médio / P95 / P99 refinado, ms | Pico de VRAM global |
| --- | ---: | ---: | ---: | ---: | ---: |
| Céu estrelado | 162,1 → 164,7 | 105,9 → 120,5 | 6,17 / 7,79 / 8,18 | 6,07 / 7,58 / 7,96 | 1388 → 1430 MiB |
| Floresta ao amanhecer | 87,7 → 87,8 | 73,2 → 73,2 | 11,40 / 12,65 / 13,19 | 11,39 / 12,76 / 13,44 | 1535 → 1547 MiB |

O FPS médio ficou próximo nas duas cenas. O P99 caiu na vista estrelada e subiu cerca de 0,26 ms no amanhecer. Esta rodada mede quadro inteiro e VRAM global. [Dados brutos](../.logs/fantasy-refinement/benchmarks.csv)

A comparação visual inclui amanhecer, dia, entardecer, início da noite, meia-noite e duas vistas altas durante uma rotação de 66°. O cliente habitual abriu com o ZIP final, Oculus e Embeddium ativos e DH ausente. [Capturas pareadas](../.logs/fantasy-refinement/compare.html) · [Log do cliente jogável](../.logs/fantasy-refinement/playable-final.log)
