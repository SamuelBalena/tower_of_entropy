# W006 — Biomas exclusivos do Overworld e perfis de copa

O tipo padrão atual para mundos novos está descrito em [W007 e W008](W007_W008_MACRO_REGIONS_AND_CAVES.md). Esta página registra a revisão W006, disponível como legado.

O tipo padrão Tower of Entropy usa o gerador e a fonte de biomas `towerofentropy:exclusive_overworld` em mundos novos. A fonte consulta o mapa climático do Overworld e substitui parte dos biomas de superfície elegíveis em manchas de cerca de 216 blocos, com bordas onduladas. A seleção continua condicionada à vegetação e ao clima da área original. Oceanos, rios, biomas subterrâneos e as dimensões Nether e End continuam nas fontes existentes. Os parâmetros de ruído da geografia são idênticos aos da W005.2.

O identificador do gerador fica registrado em cada mundo. Mundos que gravaram W005, W005.2 ou vanilla continuam usando seus próprios geradores, inclusive para chunks novos. Para comparar, use **QA / Legado W005.2** no seletor de mundo com a mesma seed em um segundo save. Chunks já gravados conservam seus blocos.

## Regiões

| Bioma | Árvores e atmosfera | Flora e geologia |
| --- | --- | --- |
| Floresta de Prata | Carvalhos e pinheiros prateados, com pérola, azul-gelo e lilás | Sinos de prata, cometas marfim, flores de geada, pedra de prata e cristal perolado |
| Vale Cristalino | Pinheiros esparsos e árvores facetadas em azul e turquesa, com neblina azulada | Flores cristalinas, agulhas minerais altas, cristais ciano e afloramentos glaciais |
| Floresta Primordial | árvores antigas mais altas, raízes aparentes, copas de esmeralda, turquesa e tinta | Samambaias ancestrais, espigas de jade, pedra ancestral, raízes expostas e troncos caídos |
| Bosque de Ametista | copas escalonadas em ametista, lilás e azul | Lanternas vegetais violetas, orquídeas, cristais violetas e grupos de ametista |
| Lagos Encantados | salgueiros junto às bacias úmidas naturais, com água e neblina turquesa | Juncos lacustres, flores flutuantes, cortinas de jade, vidro lacustre e afloramentos de brejo |
| Floresta de Âmbar | bordos dourados, alaranjados e vermelhos, com chão em tons de mel | Orquídeas de âmbar, cristas solares, pedra de âmbar e afloramentos de brasa |
| Vale dos Fungos Gigantes | cogumelos-lúmen de grande porte, com árvores em tinta, ametista e turquesa entre eles | Chapéus-lúmen menores, cogumelos do crepúsculo, pedra de esporos e cristais azuis |

Cada região tem registro próprio de bioma, árvores configuradas, variantes de flora e geologia, paleta e parâmetros ambientais. Os fungos grandes são formações sólidas e as plantas pequenas usam o grupo de vento dos cogumelos. O Fantasy Foundation recebe apenas os IDs dos novos materiais vegetais em classes de vento já existentes.

## Copas

A correção ocorre no final da colocação natural da árvore W006. O decorador examina os três níveis mais altos dos troncos. Ele fecha os terminais e as faces laterais livres com folhas da mesma paleta. O último nível ganha uma pequena extensão horizontal, onde há ar. Terminais de galhos mais baixos também são fechados quando aparecem rodeados por folhas em pelo menos dois lados da copa. As árvores preservam placers de tronco, raízes, galhos, sorteio e perfil de folhagem. Terreno, troncos e blocos vizinhos existentes continuam ocupando seus espaços. A correção se aplica também às árvores naturais dos perfis W005.2 no gerador novo.

