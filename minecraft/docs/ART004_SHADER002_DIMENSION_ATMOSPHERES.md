# Decoração natural e atmosferas das dimensões

Na pasta `minecraft`, use `.\scripts\gradle.ps1 runClient --offline`. O Fantasy Foundation continua no mesmo ZIP instalado pelo Gradle. Use um portal ou o comando administrativo `/toe dungeon enter glacial` em um mundo descartável. Ao retornar, o cliente volta ao perfil original do Overworld.

## Fantasy Foundation

`DimensionAtmospheres` lê o bioma recebido no cliente. A seleção só atua no namespace e no caminho das dimensões temporárias do Tower. Os 15 biomas fixos têm perfis próprios. Instâncias vulcânicas legadas também são reconhecidas pelos quatro biomas antigos. O adaptador injeta um inteiro por frame na API de uniforms do Oculus 1.8.0. O shader usa esse valor nos passes existentes de céu e reflexão, névoa e composição final.

Os perfis contêm dois pontos do gradiente de céu, cor e densidade de névoa, carga de nuvens, exposição, saturação e contraste. A contribuição de névoa diminui em regiões escuras e junto ao jogador. A água conserva seu caminho ótico debaixo da superfície. O índice zero segue os passes originais, inclusive o céu cósmico. A mudança de nível limpa a seleção local e aguarda o primeiro chunk válido do destino. O Oculus ainda pode reconstruir o pipeline ao trocar o nível, inclusive ao retomar o Overworld.

Edite os valores no catálogo `shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/lib/dungeon_profile.glsl` e regenere o ZIP antes de testar. Em ordem, `horizon`, `zenith` e `fog` são cores RGB normalizadas, `density` define a densidade da névoa, `burden` define a carga de nuvens e `exposure`, `saturation` e `contrast` são multiplicadores da composição. A exposição afeta o resultado visual e a iluminação de gameplay continua a cargo do Minecraft.

Comandos locais do cliente:

- `/toe atmosphere info` mostra dimensão, nome do perfil e registro do uniform.
- `/toe atmosphere list` lista original e os 15 temas.
- `/toe atmosphere preview crystal` compara outro perfil no nível atual. O override termina ao trocar de nível ou sair.
- `/toe atmosphere reset` restaura a seleção automática.

## Decoração e identidade

`NaturalScatterFeature` equipa cada tema com duas entradas de datapack. A microdecoração distribui fragmentos, plantas, fungos ou cristais. A escala intermediária combina formações e troncos de três a cinco blocos em terreno compatível. A escala grande usa os marcos procedurais de `DungeonLandmarkFeature`. As features respeitam o bioma, a superfície, as referências de estruturas e os limites locais do chunk. Cinco modificadores compartilham conjuntos de decoração com biomas selecionados do Overworld e do W007. O W008 continua usando sua decoração subterrânea existente.

Os marcos incluem árvores de copa larga, manguezais com poças rasas, fungos gigantes, costelas fósseis e grupos de colunas de pedra, gelo ou ametista. Nas colunas inclinadas, o bloco no cotovelo mantém a ponta conectada ao fuste. A amostragem de água verifica a vizinhança da chegada no pântano e na floresta ancestral. Ela mede a geração existente e não introduz uma revisão global de aquíferos.

