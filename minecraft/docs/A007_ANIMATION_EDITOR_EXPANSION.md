# A007.1–4 · Expansão do Tower Animation Studio

Abra `minecraft/run` com `.\scripts\gradle.ps1 runClient --offline` a partir de `minecraft`. Dentro de um mundo, use **F8** ou **`/toe_animstudio`**. O editor usa os modelos Classic e Slim do Polymesh R3.

## Criar, editar e reabrir

1. Comece em **Novo**. Em **Ajustes**, defina a duração e a grade de edição. Projetos novos começam em 2 s a 30 FPS, com espaço para 32 instantes distintos.
2. Selecione o osso e ajuste sua pose com os anéis ou digite os valores no Inspector e confirme com **Enter**. **+ Key** registra a edição no instante atual. Com uma chave no osso selecionado e sem edição pendente, **+ Key** copia a transformação do osso para o próximo quadro livre dentro da duração. Também é possível escolher um instante na régua antes de registrar.
3. Os traços na régua indicam instantes com alguma chave. Abaixo, cada osso tem seus próprios marcadores. **←** e **→** navegam entre instantes registrados, inclusive quando os marcadores ficam muito próximos. **Delete** remove a chave do osso selecionado e **Shift + Delete** remove todas as chaves do instante atual. A rolagem vertical muda as trilhas visíveis.
4. Use **Play** ou **Espaço** para reproduzir ou pausar. **Stop** volta ao início. **Loop** ativa a repetição. **Editar** preserva os comandos de copiar, colar, duplicar e mover.
5. Use **Salvar**, feche o editor e reabra pela biblioteca **Abrir**. A biblioteca continua oferecendo importação e exportação JSON. Os projetos ficam em `run/config/towerofentropy/animation_studio/projects` e a substituição de um projeto preserva a versão anterior em `.backups`.

## Diagnóstico e armazenamento

O código anterior não tinha um teto de uma pose. **+ Key** escrevia na posição corrente e substituía a chave do mesmo osso nessa posição. Pressionar o botão várias vezes sem mover o playhead deixava a mesma chave. O projeto inicial também reservava 30 quadros de duração a 30 FPS. O avanço explícito do botão e o contador `n / 32` tornam a adição e o limite visíveis.

A contagem usa a união dos timestamps nas trilhas. Duas chaves de ossos diferentes no mesmo quadro usam um único espaço. `StudioProject` impede que mutações acrescentem um 33º instante a um projeto novo. Alterar ou acrescentar um osso a um instante existente continua disponível. A rejeição acontece antes de substituir o projeto. Os clipes com mais de 32 instantes mantêm seus dados, podem ser salvos e exportados e podem editar ou mover chaves sem aumentar a contagem além do que já possuem.

O schema 1 conserva `frames`, `fps`, `loop`, a assinatura do esqueleto e `tracks[].keyframes[]`, cada uma com timestamp, curva e transformação local imutável. `StudioFiles` mantém a validação estrutural de até 6.000 chaves de osso e permite reabrir arquivos legados acima de 32 instantes. A duração é `frames / fps`. O FPS de edição controla a grade. O relógio monotônico de `StudioSession` avança a prévia em tempo real, independentemente da frequência de renderização.

O Studio mantém continuidade angular via SLERP de quaternions e interpolação de translação da raiz. As chaves conservam as curvas LINEAR, STEP e SMOOTH. `StudioRig` recompõe a hierarquia do R3 com os pivôs existentes e `StudioViewport` renderiza a prévia. O rig do jogo oferece rotação local e translação da raiz no editor.

## Layout

O layout preserva as ferramentas, a câmera e o corpo inteiro no centro. Os títulos dos painéis usam a fonte Bold arcana. A timeline e os botões próprios usam texto sem sombra. Os campos numéricos mantêm os widgets nativos e seus tooltips. Os números abaixo medem a área disponível para a prévia, em unidades de GUI, pela geometria do layout.

