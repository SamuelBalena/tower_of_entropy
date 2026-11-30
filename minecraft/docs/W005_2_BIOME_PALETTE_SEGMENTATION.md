# W005.2 / W004.1 — Paletas por bioma, flora e geologia

Na W005.2, mundos novos criados pelo tipo padrão Tower of Entropy usavam `towerofentropy:biomes_reinforced`. Os tipos existentes que gravaram `towerofentropy:biomes_reforged` continuam consultando seus perfis originais, inclusive ao gerar chunks novos. As duas configurações de ruído são idênticas. A escolha de um identificador novo versiona a vegetação e a decoração dentro do save. A revisão mantém as formas das árvores aprovadas na W003.

A partir da W006, o tipo padrão usa a fonte exclusiva. O tipo **QA / Legado W005.2** continua disponível para comparar a mesma seed. [Geração W006](W006_EXCLUSIVE_BIOMES_AND_TREE_CANOPY_FIX.md)

## Copas e elementos de superfície

As 41 paletas adotam três ou quatro cores. Os pesos de sorteio para manchas de três cores são 65/25/10 e, para quatro cores, 60/25/10/5. Esses valores se aplicam ao sorteio espacial, com manchas determinísticas de aproximadamente 65 blocos. A cobertura num recorte do mundo depende da seed, do tamanho da mancha e da distribuição das árvores. Cada árvore recebe uma só cor baseada na sua origem.

| Habitat | Copas | Flora e geologia |
| --- | --- | --- |
| Florestas claras, bétulas, cerejeiras, planícies e prados | Rosa, pérola e lilás. Dourado raro em algumas clareiras | Sinos lunares, cometas marfim, moitas rosas, cristais claros e afloramentos lunares |
| Floresta sombria e campos de cogumelos | Tinta e ametista, com azul ou turquesa | Chapéus de penumbra, samambaias violetas, cristais violetas e afloramentos de penumbra |
| Bosques nevados e áreas glaciais | Pérola, azul, turquesa e lilás discreto | Flores de geada, pináculos azuis e afloramentos de geada |
| Taigas, encostas e costas rochosas | Azul, turquesa, tinta e pérola. Esmeralda complementar na taiga de abetos antigos | Flores de geada, pináculos, chapéus, ardósia e cristais azuis |
| Selvas, margens e pântanos | Esmeralda, turquesa, tinta e ametista. Pérola e rosa nos rios | Pináculos e cortinas de jade, juncos, flores flutuantes e afloramentos de brejo |
| Savanas, desertos e badlands | Dourado ou vermelho dominante, com laranja e cores de acento restritas | Cristas solares, tufos âmbar, cristais rosados e afloramentos de brasa |

A folha esmeralda tem pigmentação própria. Ela aparece nas selvas, pântanos e na taiga de abetos antigos, onde funciona em pares com turquesa e azul. As mesmas verificações de Color Lock e as regras de folhas, coleta e decaimento continuam ativas.

A decoração reforça manchas de sub-bosque, clareiras e margens com seis plantas novas e cinco modelos de afloramento. Os conjuntos reutilizam cristais, detritos e troncos caídos quando o terreno oferece suporte. Algumas manchas substituem vegetação rasteira e neve fina quando há substrato válido. A proteção de estruturas usa a proximidade das peças à superfície, permitindo decorar acima de estruturas profundas. O Fantasy Foundation usa as classes existentes de vento para flores, folhagem, cortinas e chapéus. A única alteração no shader é a associação dos IDs em `shaders/block.properties`.