Os 15 cadernos de referência ficam em `docs/references/dimensions/<tema>/REFERENCES.md`. A composição usa Ancient Forest, Wildspire Waste, Coral Highlands, Rotten Vale e Hoarfrost Reach como repertório de escala e silhueta. Os cadernos apontam para as fontes dos autores. [Monster Hunter: World](https://store.steampowered.com/app/582010/MONSTER_HUNTER_WORLD/) · [Hoarfrost Reach](https://news.capcomusa.com/monster_hunter/blog/2019/05/09/monster-hunter-world-iceborne-release-date-new-monsters-new-story-and-features-revealed) · [Galeria de Alex’s Caves](https://www.curseforge.com/minecraft/mc-mods/alexs-caves/gallery)

As referências de mods foram usadas na seleção de formas. Dusty Decorations lista licença MIT. Galosphere lista ARR e autoriza o uso do mod original em modpacks com crédito. Alex’s Caves lista LGPL-3.0-only, depende de Citadel e adiciona biomas próprios ao Overworld. Tumbleweed publica a versão 0.5.5 para Forge 1.20.1. Esta implementação usa apenas a geometria própria e os blocos existentes do Minecraft. [Dusty Decorations](https://www.curseforge.com/minecraft/mc-mods/dusty-decorations) · [Galosphere](https://modrinth.com/mod/galosphere) · [Alex’s Caves](https://modrinth.com/mod/alexs-caves) · [Tumbleweed](https://www.curseforge.com/minecraft/mc-mods/tumbleweed/files/4891607)

## Progressão e aparência

Em uma borda de 1.000 blocos, a chegada fica 320 blocos ao norte da arena. A saída normal continua vinculada à derrota do Guardião. O comando opcional `/toe challenge` usa o progresso individual de 100 abates, persistido na instância. Criaturas hostis qualificadas recebem a marca em spawn natural ou geração de chunk. A derrota do chefe e as criaturas introduzidas por comando não avançam o contador. Instâncias com saída final marcada bloqueiam novas entradas e seguem para o fechamento seguro.

Use `/toe dungeon list` para consultar os temas e `/toe dungeon info` para a instância atual. Em QA, `/toe dungeon tp cave` e `/toe dungeon tp boss` permitem inspeção direta. A saída administrativa `/toe dungeon exit` encerra a instância com segurança. Os motivos de recusa ficam no log do servidor, incluindo o limite de instâncias e permissões.

Zumbis, esqueletos, aranhas, creepers e endermen recebem detalhes regionais gerados em pixels além do pigmento base. A textura original de packs externos continua protegida pelo fallback. As seis espadas comuns ganharam quatro unidades de modelo na lâmina e na ponta deslocada. A escala do cabo volta ao tamanho base e a translação de terceira pessoa centraliza a empunhadura. O alcance e o dano continuam com os valores de combate existentes.

## Reversão e pendências

A matriz final em `run-placement-qa` passou 161 verificações. Percorreu os 15 temas e repetiu as entradas de pântano e floresta ancestral. Verificou o retorno ao perfil original, o descarte das instâncias, o bloqueio de abates artificiais e o limiar de 100 com contador preparado em 99. Na saída, o Oculus refez o pipeline quando o nível mudou. As regras isoladas passaram 60 verificações de combate, 104 de esquiva e 43 de movimento.

Em janela a 1280 × 720, foram amostrados 1.284 quadros perto da chegada às dungeons. Entre os temas, as médias ficaram entre 16,57 e 16,76 ms, o p95 entre 19,01 e 22,30 ms e o p99 entre 21,08 e 50,24 ms. Os tempos incluem carregamento e o limite de quadros do QA. A rodada mede o comportamento da versão atual e não quantifica o custo incremental do shader. Na amostragem de água, o pântano teve 0 de 25 colunas com água nas duas seeds. A floresta ancestral teve 0 e 3 de 25 nas duas seeds.

O log da matriz fica em `.logs/art004-shader002-release-qa.log` e as capturas em `run-placement-qa/screenshots/polish-*.png`. Algumas capturas da chegada têm a vista bloqueada pelo relevo e precisam de novo enquadramento para aprovação visual.

Na validação do Overworld, o botão de criação da interface real abriu o mundo descartável de seed 42 com `towerofentropy:macro_overworld` como gerador padrão. Seis amostras de chunks W008 registraram o bioma esperado sem divergências na malha de biomas. A rotina terminou com sucesso, com avisos de vizinhança de renderização nas cenas `w008-glacial_caverns` e `w007-aerial`. O resultado está em `.logs/art004-shader002-default-world.log`.

O cliente habitual abriu em `minecraft/run` e carregou o Fantasy Foundation via Oculus. O arquivo `options.txt` manteve o SHA-256 original. A mudança em `oculus.properties` se restringiu ao carimbo de data que o próprio Oculus regrava na inicialização. Nenhum save pessoal foi aberto.

Para reverter, feche o cliente, descarte as instâncias de teste e restaure os arquivos de `DimensionAtmospheres`, o coremod do uniform, o diretório e ZIP do Fantasy Foundation, as features, os modificadores de bioma e os modelos desta revisão. Compare a geração usando uma cópia anterior do mundo, porque os chunks existentes conservam os blocos gravados.

Permanecem pendentes os modelos regionais externos, novos bosses temáticos, a cobertura completa de decorações W007/W008, uma galeria subterrânea por tema, a interpolação entre perfis e a comparação controlada de desempenho entre as três revisões. As capturas de QA mostram locais e seeds específicos.