| GUI | Prévia anterior | Prévia atual | Aumento de área |
| --- | ---: | ---: | ---: |
| 427 × 240 | 241 × 82 | 279 × 104 | 46,8% |
| 640 × 360 | 384 × 182 | 448 × 222 | 42,3% |

Na GUI 427 × 240, o painel esquerdo passou de 90 a 66, o direito de 96 a 82 e a reserva inferior de 100 a 88. Na GUI 640 × 360, as laterais passaram de 128 a 96 e a reserva inferior de 120 a 90. As capturas foram refeitas na mesma cópia de mundo, com a mesma skin, framebuffer de 1280 × 720 e GUI de 640 × 360. [Antes](../.logs/a007-reference/run/screenshots/editor-before-gui2-1280x720.png) · [Depois com 32 poses](../.logs/a007-release-qa/screenshots/editor-32-selected.png)

## Validação

O teste de cliente criou, editou, salvou, carregou e exportou projetos com 1, 2, 4, 8, 16, 31 e 32 poses. O caso importado com 40 preservou todos os instantes após reabertura e exportação. Um segundo projeto de QA usou 32 poses com 64 chaves em dois ossos. As verificações cobriram a rejeição da 33ª, a navegação, a reprodução até o fim de 2 s e a reabertura do projeto salvo. A suíte JVM também verificou as três curvas, as rotações, Auto Key, exclusão e a posição restaurada pelo histórico. [Log de QA](../.logs/a007-release-qa/client.log)

O cliente mostrou o personagem inteiro e os campos numéricos em janela de 854 × 480, 1280 × 720 e 1600 × 881, e em tela cheia de 1600 × 900. O ambiente limitou a janela solicitada de 1600 × 900 a 881 pixels verticais. A tela de 1920 × 1080 não foi validada. [854 × 480](../.logs/a007-release-qa/screenshots/editor-854.png) · [1600 × 881](../.logs/a007-release-qa/screenshots/editor-1600.png) · [Tela cheia](../.logs/a007-release-qa/screenshots/editor-fullscreen.png) · [Gravação do editor](../.logs/a007-release-qa/studio-32.gif)

O `runClient` habitual iniciou sem flags de QA e chegou ao menu com Forge 47.4.28, Embeddium, Oculus, Fantasy Foundation e Polymesh carregados. Os hashes de `options.txt` e `New World/level.dat` permaneceram iguais. O Oculus atualizou o comentário de data, com os valores existentes preservados. A matriz funcional usou somente cópias de QA. [Menu habitual](../.logs/a007-playable-title.png) · [Log da instância habitual](../.logs/a007-playable.log)

O carregador global e os arquivos de animação de gameplay ficam fora do delta. O catálogo dos GLBs compilados manteve 40 clipes em Classic e 40 em Slim, incluindo as famílias de ataques, rolamento, locomoção, pulo e escalada. A picareta continua usando UAL_heavy com o relógio visual de combate. A classe Guerreiro permaneceu ativa durante o fluxo do editor ao mapa. [Catálogo compilado](../.logs/a007-clip-catalog.json)

Uma cópia de regressão confirmou as concessões de arma e armadura, os atributos iniciais, os recursos e a alocação de pontos para Guerreiro, Arqueiro e Mago. Cada classe chegou ao nível 2 com 12 XP excedentes e dois pontos livres após uma alocação. Num ciclo com picareta de netherita, a pedra central permaneceu inteira durante a ação e duas pedras foram quebradas ao final, com dois pontos de desgaste. Disparos, dano e defesas em combate, cancelamento por Tab e a matriz de animações de gameplay ainda precisam de cobertura completa nesta revisão. [Log da regressão direcionada](../.logs/a007-gameplay/client.log)

Para repetir a suíte, use um diretório descartável com uma cópia do mundo de QA `Global Survival one` e as preferências gráficas da cópia. A partir de `minecraft`, execute:

