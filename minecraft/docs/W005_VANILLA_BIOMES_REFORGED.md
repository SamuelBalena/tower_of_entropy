# W005 Vanilla Biomes Reforged

> Desde a W005.1, a criação padrão usa a geração consolidada. Os presets deste relatório são controles históricos disponíveis para QA. [Integração padrão](W005_1_WORLD_GENERATION_UNIFICATION.md)

A W005 dá identidades próprias aos biomas vanilla do Overworld usando a geografia W001.1, as famílias de árvores W003 e os recursos de flora e geologia W004. A composição foi liberada para teste em mundo novo e aguarda aprovação artística.

## Teste no cliente habitual

1. Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --console=plain`.
2. Crie um mundo em Criativo, na aba Mundo, com **Tower of Entropy — Biomas Reformulados (W005)**. Use `42`, `123456789` ou `-8675309`. Ative o Fantasy Foundation no Oculus para observar o vento e os materiais.
3. Use `/toe_biome_gallery` para listar os perfis e `/toe_biome_gallery dark_forest` para localizar o bioma e receber um comando de teleporte sugerido. Esse comando procura no mundo atual, inicialmente até 4.800 blocos. Para observar outra parte da mesma região, faça a busca de outra origem.
4. Use `/toe_biome_gallery sample dark_forest` para construir uma amostra em área livre. Em um mundo descartável, voe pelo menos 10 blocos acima do terreno e deixe cerca de 36 × 36 blocos livres a sudeste e 32 de altura. Os blocos da bandeja persistem no save. Os comandos `/toe_tree_gallery` e `/toe_flora_gallery` continuam disponíveis.

Para voltar a um controle, selecione o preset anterior ao criar outro mundo ou abra o save que já usa esse preset. A opção tem efeito sobre a geração de um save novo. Os registros de terreno e blocos usados pelos saves anteriores continuam no mod.

## Inventário anterior à implementação

| Fundação | Recursos reaproveitados |
| --- | --- |
| W001 e W001.1 | Presets `world_expansion` e `world_expansion_refined`, noise settings, density functions e clima multi-noise do Overworld |
| W002 | Documentação da retirada do Distant Horizons e perfil habitual Embeddium/Oculus |
| W003 | Seis famílias com 12 configured features, onze cores, modificadores Forge por tags, filtro de preset, galeria e Color Lock no `WorldGenRegion#setBlock` |
| W004 | Preset próprio, 33 blocos, paletas, 11 conjuntos de features e galerias, colocação de piso, margem, água, decoração pendente, rochas e troncos |
| S007 e shader | Pacote, passes de geometria e sombra, IDs de materiais, vento de vértices, recursos protegidos de céu, nuvens, clima, água e lava |
| QA e entrega | Clientes isolados em `.logs`, scripts Gradle/PowerShell, capturas, amostragem de frames, auditoria de chunks e regra da instância `minecraft/run` |

