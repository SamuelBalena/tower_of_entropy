# W004 Flora e Geologia

> Desde a W005.1, a criação padrão usa a geração consolidada. Os presets deste relatório são controles históricos disponíveis para QA. [Integração padrão](W005_1_WORLD_GENERATION_UNIFICATION.md)

## Teste na instância jogável

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --console=plain`. O jogo usa `minecraft/run` e carrega o shader **Tower of Entropy - Fantasy Foundation** quando selecionado no Oculus.

- **Geração natural.** Em Criar Novo Mundo, abra a aba Mundo e selecione **Tower of Entropy — Flora e Geologia** como tipo de mundo. A seed `42` permite repetir a comparação com **Tree Foundation** em um save separado. Em Criativo, voe até `154 100 46` para ver o piso florestal sob as copas W003 e passe por `123 72 63` para explorar a mancha de cogumelos, samambaias e musgo. A praia pedregosa fica perto de `832 -672` em X/Z. Para ver a flor de espelho, procure a margem em torno de `-93 63 -127`.
- **Galeria.** Em um Overworld descartável com comandos habilitados, entre no Criativo e fique pelo menos 10 blocos acima do terreno, com cerca de 24 × 47 blocos de espaço livre a sudeste. Use `/toe_flora_gallery`. A plataforma é construída a partir de quatro blocos a leste, cinco acima e quatro ao sul da posição do jogador. O comando informa a origem e verifica o espaço antes de montar.
- **Alternar o conteúdo experimental.** Para gerar outro mundo usando apenas a W003, escolha **Tree Foundation** na criação. A configuração de terreno do save é definida na criação. A galeria está disponível independentemente do preset do Overworld. Reserve o comando para áreas descartáveis, pois ele cria uma estrutura persistente.

## Conteúdo

| Grupo | Amostras da galeria |
| --- | --- |
| Flores | Lanterna rosa, sino escarlate, estrela de âmbar, renda solar, cometa de marfim, orquídea lilás e espiga celeste |
| Moitas e folhagem baixa | Moita rosada e moita de tinta, samambaias de cobre e violeta, tufo de âmbar |
| Cogumelos | Celeste, ciano, violeta, rosa, marfim e tinta |
| Trepadeira | Cascata de seda de um ou dois blocos, pendente sob copa, madeira ou pedra com face de suporte |
| Água e margem | Junco de maré, caniço perolado e flor de espelho flutuante junto a terra firme |
| Cobertura de chão | Pétalas rosadas e musgo violeta |
| Geologia | Seixos de ardósia, pedra do véu, pedra do véu musgosa e cristais celeste, ciano, violeta, rosa e perolado |
| Madeira | Raízes expostas e troncos horizontais. Bétula, abeto e carvalho escuro participam da geração natural |

São 33 blocos registrados com item, rótulos em português e inglês, modelos, texturas originais de 16 × 16 e tabelas de saque. O 34º exemplar usa troncos horizontais. Os cristais têm luz de bloco 3 e a decoração pequena permite passagem. Os troncos usam a colisão do bloco convencional.

## Distribuição

O preset `towerofentropy:flora_geology` replica os parâmetros de ruído de `tree_foundation` byte a byte e usa o mesmo clima do Overworld. O filtro já usado pelas árvores e pelo Color Lock também reconhece a W004. O filtro W004 é aplicado no começo de cada placed feature e só passa nesse preset, no Overworld.

Os grupos de `w004_*` são dados de worldgen. Cada grupo declara biomas, raridade por tentativa de chunk, número e raio de tentativas e uma paleta ponderada de block states. Clareiras têm tons solares e flores claras, florestas de bétula e carvalho têm rosas e cobre, e sub-bosques de taiga e florestas escuras têm violeta, ciano e tinta. Margens exigem água adjacente e a espécie flutuante exige água sob a planta e terra firme na borda. Trepadeiras procuram um suporte acima do piso. Encostas e praias pedregosas recebem grupos de seixos e rochas, com cristais aproximadamente uma vez a cada 13 tentativas de chunk elegíveis antes das verificações de colocação. Raízes, pedra musgosa e madeira caída compõem o piso florestal. Cada tronco ocupa dois ou três blocos com piso firme e espaço livre.

A feature `towerofentropy:surface_decoration` separa a lógica de colocação dos dados. Paletas, tags de bioma, densidades e modelos podem ser usados novamente em W005, W006, W008 e W009. A geração usa blocos comuns, altura de superfície e tentativas limitadas.

## Vento

O Fantasy Foundation identifica os 24 blocos vegetais W004 pelos IDs 11208 a 11212 em `block.properties`. Flores, samambaias e juncos, moitas e cogumelos, trepadeiras e cobertura rasteira têm respostas próprias. Flores e juncos dobram com a base ancorada, cogumelos e moitas têm amplitude menor, trepadeiras oscilam a partir do topo e a cobertura rasteira desliza discretamente no plano horizontal. O mesmo deslocamento alimenta a geometria e as sombras. Os materiais existentes continuam com os coeficientes anteriores. A lista de materiais também passa a reconhecer outros exemplares do Overworld, como mudas, cogumelos, flores altas e vitória-régia. A geometria dos cristais, seixos e madeira seca fica estável.

## Arquivos

- `src/main/java/com/towerofentropy/world/FloraGeology.java` registra os blocos, a geração e o comando. `TowerOfEntropy.java` conecta o registro e `TreeFoundation.java` estende a seleção de preset das copas.
- `src/main/resources/assets/towerofentropy/{blockstates,models,textures,lang}` contém os recursos dos 33 blocos e os rótulos do preset e da galeria.
- `src/main/resources/data/towerofentropy/{worldgen,forge/biome_modifier,tags/worldgen/biome,loot_tables}` contém o preset, as 11 paletas e grupos de colocação, as tags e os drops. `data/minecraft/tags/worldgen/world_preset/normal.json` inclui a nova opção no menu.
- `shaderpacks/Tower of Entropy - Fantasy Foundation` contém os mapeamentos em `shaders/block.properties` e o movimento em `shaders/lib/vegetation.glsl`, com a faixa de IDs de vegetação em `shaders/lib/materials.glsl`. O ZIP empacota esses recursos para o cliente.
- `validation/flora-geology` contém a receita dos recursos e a validação isolada. `docs/ROADMAP.md` registra a diretriz permanente da fauna.

## Desempenho e evidências

A matriz de QA usa GTX 1050 Ti de 4 GiB, framebuffer de 1280 × 720 em janela, 12 chunks de visualização e 12 de simulação. Cada vista tem aquecimento antes da coleta e cerca de 15 segundos de amostragem, com VSync desligado. A seed 42 e os enquadramentos são compartilhados no par W003/W004. A segunda galeria usa a mesma cena, com o deslocamento dos materiais 11208–11212 desabilitado apenas no ZIP de QA. O 1% low usa a média do 1% de frames mais lentos. A VRAM é o pico global observado pelo `nvidia-smi` na janela da coleta. RAM é o RSS do processo ao fim da amostra.

Para reproduzir a partir de `minecraft`, use `validation/flora-geology/verify.ps1` com um `-RunRoot` novo e `-Mode baseline`, `candidate`, `gallery` ou `gallery-still`. Para repetir o controle original, passe o shader W003 com `-Shader .logs/W004-W003-shader.zip`. Logs, capturas e CSVs brutos ficam em `.logs/w004`. A receita `node validation/flora-geology/bake.cjs` gera os recursos W004 no repositório.

| Cena e configuração | Frames | FPS médio | 1% low | Média ms | P95 ms | P99 ms | RAM MiB | VRAM MiB |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Floresta, W003 | 866 | 57,81 | 24,19 | 17,30 | 22,92 | 29,49 | 1.396 | 1.740 |
| Floresta, W003 + W004 | 832 | 55,58 | 24,62 | 17,99 | 22,92 | 28,12 | 2.076 | 1.831 |
| Praia pedregosa, W003 | 3.254 | 216,98 | 64,98 | 4,61 | 9,55 | 11,75 | 2.038 | 1.515 |
| Praia pedregosa, W003 + W004 | 3.280 | 218,75 | 59,20 | 4,57 | 9,39 | 11,34 | 1.993 | 1.544 |
| Sub-bosque com flora densa, W004 | 1.282 | 85,54 | 57,59 | 11,69 | 13,68 | 14,73 | 1.992 | 1.705 |
| Galeria com vento | 3.075 | 205,06 | 123,79 | 4,88 | 6,15 | 7,00 | 1.589 | 1.562 |
| Galeria com o vento W004 desabilitado | 3.027 | 201,86 | 101,11 | 4,95 | 6,41 | 7,76 | 1.035 | 1.791 |

A média sobre a floresta caiu 3,9% e o P95 ficou em 22,92 ms nas duas amostras. O RSS foi 680 MiB maior no fechamento da vista florestal W004. Na praia pedregosa, a média ficou próxima e o 1% low variou de 64,98 a 59,20 FPS. A galeria com vento mediu 0,08 ms a menos por frame em média. Uma amostra por configuração, em saves de galeria com a mesma composição e enquadramento relativo, deixa o custo do vento inconclusivo. Esses ensaios incluem a renderização em repouso e o ambiente de um cliente integrado. A memória é uma leitura pontual e a VRAM inclui o uso dos demais processos.

A auditoria do save W004 encontrou 4.251 blocos decorativos de 33 tipos e 256.968 blocos de copa colorida em 1.357 chunks completos, com zero folhas vanilla nessa amostra. As duas vistas de controle W003 registraram zero decoração W004. O cliente de QA colocou as 34 amostras da galeria e verificou o suporte de cada planta. Consulte os [dados de frames](../.logs/w004/metrics.json), a [auditoria natural](../.logs/w004/natural-audit.json) e as capturas de [galeria](../.logs/w004/final-gallery/screenshots/gallery-detail.png), [sub-bosque](../.logs/w004/final-candidate/screenshots/forest-floor.png) e [praia pedregosa](../.logs/w004/final-candidate/screenshots/rocky.png).

## Limitações

A geração experimental exige um mundo criado no preset W004. Densidade, visibilidade da flora sob a copa, navegação e desempenho durante exploração prolongada ainda dependem de teste manual. O benchmark cobre uma seed, uma GPU e cenas diurnas. O vento da flora depende do Fantasy Foundation ativo.

## Instância jogável

O build `jar` passou com reobfuscação. O `runClient` habitual chegou ao menu com os recursos W004 e com o Fantasy Foundation ativo no Oculus. O pacote instalado em `minecraft/run/shaderpacks` tem a mesma assinatura SHA-256 do ZIP do projeto. A validação de menu preservou as preferências e os saves. A etapa aguarda aprovação manual.