```powershell
.\scripts\gradle.ps1 --offline -I validation/m003e1/forge.init.gradle runClient '-PtoeStudioQa=.logs/a007-nova-copia' -PtoeA007Qa -PtoeA007Evidence -PtoeA007Bench
```

## Desempenho em janela

GTX 1050 Ti de 4 GB, framebuffer de 1280 × 720 e GUI de 640 × 360, com Fantasy Foundation ativo. Foram três repetições por cenário, com 2 s de aquecimento e 3 s de coleta por passagem. O 1% low usa a média dos 1% de frametimes mais lentos. Os intervalos são o mínimo e o máximo entre as três passagens. [CSV por passagem](../.logs/a007-release-qa/benchmark.csv) · [Log da referência anterior](../.logs/a007-reference/client-gui2.log)

| Cenário | FPS médio | 1% low | Frametime médio (ms) | P95 (ms) | P99 (ms) | Frames ≥ 50 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Anterior, editor fechado | 102,07–111,63 | 54,43–88,43 | 8,96–9,80 | 10,72–14,05 | 11,05–16,97 | 0 |
| Anterior, uma pose | 99,55–107,60 | 59,70–71,95 | 9,29–10,05 | 10,44–14,22 | 13,13–16,35 | 0 |
| Atual, editor fechado | 110,47–113,15 | 68,20–90,91 | 8,84–9,05 | 10,35–11,56 | 10,66–12,71 | 0 |
| Atual, uma pose | 94,11–109,94 | 9,81–93,51 | 9,10–10,63 | 9,72–13,56 | 10,29–15,62 | 1 |
| Atual, 16 poses | 107,35–108,62 | 88,35–93,37 | 9,21–9,32 | 9,84–10,10 | 10,39–10,82 | 0 |
| Atual, 32 poses | 104,27–108,99 | 60,79–97,81 | 9,18–9,59 | 9,72–12,31 | 10,18–15,94 | 0 |
| Atual, 32 poses em reprodução | 104,23–105,78 | 61,10–64,96 | 9,45–9,59 | 10,16–11,69 | 13,50–16,01 | 0 |
| Mapa aberto | 109,64–110,84 | 74,23–86,15 | 9,02–9,12 | 10,65–11,14 | 11,34–13,01 | 0 |
| Zoom contínuo | 109,96–110,69 | 66,44–81,85 | 9,03–9,09 | 11,21–11,47 | 11,70–12,77 | 0 |
| Arraste contínuo | 109,31–111,01 | 75,36–81,59 | 9,01–9,15 | 11,28–11,45 | 11,71–12,86 | 0 |
| Mapa com quatro Waypoints | 109,45–111,50 | 72,67–86,09 | 8,97–9,14 | 10,65–10,72 | 11,26–11,50 | 0 |

Os três cenários de mapa da rodada final também mantiveram os quatro Waypoints. Uma rodada anterior durante o refinamento visual mediu o mapa aberto sem marcadores em 107,36–113,56 FPS. As rodadas têm estados de mapa diferentes. O caso de uma pose registrou um frame acima de 50 ms na segunda passagem, que baixou o 1% low. Os números curtos e a variação entre passagens limitam a estimativa de impacto entre as revisões.

Na amostragem parcial durante a rodada final, o processo usou 1.795,1–2.125,0 MiB de RAM residente e 212,5–228,8 MiB de memória dedicada da GPU. A tabela por passagem também registra o heap JVM. O cache cartográfico dessa cópia terminou com 272 arquivos, somando 312.528 bytes. [Memória do processo](../.logs/a007-release-qa/process-memory.csv) · [Rodada anterior sem marcadores](../.logs/a007-delivery.log)

## Reversão

Restaure as alterações desta etapa em `AnimationStudioScreen.java`, `StudioButton.java`, `StudioProject.java` e `StudioSession.java`, dentro de `client/studio`, e reinicie o cliente. Projetos JSON salvos continuam compatíveis com a versão anterior. A aprovação manual permanece pendente.

Veja os controles do [World Map](UI010_WORLD_MAP_KEYBOARD_ZOOM.md).
