# UI010.15–17 · Radar do minimapa

O radar ativo por padrão mostra criaturas rastreadas pelo cliente dentro de **64 blocos horizontais** e **5 blocos verticais**. Os ícones ficam em X/Z reais, com interpolação de movimento, norte fixo, escala do zoom atual e recorte circular. Uma criatura fora do círculo desaparece. Waypoints e a seta vermelha do jogador continuam desenhados depois dos ícones. **I**, **U** e **M** mantêm suas funções.

`EntityRadar` consulta o índice espacial do cliente a cada cinco ticks. O desenho também verifica a distância e a altura atuais para descartar criaturas mortas, removidas ou fora da faixa. Usa regiões UV das texturas selecionadas pelos renderizadores para zumbis, esqueletos, creepers, aranhas, vacas, porcos, galinhas e outros tipos mapeados. Tipos com geometria sem layout conhecido usam o ovo de invocação ou um ícone de contingência de ovo. Resource packs com a mesma disposição UV são acompanhados.

O fundo permanece cartografia de **superfície**. Em cavernas, a diferença vertical filtra as criaturas, inclusive atrás de paredes, usando a posição dos pés. O radar não descreve o relevo subterrâneo. As barras do mundo continuam sujeitas à oclusão. O radar usa apenas entidades carregadas e permanece exclusivo do minimapa.

A seção `[entityRadar]` do arquivo `run/config/towerofentropy-hud-client.toml` aceita `enabled`, `horizontalRange`, `verticalRange`, `iconSize`, `updateTicks`, `hostile`, `passive` e `neutral`. Os três grupos vêm ativos e o ícone padrão ocupa 8 pixels lógicos.

O teste confirmou uma ovelha a oito blocos de diferença fora da faixa padrão e dentro de uma faixa ampliada para doze. A evidência de camada inferior usa uma plataforma com teto feita no mundo descartável. [Superfície](../.logs/bow-radar-bench/screenshots/bow-first-person-radar.png) · [Camada sob teto](../.logs/bow-radar-bench/screenshots/radar-cave.png) · [Log do cliente de QA](../.logs/bow-radar-bench/client.log)

## Desempenho em janela

GTX 1050 Ti, Fantasy Foundation e framebuffer real de 1280 × 720. Três passagens por cenário, com 2 s de aquecimento e 3 s de coleta. Os controles desligam cada recurso na revisão atual. A comparação da revisão anterior foi feita no mesmo cenário de dez criaturas. O combate ativo com vários mobs ficou fora desta medição. [CSV com FPS, 1% low, frametime médio, P95, P99, heap, MSPT e stutters](../.logs/bow-radar-bench/benchmark.csv)

| Cenário | FPS médio | P95 (ms) |
| --- | ---: | ---: |
| Revisão anterior, 10 mobs | 130,12–134,99 | 9,73–11,10 |
| Barras desligadas | 118,88–123,96 | 10,20–12,16 |
| Radar desligado | 118,37–126,33 | 9,98–10,47 |
| 10 mobs | 117,08–128,04 | 9,77–10,88 |
| 20 mobs | 114,11–121,38 | 10,11–10,86 |
| 50 mobs | 93,28–99,23 | 13,93–15,30 |
| Camada sob teto | 96,32–102,98 | 12,36–14,40 |
| Zoom mais aberto | 87,73–108,11 | 11,16–15,65 |

Nenhum frame atingiu 50 ms nas 24 passagens. Com 10 mobs, a revisão atual teve FPS médio menor, enquanto os intervalos de P95 ficaram próximos. Na amostragem parcial da revisão atual, o processo usou 1.461,3–2.157,1 MiB de RAM residente e 258,1–267,8 MiB de memória dedicada de GPU. A textura interna do minimapa tem 144 × 144 pixels, com janela de amostragem de 128 × 128. O cache cartográfico da cópia ocupou 72.387 bytes em 63 arquivos. [Memória do processo](../.logs/bow-radar-bench/process-memory.csv) · [Log da revisão anterior](../.logs/bow-radar-reference/client-fixed.log)

Para reverter o código, retire `EntityRadar.java` e os deltas em `ExplorationHud.java` e `HudConfig.java`. Para desligar apenas o radar, ajuste `enabled = false` em `[entityRadar]`.
