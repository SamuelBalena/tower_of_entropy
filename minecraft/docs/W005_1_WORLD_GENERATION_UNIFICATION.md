# W005.1 Unificação da geração e integração jogável

## Causa reproduzida

O save existente auditado na instância habitual usa `minecraft:overworld` no gerador do Overworld em `level.dat`. Essa configuração ativa a geração padrão vanilla, embora `mod:towerofentropy`, Oculus e Embeddium estejam entre os pacotes habilitados. Um segundo mundo descartável criado pela interface do `runClient` anterior, com seed 42 e o tipo Default selecionado, gravou a mesma configuração. A auditoria W005 selecionava explicitamente `towerofentropy:biomes_reforged`, que passava pelas condições de ativação. O isolamento também afetava flora, geologia e árvores adicionais.

O `runClient` habitual usa `minecraft/run`, classes de desenvolvimento e recursos de `sourceSets.main`. Os inits de QA anteriores acrescentavam código de teste e diretórios isolados. O perfil de bioma, as texturas e o Color Lock vinham da mesma fonte de produção. O shader selecionado já era o Fantasy Foundation ativo, com ZIP idêntico no projeto e em `run/shaderpacks`. As 11 folhas W003 herdam `tintindex: 0` do modelo vanilla de folhas e usam texturas RGB próprias. A busca nas fontes de produção encontrou zero registradores de cor para esses IDs, portanto a folhagem personalizada usa o multiplicador neutro. As 11 texturas tinham zero pixels opacos em que o canal verde superava vermelho e azul, e todas estavam mapeadas no material de vento 11202. A causa reproduzida é a escolha de worldgen, confirmada mesmo num mundo novo. A idade dos chunks pode preservar folhas antigas em saves existentes.

## Correção

O datapack distribuído com o mod define `minecraft:normal` com as mesmas dimensões do preset W005. O menu o apresenta como **Tower of Entropy**. Assim o fluxo vanilla de criação escolhe diretamente a variante consolidada, com a chave de parâmetros `towerofentropy:biomes_reforged`. Essa chave já ativa a geografia W001.1, as famílias W003, o Color Lock e os 41 perfis W005 que usam os blocos e as features de flora e geologia W004. A composição reaproveita o posicionamento W004 através dos perfis W005, evitando a duplicação das tentativas dos dois presets. O Nether, o End e os gráficos continuam com os mesmos recursos.

Os cinco presets históricos conservam suas chaves e agora têm rótulos de QA e legado. **Vanilla Control (QA)** usa o gerador vanilla para comparações. Os saves persistem o gerador e a configuração por dimensão. Chunks novos de um save vanilla anterior continuam usando sua configuração anterior. Chunks gravados, mudas plantadas à mão e construções conservam seus blocos. Uma eventual migração deve ser feita em cópia e avaliada à parte por causa das fronteiras de terreno e da troca de materiais.

`/toe_world_info` informa a versão instalada, dimensão, pasta de execução, configuração de noise, sistemas ativos, quantidade de perfis registrados e identidade local. O jogo persiste a configuração do gerador. O preset padrão e o alias W005 compartilham essa configuração, então um save existente por si só não permite distinguir qual deles foi escolhido na tela. O log de Oculus e a assinatura do ZIP completam o diagnóstico gráfico.

## Arquivos

- `data/minecraft/worldgen/world_preset/normal.json` e `data/towerofentropy/worldgen/world_preset/vanilla_control.json` definem entrada padrão e controle.
- `data/minecraft/tags/worldgen/world_preset/normal.json` disponibiliza o controle no menu. As traduções etiquetam as opções e o diagnóstico.
- `ReforgedBiomes.java` registra o diagnóstico de leitura. `validation/biomes-reforged` separa padrão consolidado e controle vanilla.
- `AGENTS.md`, `README.md` e `docs/ROADMAP.md` registram a regra permanente de integração na instância habitual.

## Validação