Foram consultados os relatórios W001, W001.1, retirada W002, fundação e refino W003, Color Lock, W004, S007, refino S007, roadmap e AGENTS. As referências de composição foram os agrupamentos e clareiras de Geophilic, a leitura cromática regional de Regions Unexplored e Oh The Biomes We've Gone, o uso de recursos compartilhados de Terralith, a relação entre silhueta e espaçamento de Dynamic Trees e a separação entre terreno e composição ambiental ilustrada por Tectonic. [Geophilic](https://modrinth.com/datapack/geophilic) · [Regions Unexplored](https://modrinth.com/datapack/regions-unexplored) · [Oh The Biomes We've Gone](https://modrinth.com/mod/oh-the-biomes-weve-gone) · [Terralith](https://modrinth.com/datapack/terralith) · [Dynamic Trees](https://github.com/DynamicTreesTeam/DynamicTrees) · [Tectonic](https://modrinth.com/datapack/tectonic)

## Arquitetura e recursos

- `ReforgedBiomes.java` registra os perfis de datapack, a composição ambiental e o comando. Os perfis estão em `data/minecraft/towerofentropy/environment_profile`, indexados pelo identificador vanilla. A receita autoral e regenerável está em `validation/biomes-reforged/bake.cjs`.
- Cada perfil declara pesos de cor representados por entradas repetidas, árvores por configured feature, tentativas máximas, grupos de detalhes com raridade e uma descrição atmosférica. A descrição serve como referência para futuras associações de clima visual e fauna. O shader atual continua dirigindo neblina e céu.
- `environment_composition` é uma placed feature com biome modifier. Ela verifica dimensão e noise settings antes de fazer consultas de terreno. Os filtros W003 e W004 continuam selecionando seus presets. A W005 passa pelas próprias paletas, usando a mesma implementação e os mesmos blocos W004. O noise settings da W005 é uma cópia byte a byte do W001.1. A fonte e os registros dos biomas permanecem vanilla.
- O patch `w005_crown.js` adapta o provedor de folhas uma vez por `TreeFeature` no preset W005. A cor vem do perfil e da mancha na posição de origem da árvore. Decoradores, forma da copa, tronco, raízes e opções de crescimento são reaproveitados. O Color Lock de `ForestPalette.java` continua cobrindo escritas de folhas vanilla fora desse caminho, incluindo estruturas. Essas escritas usam cor regional na posição do bloco.
- A densidade suplementar varia em ondas espaciais de baixa frequência. Cada árvore suplementar exige espaço aberto acima do piso. Na Floresta Sombria, a configuração final limita a tentativa adicional a uma por chunk elegível e reduz o peso da árvore ancestral. Raiz da árvore e início de cada mancha são comparados com o bioma local. Elementos como pedras claras, margens da W004 e cristais frios são compartilhados nos ecótonos. O acréscimo de árvores é limitado a cinco tentativas por chunk, com limite menor nas áreas abertas e de árvores antigas. Geração vanilla continua oferecendo árvores, flores, cogumelos gigantes e recursos de sobrevivência.
- As tentativas de árvores e de detalhes usam sequências aleatórias separadas. Os detalhes verificam suporte, espaço disponível e água quando exigida. Candidatos no chunk com referências de estrutura são evitados na composição W005. A política é conservadora e pode deixar também áreas livres sobre estruturas subterrâneas mais abertas. A verificação cobre o chunk que inicia a composição e requer inspeção adicional para expansão de copas e manchas a partir de chunks vizinhos.
- `FloraGeology.java` reutiliza o posicionamento W004 e acrescenta os substratos de mineral e gelo usados pela W005. Um novo bloco, `sapphire_lantern_cap`, reutiliza o modelo e a textura de cogumelo celeste. Ele tem item, tradução, loot e luz Minecraft 4. O material 11216 acrescenta emissividade visual 0,25. O bloom usa o sistema já presente no shader.
- `ReforgedLeafLoot.java` recupera a tabela de saque vanilla da espécie inferida pelo gradiente de distância até o tronco nas folhas naturais W005. O fallback quando o tronco já saiu é carvalho. Folhas de cor compartilhada em copas interligadas podem seguir o tronco vizinho mais próximo. O item colorido continua vindo das ferramentas já aceitas pelo loot W003.
- Os arquivos de shader alterados são `block.properties`, `lib/vegetation.glsl` e `lib/materials.glsl`. A vegetação continua animada nos passes do mundo e de sombras. Brotos, flores e folhas usam categorias anteriores. Cactos, cogumelos gigantes e vegetação rígida recebem movimento mínimo. Ambas as metades das flores altas usam a mesma amplitude e deslocamento na junção. Raízes lenhosas de suporte e madeira morta ficam estáticas. O cliente sem shader mostra os modelos e cores com geometria estática.

## Perfis ambientais

A tabela descreve os dados aplicados na geração. Uma composição em revisão requer validação artística a pé, especialmente nos locais com neve, vegetação vanilla densa ou pouco substrato disponível.
| Bioma e identificador | Paleta | Árvores complementares | Flora | Geologia e madeira | Status |
| --- | --- | --- | --- | --- | --- |
| Terras de rubi <code>minecraft:badlands</code> | vermelho, cobre, dourado, marfim | Árvores vanilla do bioma | Flora vanilla | Pedra do véu, Seixos de ardósia | Aplicado e amostrado |
| Selva de bambu <code>minecraft:bamboo_jungle</code> | dourado, marfim, ciano, azul, magenta | arvore tropical | Cogumelo marfim, Samambaia de cobre, Samambaia violeta, Cascata de seda | Raízes expostas, Pedra do véu musgosa | Aplicado em dados |
| Costa de marfim <code>minecraft:beach</code> | marfim, dourado, rosa | Árvores vanilla do bioma | Caniço perolado, Junco de maré, Flor de espelho | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Bosque de marfim <code>minecraft:birch_forest</code> | marfim, dourado, rosa, lilas, azul | betula | Cometa de marfim, Cogumelo marfim, Junco de maré, Caniço perolado | Seixos de ardósia, Pedra do véu, birch log | Aplicado e amostrado |
| Bosque rosado celestial <code>minecraft:cherry_grove</code> | rosa, marfim, lilas, magenta | cerejeira | Pétalas rosadas, Lanterna rosa | Seixos de ardósia, Pedra do véu, dark oak log, oak log | Aplicado e amostrado |
| Floresta sombria <code>minecraft:dark_forest</code> | grafite, violeta, azul, ciano | ametista, ancestral | Cogumelo celeste, Cogumelo ciano, Cogumelo-lanterna de safira, Cascata de seda | Pedra do véu musgosa, Pedra do véu, dark oak log, oak log, Raízes expostas | Aplicado e amostrado |
| Deserto de âmbar <code>minecraft:desert</code> | dourado, cobre, marfim | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu | Aplicado e amostrado |
| Torres de rubi <code>minecraft:eroded_badlands</code> | vermelho, cobre, marfim | Árvores vanilla do bioma | Flora vanilla | Pedra do véu, Seixos de ardósia | Aplicado em dados |
| Floral mágica <code>minecraft:flower_forest</code> | rosa, marfim, lilas, dourado, magenta, azul | carvalho largo, ametista, betula | Lanterna rosa, Pétalas rosadas, Cometa de marfim, Cogumelo marfim, Orquídea lilás, Espiga celeste | Seixos de ardósia, Pedra do véu, dark oak log, oak log | Aplicado e amostrado |
| Encantada <code>minecraft:forest</code> | rosa, lilas, violeta, marfim, azul, magenta | carvalho largo, ametista, ancestral | Lanterna rosa, Orquídea lilás, Cascata de seda, Junco de maré, Caniço perolado | Pedra do véu musgosa, Seixos de ardósia, dark oak log, oak log, Raízes expostas | Aplicado e amostrado |
| Picos de safira <code>minecraft:frozen_peaks</code> | marfim, azul, ciano | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Cristal celeste | Aplicado em dados |
| Corredor de gelo <code>minecraft:frozen_river</code> | marfim, azul, ciano | Árvores vanilla do bioma | Espiga celeste, Cometa de marfim | Seixos de ardósia, Cristal celeste | Aplicado em dados |
| Bosque alpino <code>minecraft:grove</code> | marfim, azul, lilas, ciano | pinheiro W003, abeto | Espiga celeste, Cometa de marfim | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Agulhas glaciais <code>minecraft:ice_spikes</code> | marfim, azul, ciano | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu, Cristal celeste | Aplicado em dados |
| Picos de marfim <code>minecraft:jagged_peaks</code> | marfim, azul | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Selva arcana <code>minecraft:jungle</code> | magenta, vermelho, violeta, cobre, azul, rosa, ciano | arvore tropical, tropical gigante | Samambaia violeta, Samambaia de cobre, Cascata de seda, Junco de maré, Caniço perolado | Raízes expostas, Pedra do véu musgosa, jungle log, Pedra do véu | Aplicado e amostrado |
| Mangue arcano <code>minecraft:mangrove_swamp</code> | magenta, vermelho, grafite, violeta, ciano, cobre | mangue, mangue alto | Cogumelo ciano, Cogumelo de tinta, Junco de maré, Caniço perolado, Flor de espelho, Cascata de seda | Raízes expostas, Pedra do véu musgosa, mangrove log, oak log | Aplicado e amostrado |
| Campos alpinos <code>minecraft:meadow</code> | marfim, lilas, azul, rosa, dourado | Árvores vanilla do bioma | Renda solar, Estrela de âmbar, Cometa de marfim, Cogumelo marfim, Orquídea lilás, Espiga celeste | Seixos de ardósia, Pedra do véu | Aplicado e amostrado |
| Reino dos fungos <code>minecraft:mushroom_fields</code> | violeta, rosa, azul, ciano | Árvores vanilla do bioma | Cogumelo celeste, Cogumelo ciano, Cogumelo-lanterna de safira | Pedra do véu musgosa, Seixos de ardósia | Aplicado em dados |
| Bosque ancestral <code>minecraft:old_growth_birch_forest</code> | marfim, dourado, lilas, rosa, violeta | super_birch, ancestral | Cogumelo marfim, Cogumelo rosa, Cascata de seda | Seixos de ardósia, Pedra do véu, Raízes expostas, Pedra do véu musgosa, birch log | Aplicado e amostrado |
| Gigantes azuis <code>minecraft:old_growth_pine_taiga</code> | azul, ciano, violeta, lilas, marfim, grafite | pinheiro gigante, pinheiro W003 | Cogumelo celeste, Cogumelo violeta | Seixos de ardósia, Cristal celeste, Raízes expostas, Pedra do véu musgosa, spruce log | Aplicado e amostrado |
| Antiga de cristal <code>minecraft:old_growth_spruce_taiga</code> | lilas, marfim, azul, ciano, violeta | abeto gigante, pinheiro W003 | Espiga celeste, Cometa de marfim, Cogumelo celeste, Cogumelo violeta | Seixos de ardósia, Cristal celeste, Raízes expostas, Pedra do véu musgosa, spruce log | Aplicado em dados |
| Campos encantados <code>minecraft:plains</code> | dourado, marfim, rosa, cobre | carvalho largo | Sino escarlate, Cometa de marfim, Renda solar, Estrela de âmbar | Seixos de ardósia, Pedra do véu | Aplicado e amostrado |
| Corredor de marfim <code>minecraft:river</code> | rosa, marfim, azul, lilas | Árvores vanilla do bioma | Junco de maré, Caniço perolado, Flor de espelho | Seixos de ardósia, Pedra do véu | Aplicado e amostrado |
| Savana dourada <code>minecraft:savanna</code> | dourado, cobre, vermelho, marfim | acacia | Tufo de âmbar, Samambaia de cobre | Seixos de ardósia, Pedra do véu, acacia log | Aplicado e amostrado |
| Planalto de cobre <code>minecraft:savanna_plateau</code> | cobre, dourado, vermelho, marfim | acacia | Tufo de âmbar, Samambaia de cobre | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Costa de prata <code>minecraft:snowy_beach</code> | marfim, azul, lilas | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Cristal celeste, Pedra do véu | Aplicado em dados |
| Estepes de gelo <code>minecraft:snowy_plains</code> | marfim, azul, lilas, ciano | Árvores vanilla do bioma | Espiga celeste, Cometa de marfim | Seixos de ardósia, Cristal celeste | Aplicado em dados |
| Encosta glacial <code>minecraft:snowy_slopes</code> | marfim, azul, lilas | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu, Cristal celeste | Aplicado em dados |
| Floresta glacial <code>minecraft:snowy_taiga</code> | marfim, azul, lilas, ciano | pinheiro W003, abeto | Espiga celeste, Cometa de marfim | Seixos de ardósia, Cristal celeste, spruce log | Aplicado e amostrado |
| Selva aberta <code>minecraft:sparse_jungle</code> | cobre, dourado, vermelho, rosa, magenta, violeta | arvore tropical, arbusto tropical | Tufo de âmbar, Samambaia de cobre, Samambaia violeta | Seixos de ardósia, Pedra do véu, jungle log | Aplicado em dados |
| Picos de ametista <code>minecraft:stony_peaks</code> | violeta, lilas, marfim | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu, Pedra do véu musgosa | Aplicado em dados |
| Costa de ardósia <code>minecraft:stony_shore</code> | azul, marfim, lilas | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu | Aplicado e amostrado |
| Campos dourados <code>minecraft:sunflower_plains</code> | dourado, cobre, marfim, rosa | Árvores vanilla do bioma | Renda solar, Estrela de âmbar, Sino escarlate, Cometa de marfim | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Pântano místico <code>minecraft:swamp</code> | violeta, grafite, ciano, azul, magenta, lilas | carvalho de pantano, salgueiro | Cogumelo ciano, Cogumelo violeta, Junco de maré, Caniço perolado, Flor de espelho, Cascata de seda | mangrove log, oak log | Aplicado e amostrado |
| Floresta de safira <code>minecraft:taiga</code> | azul, ciano, violeta, lilas, marfim, grafite | pinheiro W003, abeto | Samambaia violeta, Cogumelo ciano | Seixos de ardósia, Cristal celeste, spruce log, Raízes expostas, Pedra do véu musgosa | Aplicado e amostrado |
| Bosque dos ventos <code>minecraft:windswept_forest</code> | azul, lilas, marfim, violeta, ciano | pinheiro W003, carvalho largo | Espiga celeste, Cometa de marfim | Seixos de ardósia, Pedra do véu, spruce log | Aplicado em dados |
| Colinas de ardósia <code>minecraft:windswept_gravelly_hills</code> | azul, lilas, marfim | Árvores vanilla do bioma | Flora vanilla | Seixos de ardósia, Pedra do véu, Cristal celeste | Aplicado em dados |
| Colinas de prata <code>minecraft:windswept_hills</code> | marfim, azul, lilas | Árvores vanilla do bioma | Renda solar, Estrela de âmbar | Seixos de ardósia, Pedra do véu | Aplicado em dados |
| Savana dos ventos <code>minecraft:windswept_savanna</code> | vermelho, cobre, dourado, marfim | Árvores vanilla do bioma | Tufo de âmbar, Samambaia de cobre | Pedra do véu, Seixos de ardósia | Aplicado em dados |
| Bosque de cobre <code>minecraft:wooded_badlands</code> | cobre, dourado, vermelho, rosa, marfim | bordo, carvalho | Samambaia de cobre, Tufo de âmbar | Pedra do véu, Seixos de ardósia, Raízes expostas, Pedra do véu musgosa | Aplicado em dados |
### Perfis catalogados

As regiões oceânicas continuam com a geração subaquática existente. Foram catalogados `ocean`, `deep_ocean`, `warm_ocean`, `lukewarm_ocean`, `deep_lukewarm_ocean`, `cold_ocean`, `deep_cold_ocean`, `frozen_ocean` e `deep_frozen_ocean`. Lush Caves, Dripstone Caves e Deep Dark ficam catalogadas para expansão própria. O Color Lock continua operando no Overworld experimental, inclusive quando uma folha chega a essas regiões. As identidades atmosféricas são metadados, sem mudança de céu ou de neblina por perfil.

## Rotas e capturas

Use Criativo. Os pontos de panorama abaixo vieram da busca real por biomas das respectivas seeds. A coluna Piso registra a altura de referência que a QA encontrou. Escarpas e copas podem pedir um deslocamento local para obter outro ângulo. As capturas usam dia em `6000` e noite em `18000`.

| Seed | Bioma | Comando para o panorama | Piso | Capturas disponíveis |
| --- | --- | --- | ---: | --- |
| 123456789 | `minecraft:swamp` | `/tp @s 96 99 1360 135 38` | 81 | [Dia](../.logs/w005/showcase-123456789/screenshots/swamp-day.png) · [Solo](../.logs/w005/showcase-123456789/screenshots/swamp-ground.png) · [Noite](../.logs/w005/showcase-123456789/screenshots/swamp-night.png) |
| 123456789 | `minecraft:mangrove_swamp` | `/tp @s -1792 86 -1616 135 38` | 68 | [Dia](../.logs/w005/showcase-123456789/screenshots/mangrove_swamp-day.png) · [Solo](../.logs/w005/showcase-123456789/screenshots/mangrove_swamp-ground.png) · [Noite](../.logs/w005/showcase-123456789/screenshots/mangrove_swamp-night.png) |
| 123456789 | `minecraft:jungle` | `/tp @s -1440 82 -1552 135 38` | 64 | [Dia](../.logs/w005/showcase-123456789/screenshots/jungle-day.png) · [Solo](../.logs/w005/showcase-123456789/screenshots/jungle-ground.png) · [Noite](../.logs/w005/showcase-123456789/screenshots/jungle-night.png) |
| 123456789 | `minecraft:savanna` | `/tp @s -1152 99 -1264 135 38` | 81 | [Dia](../.logs/w005/showcase-123456789/screenshots/savanna-day.png) · [Solo](../.logs/w005/showcase-123456789/screenshots/savanna-ground.png) · [Noite](../.logs/w005/showcase-123456789/screenshots/savanna-night.png) |
| 123456789 | `minecraft:meadow` | `/tp @s -96 120 -400 135 38` | 102 | [Dia](../.logs/w005/showcase-123456789/screenshots/meadow-day.png) · [Solo](../.logs/w005/showcase-123456789/screenshots/meadow-ground.png) · [Noite](../.logs/w005/showcase-123456789/screenshots/meadow-night.png) |
| 42 | `minecraft:forest` | `/tp @s 256 81 -256 135 38` | 63 | [Dia](../.logs/w005/showcase-42/screenshots/forest-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/forest-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/forest-night.png) |
| 42 | `minecraft:flower_forest` | `/tp @s -480 84 -416 135 38` | 66 | [Dia](../.logs/w005/showcase-42/screenshots/flower_forest-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/flower_forest-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/flower_forest-night.png) |
| 42 | `minecraft:birch_forest` | `/tp @s -256 81 32 135 38` | 63 | [Dia](../.logs/w005/showcase-42/screenshots/birch_forest-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/birch_forest-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/birch_forest-night.png) |
| 42 | `minecraft:old_growth_birch_forest` | `/tp @s 224 86 -256 135 38` | 68 | [Dia](../.logs/w005/showcase-42/screenshots/old_growth_birch_forest-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/old_growth_birch_forest-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/old_growth_birch_forest-night.png) |
| 42 | `minecraft:dark_forest` | `/tp @s -32 88 0 135 38` | 70 | [Dia](../.logs/w005/showcase-42/screenshots/dark_forest-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/dark_forest-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/dark_forest-night.png) |
| 42 | `minecraft:cherry_grove` | `/tp @s -1952 143 -576 135 38` | 125 | [Solo](../.logs/w005/showcase-42/screenshots/cherry_grove-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/cherry_grove-night.png) |
| 42 | `minecraft:taiga` | `/tp @s 800 140 -704 135 38` | 122 | [Dia](../.logs/w005/showcase-42/screenshots/taiga-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/taiga-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/taiga-night.png) |
| 42 | `minecraft:plains` | `/tp @s 352 99 -352 135 38` | 81 | [Dia](../.logs/w005/showcase-42/screenshots/plains-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/plains-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/plains-night.png) |
| 42 | `minecraft:stony_shore` | `/tp @s 160 81 -256 135 38` | 63 | [Dia](../.logs/w005/showcase-42/screenshots/stony_shore-day.png) · [Solo](../.logs/w005/showcase-42/screenshots/stony_shore-ground.png) · [Noite](../.logs/w005/showcase-42/screenshots/stony_shore-night.png) |
| -8675309 | `minecraft:snowy_taiga` | `/tp @s -352 157 1888 135 38` | 139 | [Solo](../.logs/w005/showcase-negative/screenshots/snowy_taiga-ground.png) · [Noite](../.logs/w005/showcase-negative/screenshots/snowy_taiga-night.png) |
| -8675309 | `minecraft:old_growth_pine_taiga` | `/tp @s -608 120 960 135 38` | 102 | [Dia](../.logs/w005/showcase-negative/screenshots/old_growth_pine_taiga-day.png) · [Solo](../.logs/w005/showcase-negative/screenshots/old_growth_pine_taiga-ground.png) · [Noite](../.logs/w005/showcase-negative/screenshots/old_growth_pine_taiga-night.png) |
| -8675309 | `minecraft:desert` | `/tp @s -2304 81 448 135 38` | 63 | [Dia](../.logs/w005/showcase-negative/screenshots/desert-day.png) · [Solo](../.logs/w005/showcase-negative/screenshots/desert-ground.png) · [Noite](../.logs/w005/showcase-negative/screenshots/desert-night.png) |
| -8675309 | `minecraft:badlands` | `/tp @s -2208 81 1152 135 38` | 63 | [Dia](../.logs/w005/showcase-negative/screenshots/badlands-day.png) · [Solo](../.logs/w005/showcase-negative/screenshots/badlands-ground.png) · [Noite](../.logs/w005/showcase-negative/screenshots/badlands-night.png) |
| -8675309 | `minecraft:river` | `/tp @s -32 81 0 135 38` | 63 | [Dia](../.logs/w005/showcase-negative/screenshots/river-day.png) · [Solo](../.logs/w005/showcase-negative/screenshots/river-ground.png) · [Noite](../.logs/w005/showcase-negative/screenshots/river-night.png) |

Floresta Sombria no mesmo enquadramento: [W004](../.logs/w005/w004-42/screenshots/dark_forest.png) · [W005 final](../.logs/w005/w005-42-repeat/screenshots/dark_forest.png).

[Controle sem shader na Floresta Encantada](../.logs/w005/no-shader-42/screenshots/forest-ground.png) · [Controle na Floresta Sombria](../.logs/w005/no-shader-42/screenshots/dark_forest-ground.png).

## Auditorias técnicas

O JSON de terreno W005 tem a mesma assinatura SHA-256 da W001.1. A galeria W005 validou os 41 perfis e posicionou nove grupos da Floresta Sombria em uma bandeja. Um teste de quebra sem tesoura recuperou uma muda de bétula de folha colorida ao lado do tronco. As amostras de controle usam saves próprios.

| Save auditado | Chunks completos | Folhas | Folhas nas bordas | Folhas vanilla | Tipos de estrutura com início gravado |
| --- | ---: | ---: | ---: | ---: | --- |
| showcase-42 | 2902 | 909481 | 195889 | 0 | mineshaft, ruined_portal_swamp, ruined_portal, ocean_ruin_cold, ancient_city |
| showcase-123456789 | 2354 | 506610 | 114476 | 0 | mineshaft, ocean_ruin_warm, jungle_pyramid, ocean_ruin_cold, ruined_portal_mountain |
| showcase-negative | 2160 | 258901 | 58184 | 0 | mineshaft, ruined_portal |
| optimized-long | 841 | 252050 | 57588 | 0 | mineshaft, ocean_ruin_cold |
| w005-42-repeat | 1428 | 391225 | 88928 | 0 | mineshaft, ruined_portal, ocean_ruin_cold |

Na seed 42, a auditoria final encontrou cogumelo-lanterna em X=-25, Y=70, Z=7. Para procurar a mancha à noite, use `/time set midnight` e `/tp @s -25 73 7`. O ponto registra o save auditado, e a mancha pode variar entre execuções.

A busca por blocos decorativos em caixas de peças encontrou zero interseções de decoração por bloco com as caixas das peças gravadas. A amostra usa peças com início disponível nos chunks completos do save. Inspeção visual de todas as entradas, caminhos e copas adjacentes continua pendente. [Saída da auditoria](../.logs/w005/final-audit.json)

Na repetição da seed 42, 841 chunks completos ficaram em comum. A interseção sobre a união das posições das folhas foi de 69,88% e a concordância de cor nas posições compartilhadas foi de 99,5%. O teste limita a comparação a Y abaixo de 224 para excluir a galeria, iguala o estágio completo e desativa random ticks no início. A ordem interna de decoração, as atualizações agendadas e o carregamento de vizinhos ainda podem diferir. O teste avalia saves integrados e deixa a atribuição das divergências à worldgen em aberto.

A repetição de controle W004, com 841 chunks em comum, apresentou 68,09% de coincidência de posições pela mesma métrica. A variação de posições também existe no controle. [Auditoria da repetição W004](../.logs/w005/w004-repeat-audit.json)

A auditoria estática derivada dos blocos gravados encontrou 89 IDs candidatos a vegetação, dos quais 86 têm material de vento. Itens sem mapeamento no inventário heurístico: `minecraft:mangrove_roots`, `towerofentropy:exposed_roots`, `minecraft:muddy_mangrove_roots`. Raízes estruturais são identificadas no inventário para revisão. As capturas verificam a renderização de vários grupos, enquanto a verificação visual individual da deformação permanece pendente.

## Desempenho

GTX 1050 Ti com 4.096 MiB de VRAM e 8,20 GiB de RAM física visível ao sistema. Framebuffer de 1280 × 720 em janela, VSync desligado, 12 chunks de renderização e simulação. A matriz usa a mesma pilha de cliente e o Fantasy Foundation. O heap usado no fim de cada coleta e o RSS do processo são valores distintos. CPU indica o uso do processo em porcentagem de um núcleo lógico. GPU é a média de amostras do dispositivo e VRAM é o pico global. A comparação longa na Floresta Sombria usa 30 s de aquecimento e aproximadamente 60 s de coleta por execução. As coletas curtas de cerca de 15 s são diagnósticas. O roteiro manteve posição, ângulo e horário no par W004/W005. Os ensaios longos iniciais usaram a mesma revisão do shader. O ensaio otimizado e o par curto final incluem a correção da junção das flores altas.

| Ensaio | Cena | Segundos | FPS | 1% low | 0,1% low | Média ms | P95 ms | P99 ms | CPU % | GPU % | Heap/RSS MiB | VRAM MiB | TPS | MSPT |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| normal-42 | dark_forest | 15,2 | 55,98 | 30,50 | — | 17,86 | 22,82 | 28,94 | 451,1 | 99,9 | 996 / 2.121 | 1.691 | 19,67 | 7,53 |
| optimized-long | dark_forest | 60,2 | 55,51 | 44,66 | 38,78 | 18,01 | 20,39 | 21,26 | 50,3 | 100,0 | 1.330 / 1.559 | 1.727 | 19,92 | 5,32 |
| w001-42 | dark_forest | 15,3 | 55,78 | 31,78 | — | 17,93 | 22,92 | 25,72 | 542,3 | 99,9 | 1.202 / 1.579 | 1.700 | 19,66 | 6,62 |
| w001-42 | stony_shore | 15,0 | 103,80 | 56,01 | 47,27 | 9,63 | 13,12 | 16,08 | 565,7 | 99,7 | 1.309 / 1.642 | 1.767 | 19,94 | 10,08 |
| w003-42 | dark_forest | 15,2 | 57,01 | 33,73 | — | 17,54 | 22,91 | 26,95 | 538,8 | 97,8 | 1.171 / 1.521 | 1.663 | 19,71 | 6,45 |
| w003-42 | stony_shore | 15,1 | 104,90 | 36,95 | 22,29 | 9,53 | 13,09 | 15,37 | 593,7 | 98,9 | 1.297 / 2.206 | 1.730 | 19,93 | 15,87 |
| w004-42 | dark_forest | 15,2 | 57,28 | 33,62 | — | 17,46 | 22,38 | 27,45 | 509,7 | 100,0 | 1.242 / 1.574 | 1.705 | 19,68 | 6,50 |
| w004-42 | stony_shore | 15,0 | 101,54 | 50,97 | 45,66 | 9,85 | 13,29 | 18,13 | 571,4 | 99,9 | 1.246 / 1.543 | 1.775 | 19,95 | 14,19 |
| w004-long | dark_forest | 60,3 | 56,06 | 46,16 | 37,26 | 17,84 | 19,97 | 20,62 | 47,8 | 100,0 | 1.172 / 1.262 | 1.758 | — | 5,75 |
| w005-42-repeat | dark_forest | 15,2 | 56,06 | 23,48 | — | 17,84 | 24,55 | 33,22 | 495,5 | 99,9 | 941 / 1.363 | 1.729 | 19,63 | 7,99 |
| w005-42-repeat | stony_shore | 15,1 | 100,35 | 42,89 | 38,80 | 9,97 | 13,21 | 19,71 | 559,5 | 99,7 | 1.169 / 1.517 | 1.794 | 19,99 | 13,91 |
| w005-long | dark_forest | 60,3 | 45,83 | 38,95 | 37,73 | 21,82 | 24,42 | 25,24 | 50,4 | 100,0 | 1.213 / 1.405 | 1.838 | — | 6,93 |

A composição inicial da Floresta Sombria passou de 56,06 FPS na W004 para 45,83 FPS na W005 (-18,25%). A GPU estava saturada e a amostra inicial tinha aproximadamente 1,8 vez o número de folhas. A otimização atuou na densidade e na sobreposição de copas. Após o espaçamento em clareiras e a redução de árvores suplementares, o ensaio W005 final mediu 55,51 FPS (-0,99% em relação à W004).

O par curto com o ZIP final passou de 57,28 para 56,06 FPS na Floresta Sombria. O 1% low passou de 33,62 para 23,48 FPS e o P99 de 27,45 para 33,22 ms. Essa dispersão pede repetição em exploração contínua.

Para repetir a coleta, use `validation/biomes-reforged/verify.ps1` com um `-RunRoot` novo, `-Mode w004` ou `-Mode w005`, `-Long` e `-Scenes dark_forest`. A auditoria de saves usa `node validation/biomes-reforged/audit.cjs <diretórios de QA>`.

Os tempos de preparação do spawn e as consultas síncronas de chunks isolados ficam em `worldgen` no JSON de QA. Consultas podem incluir geração ou carregamento. Os benchmarks cobrem vistas estáticas do cliente integrado. Tempos de mesh, TPS das rodadas anteriores à instrumentação, séries longas com três repetições estatísticas, travessia contínua e corrida não têm uma medição equivalente nesta entrega. FPS e memória podem variar com a posição e a carga de chunks. [Métricas, coordenadas e tempos brutos](../.logs/w005/qa-summary.json)

## Limitações e aprovação manual

As capturas da primeira rodada da seed 42 incluem a composição inicial antes do espaçamento de copas. Os registros de solo, fronteiras e árvores nas demais seeds ampliam a amostra sem substituir a revisão artística e de navegabilidade. Perfis com substrato predominantemente nevado, arenoso ou alagado recebem menos flora de chão. A rodada física de galeria priorizou a Floresta Sombria. O vento por bloco, a integração completa com estruturas e uma avaliação isolada de pontos naturais compostos ainda requerem validação individual. O catálogo de oceanos e cavernas e os metadados atmosféricos deixam essas extensões para etapas futuras.

A instância de uso habitual foi verificada no menu com Oculus, Embeddium, Polymesh e o shader ativo. O JAR final contém os 41 perfis e o ZIP do shader em `minecraft/run` tem a assinatura do pacote do projeto. Reabrir uma cópia W005 confirmou quebra por tesoura e decaimento de folhas. No teste de terceira pessoa em solo, o Polymesh R3 registrou 150 chamadas de renderização sem fallback. A exploração usou saves descartáveis. A W005 aguarda aprovação manual. [Cliente habitual](../.logs/w005/playable-final.log) · [Build](../.logs/w005/jar-final.log) · [Reabertura e R3](../.logs/w005/reopen-grounded.log)

