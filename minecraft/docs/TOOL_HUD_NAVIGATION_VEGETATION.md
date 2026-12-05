# Ferramentas, HUD imersiva, navegação e vegetação

## Ferramentas

O machado usa `UAL_sword`, clipe de `CombatMove.LIGHT_ATTACK_A`. A picareta usa `UAL_heavy`, clipe de `CombatMove.HEAVY_ATTACK`. Um controlador separado aplica as poses do torso, braços e antebraços do clipe à base visual do personagem. A diferença de translação da pelve é neutralizada e a posição, movimento, mira, seleção, durabilidade e quebra continuam nas rotas existentes. O controlador fica no cliente e independe da máquina de estados do combate.

Os ciclos duram aproximadamente 0,96 s no machado, 1,47 s na picareta e 0,83 s na pá. O peso da pose cai no fim do ciclo e sobe ao iniciar o seguinte. A fase é preservada quando a mineração continua com a mesma ferramenta. Pá e enxada deixam o antigo gesto senoidal compartilhado e passam a usar preparação, impacto e recuperação no rig R3, com inclinação do torso e posicionamento específico da segunda mão. O catálogo registra `AS_DigWithShovel` e `AS_FarmerUsingHoe`. A busca local encontrou suas referências no inventário, sem arquivos retargetados e integráveis no runtime.

## HUD e navegação

- O minimapa mantém o norte para cima e a seta superior vermelha. Seu recorte usa transparência na própria textura de 144 × 144 pixels, com área útil de 128 × 128, borda dourada circular e teste radial para manter os marcadores dentro do recorte. A bússola horizontal permanece acima.
- **I** aproxima e **U** afasta. Os diâmetros amostrados são 64, 128, 256, 512 e 1.024 blocos. **O** pertence ao Oculus. O zoom fica em `minimapZoomLevel`, com leitura da preferência anterior `minimapBlocksPerPixel` até a primeira alteração. O World Map mantém a própria escala e a roda do mouse.
- O mapa usa somente a cartografia existente. O buffer tem 20.736 pixels e é atualizado por faixas de linhas. Aumentar sua escala geográfica preserva as áreas desconhecidas e a consulta a chunks já disponíveis.
- Waypoints visíveis usam os dados da dimensão corrente. Os oito mais próximos e o destino priorizado disputam o mesmo limite de oito marcadores. O feixe mede três blocos de altura e 0,15 bloco de largura até 120 m. O ponto rastreado pode exibir direção no minimapa e rótulo angular fora dos chunks carregados até o limite configurado, inicialmente 4.096 m. O rótulo mostra nome e distância 3D arredondada em metros. Pontos antigos sem altitude confiável continuam disponíveis nos mapas.
- No World Map, abra o waypoint e use **Mostrar feixe**, **Ocultar feixe** ou **Rastrear**. A ocultação individual é salva pelo UUID em `hiddenWorldWaypoints`. O feixe e os textos são renderizados no cliente. O World Map continua gerenciando edição, exclusão e confirmação de viagem.
- A vida, a fome e a hotbar usam relógios independentes. O padrão é oito segundos até iniciar a ocultação e 375 ms de fade. Dano ou cura reexibem a vida, alimentação e variações de fome reexibem a fome, e uso de itens ou troca na hotbar reexibe a hotbar. Em combate, as três ficam visíveis. Vida e fome críticas ficam visíveis a partir de 30% ou menos. O ar continua visível quando necessário. F1 mantém a função geral.
- As preferências estão em `minecraft/run/config/towerofentropy-hud-client.toml`. Use `immersiveHud = false` para HUD permanente, ou ajuste `dynamicResourceBars`, `dynamicHotbar`, `immersiveHudIdleSeconds`, `immersiveHudFadeMilliseconds` e `immersiveCriticalFraction`. Use `worldWaypointMarkers`, `worldWaypointNames`, `worldWaypointDistance`, `worldWaypointRange` e `worldWaypointBeamOpacity` para a apresentação mundial.

Referência funcional da navegação e do zoom. [Xaero’s Minimap](https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap)

## Árvores e geologia

Foram revisadas 27 árvores com troncos de carvalho, carvalho escuro, bétula e pinheiro. Os placers de carvalho comum, bétula, carvalho escuro e pinheiro substituem as formas customizadas com volume extra. A cerejeira dos perfis que a usam continua com a geometria nativa. O gancho de cor aplica a paleta do bioma na colocação da árvore, inclusive pelo crescimento em mundo com geração consolidada. O decorador de expansão da copa deixa de ser adicionado e as pontas artificiais saem das configurações. As vinhas usam a folha de suporte e descem até três blocos, com distância da base dos troncos. A distribuição das árvores e os dados dos gramados permanecem válidos.