### Fluxo real em janela

Usei o `runClient` de `minecraft/run` com a interface normal de Singleplayer. Preenchi nome e seed, deixando intocados tipo de mundo, estruturas e datapacks. Na seed 42 mantive Sobrevivência e comandos desativados ao criar o mundo. Nas outras seeds habilitei comandos para os teletransportes depois da criação. A seleção do mundo e os passos de criação foram capturados diretamente da janela do Minecraft. As rotas naturais e a galeria são evidências separadas.

| Evidência | Capturas |
| --- | --- |
| Tipo padrão antes e depois | [Default anterior](../.logs/w005-1/before-world-tab.png) · [Tower of Entropy selecionado automaticamente](../.logs/w005-1/final-default.png) |
| Copas da seed 42 | [Controle anterior com o mesmo shader](../.logs/w005-1/before-natural.png) · [Padrão consolidado com shader](../.logs/w005-1/after-natural-42.png) · [Controle sem shader](../.logs/w005-1/after-natural-42-no-shader.png) |
| Diagnóstico em Sobrevivência | [Sistemas ativos e perfil local](../.logs/w005-1/after-diagnostic.png) |
| Seed 123456789 | [Selva](../.logs/w005-1/jungle-123456789.png) · [Mangue](../.logs/w005-1/mangrove-123456789.png) · [Pântano](../.logs/w005-1/swamp-123456789.png) · [Campos alpinos](../.logs/w005-1/meadow-123456789.png) |
| Seed −8675309 | [Taiga nevada](../.logs/w005-1/taiga-negative.png) · [Pinheiros antigos](../.logs/w005-1/pine-negative.png) · [Cristais e seixos na transição do deserto](../.logs/w005-1/desert-geology-negative.png) · [Badlands](../.logs/w005-1/badlands-negative.png) |

A auditoria por textura e material está em [leaf-resources.csv](../.logs/w005-1/leaf-resources.csv). O digest SHA-256 do ZIP efetivamente selecionado no Oculus era `3C2AA21F1EE7591DF6A8204E30995D60FF994083F4AFC5F637C64808C0A90FE9` antes e depois da correção. Os dois clientes carregaram esse mesmo pacote.

### Chunks e perfis observados

| Mundo criado pela interface | Chunks completos | Folhas vanilla | Folhas Tower of Entropy | Tipos de decoração Tower of Entropy |
| --- | ---: | ---: | ---: | ---: |
| Controle anterior, seed 42 | 841 | 252.596 | 0 | 0 |
| Padrão W005.1, seed 42 | 841 | 0 | 251.509 | 26 |
| Padrão W005.1, seed 123456789 | 1.852 | 0 | 480.681 | 34 |
| Padrão W005.1, seed −8675309 | 2.072 | 0 | 206.052 | 33 |

As três seeds consolidadas totalizaram **4.765 chunks completos**, com **938.242 folhas coloridas**, incluindo 210.543 nas bordas dos chunks. A auditoria foi feita antes da montagem da galeria. A geração da seed 123456789 apresentou 34 IDs decorativos, incluindo toda a coleção W004 e o cogumelo-lanterna W005. O diagnóstico no spawn da seed 42 confirmou o perfil local da Floresta Sombria. A inspeção visual visitou ainda selva, mangue, pântano, campos alpinos, taiga nevada, taiga de pinheiros antigos, deserto, badlands e a região de bétulas localizada no próprio jogo. Os 41 perfis estão registrados. A revisão visual individual de todos os perfis ainda está pendente. [Auditoria dos saves jogáveis](../.logs/w005-1/playable-audit.json)

O save preexistente `New World` conservou a assinatura SHA-256 de seu `level.dat` e a configuração `minecraft:overworld`. Sua auditoria foi somente em leitura. Os mundos de teste ficam em `minecraft/run/saves`, com o prefixo `New World W0051`.

### Determinismo

