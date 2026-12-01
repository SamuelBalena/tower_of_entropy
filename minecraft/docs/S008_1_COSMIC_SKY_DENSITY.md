# S008.1 — Densidade do céu cósmico

A faixa roxa da S008 usa o mesmo atlas e a mesma projeção. Um segundo atlas procedural introduz dois campos espirais nas laterais da faixa, um redemoinho distante no lado oposto do céu, um braço secundário inclinado e véus de poeira. As máscaras separam braços, nebulosidade e núcleos claros. As formações laterais variam levemente de brilho e concentram mais estrelas em suas regiões de poeira.

Os dois corpos distantes mantêm posição e escalas distintas. O sombreamento atmosférico mistura o disco à cor do céu, com contorno difuso e um arco de luz fraco de um lado. A S008.1 dispensa as bandas na superfície dos corpos. Ao meio-dia ainda aparecem como presenças translúcidas. No crepúsculo ganham contraste e a meia-noite revela os braços e núcleos mais fracos.

As nuvens são compostas à frente das formações. A paleta-base, o sol e a lua continuam usando o código da S008. O trabalho adicional acontece no céu principal do Overworld. Os discos têm um recorte angular barato e o campo de estrelas secundário entra quando o sol está baixo, com uma camada principal de estrelas finas ao longo do dia.

## Arquivos

- `lib/fantasy_sky.glsl` integra o atlas secundário, a poeira e as novas silhuetas.
- `lib/skydome.glsl` e `lib/celestial.glsl` modulam a densidade e o custo das estrelas por horário.
- `shaders.properties` registra `textures/fantasy/cosmos-density.png` e o metadado ao lado ativa filtragem linear.
- `validation/cosmic-sky/bake-density.cjs` gera o segundo atlas e reutiliza as funções determinísticas de `bake.cjs`.
- O ZIP **Tower of Entropy - Fantasy Foundation.zip** inclui os recursos e é o pacote ativo na instância jogável.

## Teste manual

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient`. Olhe para oeste-noroeste, cerca de 30° acima do horizonte. Para repetir a vista da seed 42, use X 252,5, Y 106, Z −247,5, orientação 118° e inclinação −30°. Com comandos habilitados, use `/time set 6000`, `/time set 23000`, `/time set 12000` e `/time set 18000` para alternar entre os horários da revisão. Nas vistas altas a 80°, 155° e −57° é possível percorrer as formações secundárias.

O controle **Céu Cósmico** do Fantasy Foundation governa o conjunto da camada. Para restaurar exatamente a S008, copie o ZIP de referência para `run/shaderpacks` usando o nome do pacote ativo. [Referência S008](../.logs/s008-1/before.zip)

## Cliente jogável

O `runClient` habitual carregou o Fantasy Foundation pelo Oculus. As capturas F2 foram feitas em janela, com framebuffer de 1280 × 720, em um mundo descartável criado pelo menu padrão com seed 42. A geração ativa foi `towerofentropy:exclusive_overworld`. O `level.dat` do save preexistente manteve o mesmo SHA-256. A aprovação visual do desenvolvedor está pendente. [Log do cliente](../.logs/s008-1/playable.log) · [Auditoria do shader](../.logs/s008-1/shader-audit.json) · [Verificação do save](../.logs/s008-1/save-preservation.json)

| Captura | O que observar |
| --- | --- |
| [Meio-dia](../.logs/s008-1/playable-noon.png) | Discos translúcidos e poeira discreta atrás das nuvens |
| [Amanhecer](../.logs/s008-1/playable-dawn.png) | Lua brilhante e silhuetas ao fundo |
| [Pôr do sol](../.logs/s008-1/playable-dusk.png) | Maior contraste nas silhuetas e nas camadas de poeira |
| [Meia-noite](../.logs/s008-1/playable-midnight.png) | Faixa roxa, braços laterais e estrelas agrupadas |
| [Vórtice oeste](../.logs/s008-1/playable-western-whorl.png) · [Vórtice norte](../.logs/s008-1/playable-northern-whorl.png) · [Vórtice distante](../.logs/s008-1/playable-far-whorl.png) | Formações secundárias acima das nuvens, em três direções |

[ZIP com as dez capturas](../.logs/s008-1/S008.1-capturas.zip)

## Desempenho

GTX 1050 Ti, modo janela e framebuffer de 1280 × 720. A S008 de referência e as duas passagens da S008.1 usaram o mesmo roteiro de QA, com amostras de aproximadamente 2,85 s por cenário. Cada célula apresenta FPS médio / P95 do tempo de quadro em ms / 1% low em FPS.

| Cenário | S008 | S008.1 primeira passagem | S008.1 repetição |
| --- | ---: | ---: | ---: |
| Meio-dia | 163,6 / 7,44 / 115,4 | 164,1 / 7,36 / 119,9 | 161,5 / 7,35 / 107,8 |
| Amanhecer | 159,1 / 8,23 / 87,7 | 154,6 / 8,79 / 41,3 | 156,3 / 8,79 / 82,4 |
| Pôr do sol | 156,1 / 7,65 / 103,4 | 158,0 / 7,47 / 121,7 | 156,1 / 7,50 / 124,2 |
| Meia-noite | 167,2 / 6,93 / 134,6 | 162,0 / 7,36 / 118,7 | 158,7 / 7,29 / 109,2 |

Na repetição, a meia-noite teve a maior queda média entre os quatro horários, de 5,1%. No amanhecer o P95 subiu 0,56 ms nas duas passagens e o 1% low variou de 41,3 a 82,4 FPS. As amostras curtas limitam a precisão do 1% low. O QA passou nos oito cenários nas duas passagens, incluindo zênite e chuva. [Medições completas](../.logs/s008-1/benchmark.json) · [Primeira passagem](../.logs/s008-1/final.log) · [Repetição](../.logs/s008-1/repeat.log)