## Reprodução e arquivos

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient` e crie um mundo no tipo Tower of Entropy. Use a seed `42` para repetir a rota registrada abaixo. Com comandos habilitados, `/toe_world_info` exibe o gerador e o perfil local. `/locate biome towerofentropy:silver_forest` funciona logo após a criação do mundo e os demais IDs podem ser localizados do mesmo modo.

- `ExclusiveOverworld.java` registra a fonte dos biomas. `ReforgedBiomes.java` escolhe o perfil ambiental, preserva o caminho anterior e anexa a correção às árvores naturais.
- `TreeFoundation.java` fecha os terminais expostos, e `FloraGeology.java` registra plantas, formações minerais e o bloco dos cogumelos gigantes.
- `validation/exclusive-overworld/bake.cjs` produz os registros, variantes de árvores, recursos visuais e presets. `validation/biomes-reforged` mede o cliente isolado, e os mundos de revisão visual são criados pela interface de `minecraft/run`.
- Os IDs de vento ficam em `shaders/block.properties` e no ZIP do Fantasy Foundation.

## Desempenho da primeira rodada

O ensaio usou a GTX 1050 Ti em janela a 1280×720, a seed 42 e o Fantasy Foundation ativo. As quatro primeiras linhas usam as mesmas posições de câmera da W005.2. O conteúdo em volta da câmera pode variar por causa das manchas W006. RAM é o RSS do processo. VRAM é o pico amostrado da placa em cada cena.

| Cena | FPS médio | 1% low | Tempo médio, ms | P95, ms | RAM, MiB | VRAM, MiB | Quadros acima de 50 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Floresta, posição de referência | 82,47 | 44,00 | 12,13 | 16,09 | 1613 | 1462 | 0 |
| Floresta sombria, copas | 65,84 | 38,04 | 15,19 | 18,38 | 2170 | 1510 | 0 |
| Floresta sombria, chão | 97,86 | 63,57 | 10,22 | 12,11 | 2240 | 1522 | 0 |
| Floresta sombria, travessia | 90,27 | 28,19 | 11,08 | 15,18 | 2467 | 1843 | 2 |
| Floresta de Prata | 71,14 | 22,03 | 14,06 | 17,10 | 2516 | 1565 | 1 |
| Vale Cristalino | 68,07 | 44,09 | 14,69 | 16,75 | 2531 | 1700 | 0 |
| Floresta Primordial | 91,89 | 39,95 | 10,88 | 13,84 | 2330 | 1424 | 0 |
| Bosque de Ametista | 62,76 | 48,51 | 15,93 | 18,27 | 2451 | 1580 | 0 |
| Lagos Encantados | 94,46 | 48,73 | 10,59 | 12,76 | 2510 | 1513 | 0 |
| Floresta de Âmbar | 63,10 | 46,29 | 15,85 | 17,74 | 2469 | 1515 | 0 |
| Vale dos Fungos Gigantes | 63,43 | 50,03 | 15,77 | 18,08 | 2482 | 1503 | 0 |
| Floresta Primordial, travessia | 96,20 | 40,94 | 10,40 | 15,12 | 2516 | 1645 | 0 |

Na travessia de referência, a média passou de 78,19 para 90,27 FPS e o 1% low de 29,54 para 28,19 FPS. O RSS passou de 1.722 para 2.467 MiB. As duas travessias W006 cobriram 403,65 blocos, com chunks prontos nos 300 ticks amostrados. Os 12 períodos de amostra foram registrados. A primeira auditoria pós-travessia da Floresta Primordial consultou o ponto inicial depois de seus chunks saírem da memória. O teste passou a auditar o ponto antes da partida. [Amostras W006](../.logs/w006/benchmark.json) · [Referência W005.2](../.logs/w005-2/benchmark.json)

## Coordenadas de revisão

A seed 42 foi criada pela interface normal. O save da primeira rodada confirmou os sete IDs no chão ou junto à superfície, com chunks completos. Os comandos foram usados após a criação para localizar os biomas e posicionar a câmera. [Menu com o tipo padrão](../.logs/w006/default.png) · [Localização no cliente](../.logs/w006/locate.png) · [Biomas nos chunks gravados](../.logs/w006/playable-biomes.txt)

| Bioma | ID | X, Y, Z |
| --- | --- | --- |
| Floresta de Prata | `silver_forest` | −256, 64, 32 |
| Vale Cristalino | `crystal_valley` | −384, 72, −32 |
| Floresta Primordial | `primordial_forest` | 1280, 88, −768 |
| Bosque de Ametista | `amethyst_grove` | 32, 65, −32 |
| Lagos Encantados | `enchanted_lakes` | −224, 63, 224 |
| Floresta de Âmbar | `amber_forest` | 256, 64, −256 |
| Vale dos Fungos Gigantes | `giant_fungal_valley` | −32, 72, 0 |

A inspeção de blocos na W005.2 encontrou terminais descobertos nas famílias de carvalho e carvalho escuro. A primeira rodada da W006 fechou quatro terminais comparáveis nas mesmas coordenadas. Nessa rodada, a vista aérea ainda mostrou madeira entre camadas de algumas copas. O ajuste final passou a cobrir as laterais dos níveis superiores e os terminais de galhos dentro da copa. [Terminais comparáveis na primeira rodada](../.logs/w006/canopy-paired.json) · [Contagem de flora e geologia por cena](../.logs/w006/signatures.json)

## Repetição com a copa final

| Cena | FPS médio | 1% low | Tempo médio, ms | P95, ms | RAM, MiB | VRAM, MiB | Quadros acima de 50 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Floresta, posição de referência | 81,33 | 33,88 | 12,30 | 15,53 | 2103 | 1437 | 0 |
| Floresta sombria, copas | 64,99 | 39,79 | 15,39 | 17,82 | 1829 | 1540 | 0 |
| Floresta sombria, chão | 97,04 | 74,01 | 10,30 | 12,34 | 1635 | 1551 | 0 |
| Floresta sombria, travessia | 90,56 | 42,30 | 11,04 | 15,08 | 1638 | 1858 | 0 |
| Floresta Primordial, travessia | 180,86 | 53,57 | 5,53 | 7,77 | 1659 | 1451 | 1 |

A repetição passou e ambas as travessias mantiveram chunks prontos nos 300 ticks amostrados. Na rota comparável à W005.2, o FPS médio foi de 78,19 para 90,56, o 1% low de 29,54 para 42,30 e o P95 de 18,98 para 15,08 ms. Na vista de referência da floresta, a média caiu de 109,19 para 81,33 FPS. A travessia primordial final ocorreu mais cedo na sequência, com uma amostra distinta de chunks previamente carregados. [Medições finais](../.logs/w006/benchmark-final.json) · [Log da repetição](../.logs/w006/bench-final.log)

## Inspeção da copa final

A leitura dos chunks de teste encontrou oito terminais de carvalho e carvalho escuro que ganharam folha imediatamente acima, comparando o mesmo tipo de madeira na mesma coordenada. Quatro exemplos também ficaram rodeados por folhas nas quatro faces laterais. Na amostra final ampla, os dois terminais marcados pela heurística estavam sob um bloco de cogumelo gigante e sob um galho horizontal. Esses blocos foram preservados. [Comparação de estados dos blocos](../.logs/w006/final-canopy-audit.json)

A vista do Vale Cristalino foi repetida na mesma posição e no mesmo ângulo depois do ajuste. Na captura final, a folhagem cobre os blocos de madeira que apareciam no alto das copas azuis da primeira rodada. [Primeira rodada](../.logs/w006/crystal_valley-aerial.png) · [Copa final](../.logs/w006/final-crystal_valley-aerial.png)

## Capturas do cliente jogável com a copa final

As imagens de gameplay abaixo são PNGs nativos do Minecraft a 1280×720. A rota usou modo espectador para enquadrar elementos que já estavam gerados no mundo.

| Região | Panorama | Flora | Geologia |
| --- | --- | --- | --- |
| Floresta de Prata | [Copa prateada](../.logs/w006/final-silver_forest-aerial.png) | [Sinos de prata](../.logs/w006/final-silver_forest-flora.png) | [Pedra de prata](../.logs/w006/final-silver_forest-mineral.png) |
| Vale Cristalino | [Encosta mineral](../.logs/w006/final-crystal_valley-aerial.png) | [Flores cristalinas](../.logs/w006/final-crystal_valley-flora.png) | [Agulhas de cristal](../.logs/w006/final-crystal_valley-mineral.png) |
| Floresta Primordial | [Copas e árvores antigas](../.logs/w006/final-primordial_forest-aerial.png) | [Sub-bosque](../.logs/w006/final-primordial_forest-flora.png) | [Pedra ancestral](../.logs/w006/final-primordial_forest-mineral.png) |
| Bosque de Ametista | [Bosque e borda](../.logs/w006/final-amethyst_grove-aerial.png) | [Lanternas vegetais](../.logs/w006/final-amethyst_grove-flora.png) | [Cristais de ametista](../.logs/w006/final-amethyst_grove-mineral.png) |
| Lagos Encantados | [Bacia e margens](../.logs/w006/final-enchanted_lakes-aerial.png) | [Juncos e vegetação de margem](../.logs/w006/final-enchanted_lakes-flora.png) | [Vidro lacustre](../.logs/w006/final-enchanted_lakes-mineral.png) |
| Floresta de Âmbar | [Copas douradas](../.logs/w006/final-amber_forest-aerial.png) | [Orquídeas de âmbar](../.logs/w006/final-amber_forest-flora.png) | [Pedra de âmbar](../.logs/w006/final-amber_forest-mineral.png) |
| Vale dos Fungos Gigantes | [Cogumelos-lúmen](../.logs/w006/final-giant_fungal_valley-aerial.png) | [Chapéus-lúmen](../.logs/w006/final-giant_fungal_valley-flora.png) | [Pedra de esporos](../.logs/w006/final-giant_fungal_valley-mineral.png) |

As duas imagens fixas da Floresta de Prata registram o sino de prata em instantes diferentes. O mapeamento do shader também foi conferido para folhas, flores, samambaias, juncos, cogumelos pequenos, trepadeiras e vegetação rasteira das etapas anteriores. A validação visual foi amostral. [Primeiro quadro](../.logs/w006/final-silver_forest-flora.png) · [Segundo quadro](../.logs/w006/final-silver_forest-wind.png) · [Diferença no ZIP do shader](../.logs/w006/shader-diff.txt)

Quatro árvores com tronco vertical foram conferidas também no save jogável final. Cada folha superior estava gravada como folha natural, a distância 1 do tronco. A taiga foi inspecionada no mesmo cliente. [Árvore dourada por cima](../.logs/w006/final-oak-top.png) · [Árvore dourada de lado](../.logs/w006/final-oak-side.png) · [Carvalho escuro em tinta](../.logs/w006/final-dark-oak-1-top.png) · [Carvalho escuro azul](../.logs/w006/final-dark-oak-2-top.png) · [Segundo carvalho escuro azul](../.logs/w006/final-dark-oak-3-top.png) · [Taiga](../.logs/w006/final-taiga.png) · [Blocos do save jogável](../.logs/w006/final-playable-canopies.txt) · [Transição](../.logs/w006/final-transition.png)

A seed 42 com o ajuste final reabriu pela lista de mundos e informou novamente os 48 perfis. Na seed 123456789, criada pelo mesmo fluxo, `/locate biome` encontrou a Floresta Primordial em X −1529, Y 68, Z −1711. O hash do `level.dat` do save preexistente foi preservado, assim como `run/options.txt`. [Reabertura da seed 42](../.logs/w006/final-reopened.png) · [Localização na segunda seed](../.logs/w006/final-seed-123456789-locate.png) · [Dados da segunda seed](../.logs/w006/alternate-save.json) · [Preservação do save](../.logs/w006/save-preservation.json) · [Pacote de capturas](../.logs/w006/W006-capturas.zip)

O Polymesh R3 passou ao reabrir uma cópia da seed 42 final. Com o personagem no chão e em terceira pessoa, foram registradas 294 chamadas de desenho e o campo de fallback ficou vazio. A auditoria do save jogável abrangeu 4.360 chunks completos. [Teste do Polymesh R3](../.logs/w006/reopen-r3.log) · [Auditoria do save final](../.logs/w006/final-save-audit.json) · [Build do JAR](../.logs/w006/release-build.log)