A mudança de entrada conserva o mesmo JSON de dimensões e a mesma chave de noise da W005 final. A investigação de posições das folhas continua registrada com 69,9% de coincidência no ensaio W005 e 68,1% no controle W004. A comparação deve separar a criação de chunks, a ordem de carregamento e a simulação posterior. No diagnóstico desta tarefa, a divergência que produzia copas verdes tinha outra origem confirmada, o uso de duas configurações de gerador diferentes.

### Paletas, vento e recursos

A galeria W003 foi montada pelo cliente habitual em uma plataforma temporária no mundo descartável −8675309, depois do salvamento usado para a auditoria natural. O comando reportou 12 de 12 árvores, cobrindo os 11 IDs de folhas. As capturas registram cor, silhueta, recorte e sombras em condições de luz diferentes. [Dia](../.logs/w005-1/palette-day.png) · [Noite](../.logs/w005-1/palette-night.png) · [Sem shader](../.logs/w005-1/palette-no-shader.png) · [Relatório do comando](../.logs/w005-1/palette-command.png)

O shader percorre a mesma deformação em `world.vsh` e `shadow.vsh`. Os IDs preservam os grupos de movimento de folhas, flores, samambaias, gramíneas, mudas, cogumelos, trepadeiras, cultivos, bambu, cana, cactos e plantas aquáticas. Confirmar todos os mapeamentos e visualizar a paleta global é uma cobertura diferente de medir o deslocamento de cada espécie. A câmera fixa na margem do mangue registrou deslocamento entre quadros nas extremidades da vegetação baixa e nas folhas pendentes. O tronco à direita fornece uma referência estática. A revisão visual individual de flexibilidade, sombras e vento continua pendente. [Quadro A](../.logs/w005-1/bank-wind-a.png) · [Quadro B](../.logs/w005-1/bank-wind-b.png)

O manifest dos saves criados pela interface registra `mod:towerofentropy`, Embeddium, Oculus e Polymesh. O cliente habitual carregou o shader ativo. O log de lançamento identifica `MOD_DEV`; o ambiente usa as classes e recursos do workspace em vez de selecionar um JAR de release na pasta `run/mods`. O fluxo jogável observado manteve os mesmos IDs de dimensões, blocos e recursos persistidos.

Os chunks auditados continham 31 dos 41 IDs de bioma com perfil. As notas de captura indicam quais regiões receberam inspeção visual. [Log antes](../.logs/w005-1/before-ui.log) · [Log final do cliente habitual](../.logs/w005-1/final-ui.log)

| Rota adicional no cliente habitual | Capturas |
| --- | --- |
| Florestas da seed −8675309 | [Bétulas localizadas no jogo](../.logs/w005-1/birch-negative.png) · [Floresta comum na transição](../.logs/w005-1/forest-negative.png) |
| Flora natural de margem | [Caniço e trepadeiras no mangue](../.logs/w005-1/bank-wind-a.png) |
| Persistência da seed 42 | [Diagnóstico após reabrir pela lista](../.logs/w005-1/reopened-42.png) · [Terceira pessoa no cliente habitual](../.logs/w005-1/reopened-r3.png) |

## Teste manual

A partir de `minecraft`, abra `.\scripts\gradle.ps1 runClient --console=plain`, entre em **Singleplayer → Create New World** e crie o mundo. O item **Tower of Entropy** já vem selecionado. Use a seed `42` para repetir o spawn com a Floresta Sombria. A seed `123456789` tem a selva perto de X −1440, Z −1552 e o mangue perto de X −1792, Z −1616. Na seed `-8675309`, a transição com cristais fica perto de X −2337, Y 81, Z 452. `/toe_world_info` confere os sistemas ativos a partir de dentro do mundo.

O teste antigo foi reproduzido com um save descartável. A primeira tentativa de captura do desktop registrou outra janela. Essa imagem foi descartada, e as evidências foram capturadas apenas da janela do Minecraft.

## Desempenho