A auditoria encontrou afloramentos de pedra `moon_outcrop`, `gloam_outcrop`, `rime_outcrop`, `mire_outcrop` e `cinder_outcrop`, mais `azure_crystal`, `cyan_crystal`, `violet_crystal`, `rose_crystal`, `pearl_crystal`, `amethyst_cluster` e `crystal_needle` nas paletas de geodos. As features `w004_mineral`, `w006_amethyst_grove_geology` e `w006_crystal_valley_geology` usam `minecraft:no_op`. O modificador mineral W004 foi desativado e os dois perfis W006 deixaram de chamar essas features. Outras 20 paletas mistas foram filtradas. A auditoria de todos os arquivos configurados encontrou zero ocorrências dos IDs retirados nas paletas de geração.

Os blocos registrados continuam disponíveis para carregar chunks antigos. As mudanças atingem geração futura e crescimento futuro. Não é necessária migração ou limpeza de blocos gravados nos mundos existentes.

## Teste e reversão

Execute `.\scripts\gradle.ps1 runClient` em `minecraft`. Teste ferramentas em Sobrevivência, coloque um destino pelo World Map, verifique a borda circular com os níveis extremos de zoom e aguarde o fade na exploração. Compare troncos e copas em regiões recém-geradas. Para reverter, restaure os arquivos desta etapa e abra novamente o cliente. A geologia antiga reaparece somente em geração posterior à reversão.

## Resultados técnicos

- O gradle compilou e abriu o cliente habitual com Fantasy Foundation e Polymesh R3. Os scripts de geometria de combate, rolamento e locomoção passaram em 60, 104 e 43 verificações. O teste Gradle informa `NO-SOURCE`.
- A criação pela interface padrão abriu mundos descartáveis em Sobrevivência nas seeds `-6139378123452116227` e `42`. O servidor confirmou a Elytra inicial no primeiro personagem novo e o mundo foi reaberto após reiniciar. Na seed 42, o log registrou 23.536 ms na preparação da área inicial. Esse valor é uma amostra de inicialização, sem equivalência com uma taxa de geração de chunks.
- As capturas mostram a floresta gerada, a HUD recolhida, a vida reexibida após 4 pontos de dano, a hotbar reexibida ao trocar de slot, o mapa circular nos cinco níveis e a abertura do mapa mundial.
- O waypoint rosa foi criado pela interface, apareceu no mundo com feixe, nome e distância, e o registro permaneceu acessível após reiniciar. A caixa de confirmação de viagem permaneceu disponível na interface do waypoint. O controle individual alterou a preferência do UUID.
- Os quatro slots foram exercitados em Sobrevivência. Picareta, machado e pá quebraram os alvos esperados com um ponto de desgaste cada. A enxada preparou a terra e teve seu desgaste confirmado. O status do servidor continuou fora de combate. Há capturas da picareta, do machado e da pá durante a ação.
- A auditoria `feature-audit.json` registra os 12 blocos de geodos, as três features esvaziadas e zero referências em paletas de geração. A leitura de 5.202 chunks gravados nas duas seeds encontrou zero ocorrências dos IDs retirados. A visita ao ponto localizado no Vale de Cristal ficou pendente porque o comando de altura exigia um chunk já carregado.
- O carvalho e a cerejeira cresceram de mudas no mundo descartável. O servidor confirmou os dois troncos e a captura mostra copas rosas apoiadas sobre troncos acessíveis.

### Desempenho em janela

GTX 1050 Ti e framebuffer de 1280 × 720. Na mesma floresta, a coleta alternou minimapa a 1.024 blocos e minimapa oculto por três passagens cada. Houve 2 s de aquecimento e 5 s de amostragem por passagem.

| Métrica | Minimapa ativo | Minimapa oculto |
| --- | --- | --- |
| FPS médio | 71,64–73,48 | 72,25–73,32 |
| 1% low | 56,24–58,03 | 47,99–60,20 |
| Frametime médio | 13,609–13,959 ms | 13,638–13,840 ms |
| P95 | 16,032–16,396 ms | 15,715–17,744 ms |
| P99 | 16,851–17,009 ms | 16,366–19,835 ms |
| Heap ocupado ao final | 1.362–1.472 MiB | 957–1.064 MiB |
| Quadros de 33,33 ms ou mais | 0 | 0 |

A VRAM total do dispositivo durante a coleta foi de 1.501–1.508 MiB. As amostras de heap variam com a coleta de lixo. A medição não permite atribuir aquela diferença de heap ao minimapa. A comparação com a revisão anterior, o tempo de geração, os demais zooms, as variações de HUD e os cenários em movimento continuam pendentes.

Os 428 tiles produzidos pelos dois mundos de QA somaram 486.336 bytes em disco. Os dois mundos e seu cache foram arquivados. Os hashes de `New World/level.dat`, `options.txt` e `oculus.properties` coincidiram com os registrados antes do teste.

As capturas do cliente, a auditoria, os logs e a amostra de VRAM ficam em `.logs/immersive-world`. Gravações contínuas em velocidade normal e a matriz completa de waypoint, dimensão, morte e viagem rápida ainda aguardam validação. A aprovação visual é manual.