## Reprodução

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient`. Crie um mundo novo em *Singleplayer > Create New World*, com o tipo padrão Tower of Entropy. As seeds de revisão são `42`, `123456789` e `-8675309`. Explore a pé em altitude de jogo para julgar os grupos de plantas e rochas e observe as copas perto dos limites entre biomas. Com comandos habilitados, `/toe_world_info` mostra o identificador da geração.

Para comparar com a revisão anterior, crie outro mundo com o tipo **QA / Legado W005** e a mesma seed. O tipo padrão continua sendo o caminho da W005.2. Uma troca de versão para um save já criado deve ser avaliada em cópia, pois o identificador do gerador fica gravado no mundo.

A receita em `validation/biome-reinforcement/bake.cjs` recria os perfis e recursos. `ReforgedBiomes.java` seleciona a revisão no mundo. `FloraGeology.java` e `TreeFoundation.java` registram os novos elementos. Os recursos ficam em `src/main/resources`, com as listas de vento em `shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/block.properties`. O ZIP do Fantasy Foundation inclui a nova tabela.

## Medição de desempenho

GTX 1050 Ti em janela, framebuffer 1280×720, Fantasy Foundation ativo e as mesmas preferências da W005.1. Cada linha usa cerca de 15 segundos. RAM é o RSS do processo. VRAM é o pico amostrado da placa. As setas indicam W005.1 → W005.2.

| Cena | FPS médio | 1% low | Tempo médio, ms | P95, ms | RAM, MiB | VRAM, MiB |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Floresta | 100,51 → 109,19 | 38,74 → 47,34 | 9,95 → 9,16 | 13,50 → 12,66 | 2064 → 2016 | 1669 → 1686 |
| Floresta sombria acima das copas | 56,19 → 55,54 | 38,45 → 36,24 | 17,80 → 18,01 | 20,22 → 21,00 | 2013 → 2287 | 1794 → 1860 |
| Floresta sombria ao nível do chão | 101,38 → 101,94 | 75,32 → 73,20 | 9,86 → 9,81 | 11,95 → 11,89 | 1878 → 1856 | 1750 → 1856 |
| Travessia na floresta sombria | 78,02 → 78,19 | 38,21 → 29,54 | 12,82 → 12,79 | 18,93 → 18,98 | 1872 → 1722 | 2118 → 2175 |

A travessia cobriu 403,65 blocos e teve os 300 ticks de amostra com chunks prontos. Nenhum frame atingiu 50 ms nas quatro cenas. O 1% low da travessia caiu 23% nesta amostra, apesar da estabilidade na média e no P95. O recorte curto limita a interpretação da diferença. [Métricas e tempos de geração](../.logs/w005-2/benchmark.json)

## Evidências no mundo natural

A seed 42 foi criada no cliente comum, com o tipo Tower of Entropy já selecionado. Para revisar em campo, a floresta clara fica em X 256, Z −256 e a sombria em X −32, Z 0. O save registrou `biomes_reinforced` e os mods Tower of Entropy, Oculus, Embeddium e Polymesh. As coordenadas da floresta, floresta sombria, bosque de bétulas, taiga e planície foram confirmadas nos biomas dos chunks do save. [Menu da seed 42](../.logs/w005-2/42-default.png) · [Copas da floresta clara](../.logs/w005-2/42-forest.png) · [Copas da floresta sombria](../.logs/w005-2/42-dark_forest.png) · [Bétulas](../.logs/w005-2/42-birch.png) · [Transição na taiga](../.logs/w005-2/42-taiga.png) · [Planície](../.logs/w005-2/42-plains.png)

Os registros da seed 42 mostram 114 sinos lunares e 15 afloramentos lunares no recorte da floresta clara. Na floresta sombria foram 207 chapéus de penumbra e 44 afloramentos de penumbra. As espécies novas aparecem agrupadas com a flora e a geologia existentes. Nas capturas em câmera fixa, houve mudança nas bordas da flor e das folhas, com a borda do terreno servindo de referência. A auditoria do benchmark encontrou zero blocos de folhas vanilla nas bordas amostradas e zero elementos do mod dentro das caixas das peças de estrutura registradas. [Sinos lunares](../.logs/w005-2/42-forest-moonbell.png) · [Segundo quadro de vento](../.logs/w005-2/42-forest-wind-b.png) · [Afloramento e cristal perolado](../.logs/w005-2/42-forest-outcrop.png) · [Sub-bosque sombrio](../.logs/w005-2/42-dark-understory.png) · [Cristal violeta](../.logs/w005-2/42-dark-crystal.png) · [Auditoria](../.logs/w005-2/benchmark-world-audit.json)

Os três mundos foram criados pela interface e registraram a geração reforçada no NBT. Na seed 123456789, a selva, o manguezal, o pântano, o prado e a savana foram confirmados. Na seed −8675309, foram confirmados a taiga nevada, a taiga de pinheiros antigos, badlands, wooded badlands e uma transição para floresta. O recorte da savana mostra como um acento raro pode ocupar várias árvores contíguas quando a câmera está no centro de sua mancha. [Biomas e coordenadas](../.logs/w005-2/ui-biomes.txt) · [NBT dos três mundos](../.logs/w005-2/ui-saves.jsonl)

- Seed 123456789. [Selva](../.logs/w005-2/123456789-jungle.png) · [Manguezal](../.logs/w005-2/123456789-mangrove.png) · [Pântano](../.logs/w005-2/123456789-swamp.png) · [Prado](../.logs/w005-2/123456789-meadow.png) · [Savana](../.logs/w005-2/123456789-savanna.png)
- Seed −8675309. [Taiga nevada](../.logs/w005-2/-8675309-snowy.png) · [Taiga de pinheiros antigos](../.logs/w005-2/-8675309-old-growth-pine.png) · [Badlands](../.logs/w005-2/-8675309-badlands.png) · [Wooded badlands](../.logs/w005-2/-8675309-wooded-badlands.png) · [Transição](../.logs/w005-2/-8675309-transition.png)

A exploração usou o modo espectador para chegar aos pontos de observação, com capturas adicionais em altura próxima ao chão. Teleportes longos para chunks novos produziram avisos de atraso no servidor integrado. O resultado de travessia acima corresponde à rota contínua do benchmark. A sequência de flores e folhas tem evidência visual de vento. As outras classes foram conferidas pelo mapeamento do shader.

Em terreno exposto, a vegetação é esparsa. A crista solar aceita areia, arenito e terracota. A flor de geada aceita neve compacta, gelo compactado, pedra e cascalho. Nas imagens dos habitats úmidos e da savana, a flora foi enquadrada junto a margens e afloramentos. [Margem do manguezal](../.logs/w005-2/123456789-bank-flora.png) · [Afloramentos de brasa e flora da savana](../.logs/w005-2/123456789-savanna-signature.png) · [Tronco caído no sub-bosque](../.logs/w005-2/42-deadwood.png)

Os dois saves preexistentes mantiveram a mesma assinatura de `level.dat`. O hash de `run/options.txt` permaneceu igual ao da W005.1. O ZIP de shader em uso difere do anterior somente em `block.properties`. [Build final](../.logs/w005-2/final-build.log) · [RunClient habitual](../.logs/w005-2/playable.log) · [Verificação dos saves](../.logs/w005-2/saves-verification.json) · [Diferença do shader](../.logs/w005-2/shader-diff.txt)

A cópia do save 42 reabriu no teste isolado do Polymesh R3. Em terceira pessoa, com o personagem no chão e sem voo, o renderizador registrou 264 chamadas de desenho e nenhum motivo de fallback. A auditoria dos três saves jogáveis encontrou uma orquídea lilás dentro da caixa de uma peça de vila na seed 123456789. A caixa também pode abranger terreno exposto. O exame foi de blocos e caixas, sem verificação visual dessa ocorrência. [Teste de reabertura e Polymesh R3](../.logs/w005-2/reopen-r3.log) · [Auditoria dos saves jogáveis](../.logs/w005-2/ui-world-audit.json)

O teste técnico final da seed −8675309 passou após a inclusão dos substratos especiais para flora esparsa. Nos recortes de 121 chunks, a auditoria registrou 73 cristas solares na cena de deserto e 22 flores de geada na cena de encostas nevadas. Os recortes também abrangem biomas vizinhos. [Teste final de terreno exposto](../.logs/w005-2/exposed-final.log) · [Auditoria dos 41 perfis e das paletas](../.logs/w005-2/profile-audit.json)