GTX 1050 Ti, janela com framebuffer de 1280 × 720, VSync desligado e o mesmo ZIP Fantasy Foundation nas duas entradas. Cada cena teve cerca de 6 s de aquecimento e 15 s de coleta. As passagens usaram a seed 42, a mesma rota, os mesmos ângulos e cópias das preferências do cliente. RAM é o RSS do processo no fechamento da coleta. VRAM é o pico observado do dispositivo. O limiar de travamento foi quadro acima de 50 ms. A matriz é diagnóstica, com uma passagem por variante.

| Cena | Entrada | FPS | 1% low | Média ms | P95 ms | P99 ms | RAM MiB | VRAM MiB | Quadros > 50 ms |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Floresta comum | W005 legado | 101,58 | 38,19 | 9,84 | 13,31 | 15,41 | 1.776 | 1.642 | 0 |
| Floresta comum | W005.1 padrão | 100,51 | 38,74 | 9,95 | 13,50 | 15,55 | 2.064 | 1.669 | 0 |
| Floresta Sombria | W005 legado | 55,34 | 37,03 | 18,07 | 20,59 | 22,05 | 1.790 | 1.841 | 0 |
| Floresta Sombria | W005.1 padrão | 56,19 | 38,45 | 17,80 | 20,22 | 21,31 | 2.013 | 1.794 | 0 |
| Sub-bosque | W005 legado | 100,81 | 74,46 | 9,92 | 11,76 | 12,38 | 1.749 | 1.761 | 0 |
| Sub-bosque | W005.1 padrão | 101,38 | 75,32 | 9,86 | 11,95 | 12,20 | 1.878 | 1.750 | 0 |
| Voo e carregamento | W005 legado | 78,09 | 32,73 | 12,81 | 18,85 | 24,91 | 1.801 | 2.137 | 0 |
| Voo e carregamento | W005.1 padrão | 78,02 | 38,21 | 12,82 | 18,93 | 22,77 | 1.872 | 2.118 | 0 |

O voo W005 legado percorreu 403,7 blocos e registrou o chunk sob a câmera em 300 de 300 ticks.

O voo W005.1 padrão percorreu 403,7 blocos e registrou o chunk sob a câmera em 300 de 300 ticks.

A consulta síncrona do chunk ainda indisponível na cena Floresta comum em W005 legado levou 2.044,7 ms. A consulta pode incluir geração e preparação de dependências.

A consulta síncrona do chunk ainda indisponível na cena Floresta comum em W005.1 padrão levou 1.282,7 ms. A consulta pode incluir geração e preparação de dependências.

O panorama da Floresta Sombria variou 1,53% no FPS médio. O resultado histórico de 33,6 para 23,5 FPS no 1% low entre W004 e W005 permanece registrado. O voo desta rodada mede a diferença entre dois pontos de entrada da mesma W005, em outra cena. O teste extrapola apenas até a rota e a janela medidas.

[Frames, TP e medição de chunks](../.logs/w005-1/benchmark.json) · [Controle legado](../.logs/w005-1/bench-legacy.log) · [Padrão consolidado](../.logs/w005-1/bench-normal.log)

A auditoria dos saves do benchmark encontrou 1678 chunks completos em comum, com 70,37% de coincidência das posições das folhas e 99,50% de acordo de cor nas posições compartilhadas. Os dois geradores persistem a mesma configuração. Este ensaio mantém em aberto a origem da variação espacial. [Auditoria em saves do benchmark](../.logs/w005-1/benchmark-world-audit.json)

## Estado da entrega

O JAR de produção foi compilado e reobfuscado. [Build](../.logs/w005-1/build.log) Na cópia do mundo 42 da instância habitual, o Polymesh R3 registrou 318 desenhos em terceira pessoa no chão. [Teste R3](../.logs/w005-1/r3.log) A W005.1 aguarda aprovação manual. A inspeção visual integral de perfis e plantas permanece aberta.
