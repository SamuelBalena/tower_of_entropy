# S007 — Fantasy Sky

Para a versão jogável mais recente, consulte o [refinamento do Fantasy Sky](S007_SKY_REFINEMENT.md).

O Fantasy Foundation agora aplica uma gradação localizada ao fundo atmosférico do Overworld. Durante o dia, o horizonte recebe ciano e o alto do céu ganha azul mais profundo. No crepúsculo, o lado voltado ao sol recebe pêssego e dourado e as demais direções passam por lilás. A noite revela uma faixa galáctica deformada e regiões difusas de índigo e magenta.

O cálculo usa a direção do céu no mundo e poucas oscilações escalares, sem textura ou passe adicional. O termo cósmico desaparece gradualmente conforme sobem o sol e a chuva. As imagens mencionadas no briefing não vieram no anexo acessível. A paleta e a composição seguem a descrição escrita.

O fundo atualizado entra no caminho principal antes da composição. O arquivo de nuvens, seus parâmetros e suas entradas de iluminação são os mesmos da versão aprovada. Os efeitos de aurora, estrelas, sol e lua continuam no caminho existente. As reflexões conservam o caminho atmosférico anterior.

O código novo fica em `shaders/lib/fantasy_sky.glsl`. O diff do ZIP envolve esse arquivo, `skydome.glsl`, `options.glsl`, `shaders.properties` e as traduções. A mudança independente em `block.properties` associa as folhas W003 ao material de vegetação.

Em **Opções de vídeo → Shader Packs → Fantasy Foundation → Céu de Fantasia**, estão a chave do céu cósmico e as intensidades das nebulosas, faixa galáctica e cor. Desligue o céu cósmico e defina a intensidade cromática como zero para recuperar o fundo anterior mantendo a integração das folhas W003. O ZIP anterior também fica em `.logs/tree-sky/baseline/`.

As capturas A/B em modo janela de 1280×720 estão em `.logs/tree-sky/compare.html`. A série mostra amanhecer, meio-dia, entardecer, início da noite, meia-noite, chuva e aurora em bioma nevado. As nuvens mantêm a mesma composição intrínseca nos pares examinados, e a aurora permaneceu legível na cena de referência. A análise em movimento fica para validação adicional.

## Desempenho

Perfil Equilibrado, GTX 1050 Ti, janela real de 1280×720, render 8, simulação 5 e VSync desligado. Cada cena usou 240 ticks de aquecimento e 360 de medição. A tabela registra uma execução por variante nas mesmas cenas.

| Cena | FPS anterior → S007 | 1% low | Quadro médio / P95 / P99 anterior, ms | Quadro médio / P95 / P99 S007, ms | Pico de VRAM global |
| --- | ---: | ---: | ---: | ---: | ---: |
| Céu estrelado | 166,3 → 162,0 | 126,3 → 122,4 | 6,01 / 7,08 / 7,70 | 6,17 / 7,03 / 7,55 | 1360 → 1376 MiB |
| Floresta ao amanhecer | 87,8 → 87,2 | 74,0 → 74,2 | 11,39 / 12,73 / 13,22 | 11,47 / 12,84 / 13,21 | 1424 → 1418 MiB |

O FPS variou −2,6% sob as estrelas e −0,7% no amanhecer. As duas amostras ficaram dentro da meta experimental de 3%. A utilização global da GPU ficou em 100% nas janelas amostradas. O ensaio mede frametime de quadro e telemetria da placa, com o tempo isolado de GPU do passe do céu ainda por medir. [Dados brutos](../.logs/tree-sky/benchmarks.csv)

Na amostra visual mais curta da aurora, com 180 ticks medidos, a média foi de 101,1 para 98,6 FPS e o P95 de 11,60 para 11,63 ms.
