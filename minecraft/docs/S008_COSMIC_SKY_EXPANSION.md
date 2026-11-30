# S008 — Cosmic Sky Expansion

O Fantasy Foundation ganhou uma camada de céu profundo no Overworld. A faixa principal acompanha um arco de grande círculo deformado por poeira, com um veio mais escuro e núcleos luminosos descontínuos. Nebulosas em azul, violeta, magenta e ciano ocupam partes do arco. O planeta maior tem bandas atmosféricas e o corpo menor apresenta um disco lilás. Os dois são posicionados a oeste-noroeste.

A contribuição cósmica sobe gradualmente ao entardecer e à noite. Ao meio-dia os discos e a faixa ficam translúcidos, e as estrelas mais finas permanecem discretas. Chuva reduz a camada pela visibilidade atmosférica. Os corpos e a faixa entram atrás do sol, da lua e das nuvens. Paleta-base, ciclo, geometria solar, fases da lua e simulação das nuvens usam o código anterior.

A faixa, o gás, a cor e os núcleos são quatro máscaras de um atlas procedural de 512×512. O shader usa uma única leitura filtrada das máscaras, projeta os discos por direção e reaproveita a grade de estrelas anterior com mais presença e densidade. O custo de sombreamento dos discos fica restrito aos pixels próximos a eles. O atlas com filtragem linear é produzido por `node validation/cosmic-sky/bake.cjs`.

## Revisão no jogo

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient`. O Fantasy Foundation da instância habitual seleciona a revisão ao carregar. Para comparar vários horários, use um mundo novo, olhe a oeste-noroeste, acima do horizonte, e observe a faixa com a passagem das nuvens. Com comandos habilitados, `/time set 6000`, `/time set 12000`, `/time set 18000` e `/time set 23000` mostram meio-dia, pôr do sol, meia-noite e amanhecer.

A categoria **Céu Fantasia** mantém os controles de galáxia e nebulosa. O controle de céu cósmico desativa a camada S008, preservando a cromática de fantasia e as estrelas noturnas anteriores. Para voltar aos recursos S007 completos, restaure o ZIP anterior da pasta de evidências no diretório `run/shaderpacks`.

A comparação técnica usa `.\validation\tree-sky\verify.ps1 -Cosmic -RunRoot <pasta-nova>` e aceita `-Shader <zip>` para a referência. O ensaio mede a mesma câmera por horário com VSync desligado e limite de 260 FPS.

## Comparação de desempenho

GTX 1050 Ti, framebuffer de 1280×720 em janela. Cada cena mede aproximadamente 2,85 segundos após estabilizar a câmera, com o céu ocupando a maior parte da tela. As setas comparam o ZIP da S007 com a versão final da S008.

| Cena | FPS médio | 1% low | P95, ms |
| --- | ---: | ---: | ---: |
| Amanhecer | 185,6 → 159,1 | 99,1 → 87,7 | 6,98 → 8,23 |
| Meio-dia | 181,9 → 163,6 | 118,2 → 115,4 | 6,66 → 7,44 |
| Pôr do sol | 174,5 → 156,1 | 131,5 → 103,4 | 7,02 → 7,65 |
| Início da noite | 159,1 → 154,7 | 114,4 → 108,3 | 7,82 → 7,84 |
| Meia-noite | 170,6 → 167,2 | 131,3 → 134,6 | 7,04 → 6,93 |
| Zênite | 128,2 → 125,7 | 100,5 → 97,4 | 8,95 → 9,04 |
| Segundo ângulo | 166,6 → 163,4 | 119,1 → 129,2 | 7,10 → 7,09 |
| Chuva | 136,6 → 126,2 | 90,6 → 101,2 | 8,51 → 9,10 |

A maior queda no FPS médio deste ensaio ocorreu ao amanhecer, de 185,6 para 159,1 FPS. As medições representam o custo da câmera voltada para o céu, com janelas curtas e a animação das nuvens ativa. [Métricas](../.logs/s008/benchmark.json) · [Referência S007](../.logs/s008/baseline.log) · [S008 final](../.logs/s008/final.log)

## Evidência no cliente jogável

O `runClient` habitual carregou o ZIP final com Oculus em um mundo descartável da seed 42, no terreno W006. A câmera principal ficou em X 252,5, Y 106, Z −247,5, com ângulo horizontal 118° e inclinação −30°. Os PNGs nativos mostram a mesma faixa em diferentes horários. A lua do jogo permanece abaixo das nuvens na captura do amanhecer, junto com os dois discos distantes mais altos.

- [Meio-dia](../.logs/s008/playable-noon.png) · [Pôr do sol](../.logs/s008/playable-dusk.png) · [Meia-noite](../.logs/s008/playable-midnight.png) · [Amanhecer](../.logs/s008/playable-dawn.png)
- [Vista alta durante o dia](../.logs/s008/playable-noon-high.png) · [Chuva](../.logs/s008/playable-rain.png) · [Comparação do código de nuvens, sol, lua e paleta](../.logs/s008/shader-audit.json)
- [Referência S007 para restauração](../.logs/s008/before.zip) · [Log do cliente habitual](../.logs/s008/playable.log) · [Save usado na validação](../.logs/s008/playable-save.json)
