# Catálogo de dimensões e variantes regionais

O catálogo usa o Infiniverse 1.0.0.5 e o mesmo ciclo de entrada, saída e descarte do protótipo. Em `minecraft`, use `.\scripts\gradle.ps1 runClient --offline`. Em um mundo descartável, coloque e use o portal do tema ou, com permissão administrativa, execute `/toe dungeon enter volcanic`. Use `/toe dungeon list` para ver os IDs. O preenchimento automático também lista os temas.

| Tema | Bioma da instância | Guardião provisório |
| --- | --- | --- |
| Terras Vulcânicas | `dungeon_volcanic` | Cubo de magma |
| Pântano Esquecido | `dungeon_swamp` | Slime |
| Reino Fúngico | `dungeon_fungal` | Aranha |
| Vale dos Cristais | `dungeon_crystal` | Golem de ferro |
| Terras Putrefatas | `dungeon_putrid` | Husk |
| Deserto Eterno | `dungeon_desert` | Husk |
| Floresta Ancestral | `dungeon_ancestral_forest` | Devastador |
| Reino Glacial | `dungeon_glacial` | Urso polar |
| Floresta Sombria | `dungeon_dark_forest` | Enderman |
| Bosque Carmesim | `dungeon_crimson` | Hoglin |
| Selva Primordial | `dungeon_primordial_jungle` | Devastador |
| Arquipélago Afogado | `dungeon_drowned` | Afogado |
| Cânions Escarlates | `dungeon_scarlet_canyons` | Husk |
| Terras Corrompidas | `dungeon_corrupted` | Warden |
| Picos dos Titãs | `dungeon_titan_peaks` | Golem de ferro |

Cada instância nova usa `FixedBiomeSource`, inclusive em coordenadas subterrâneas. O catálogo define fluido, altura de fluido, preset de ruído, superfície, piso das cavernas, população e Guardião. A geração usa carvers e colocação vanilla de minério com pedra e ardósia como hospedeiras, além de formações subterrâneas temáticas. A borda continua separada e tem 1.000 blocos de largura. Os quatro biomas do protótipo continuam registrados para permitir reabrir instâncias vulcânicas gravadas antes da mudança. Instâncias novas usam o bioma vulcânico único.

Os portais usam um quadrado com obsidiana nos cantos, obsidiana chorona nas bordas e o bloco do tema no centro. Confira as receitas em `data/towerofentropy/recipes` ou obtenha o item com `/toe dungeon giveportal <tema>`. Os administradores também podem consultar instâncias com `active`, `info`, `seed` e `boss`, ou usar `locate cave`, `tp cave`, `tp boss` e `exit`. Os comandos de instância por UUID da versão anterior continuam em `/dungeon`.

O nível do jogador que abriu a instância é persistido como referência. Os mobs comuns nascem numa faixa de dois níveis para cima ou para baixo, com os limites RPG existentes. O Guardião conserva os atributos do tema e recebe identificação persistente que o exclui do hitstun comum. O spawn e o respawn utilizam as configurações vanilla do bioma e a lista de criaturas permitidas da instância.

## Variantes de criaturas

O servidor resolve a paleta usando o bioma XYZ e grava o identificador em `TowerRegionalVariant`. Para um mob antigo sem marca, usa o bioma atual na primeira inicialização. O cliente recebe UUID e paleta pelos pacotes de rastreamento e usa a textura base vanilla com uma transformação de cor. Modelos, hitboxes e propriedades persistentes das criaturas continuam sendo os originais. Texturas fornecidas por outros packs permanecem com a aparência escolhida pelo pack.

`/toe mob variants` lista os temas. `/toe mob spawn minecraft:zombie volcanic` e os demais pares registrados servem para revisar as paletas em QA. A seleção atual é determinística por bioma. Combinações sem cobertura preservam a aparência original.

A solução registra 65 tipos de entidade elegíveis e 11 paletas regionais, além da aparência original. O número de tipos elegíveis descreve o cadastro, e a renderização em todos os tipos ainda precisa de QA. ETF, EMF e Fresh Animations seguem como candidatos a uma integração visual própria. Modelos regionais externos e estatísticas funcionais de elites permanecem pendentes. [ETF](https://modrinth.com/mod/entitytexturefeatures) · [EMF](https://modrinth.com/mod/entity-model-features) · [Fresh Animations](https://modrinth.com/resourcepack/fresh-animations)

## Validação

A matriz Forge em mundo descartável passou 106 verificações. Percorreu os 15 temas e, para cada um, conferiu entrada, bioma registrado único com amostra subterrânea, portal registrado, paleta do Guardião gravada no NBT, saída e exclusão de arquivos. Também repetiu o ciclo com duas instâncias vulcânicas simultâneas, confirmou isolamento do descarte e da borda do Overworld e verificou que o cliente criou uma textura regional para o Guardião Vulcânico. Os Guardiões foram derrotados por dano da fixture de QA. [Log da matriz](../.logs/d002-visual-qa.log)

O cliente habitual abriu sem flags em 29,973 s com Fantasy Foundation. O SHA-256 de `run/options.txt` permaneceu igual. O ensaio integrado registrou avisos de atraso do servidor durante ciclos sucessivos de instâncias. [Log do cliente habitual](../.logs/d002-normal-client.log)

Ainda faltam testes manuais de mineração e de exploração subterrânea por tema, uma galeria do terreno e das criaturas, revisão de frequências de spawn, testes com dois clientes reais e benchmarks sob Fantasy Foundation. A matriz de integração mede comportamento e isolamento em um cliente integrado.

## Reversão

No mundo de teste, saia das dungeons e confirme que as instâncias foram descartadas antes de voltar a uma revisão anterior. Para um save com novos blocos de portal ou instâncias ainda registradas, use uma cópia anterior à mudança. Preserve os diretórios Anvil e mapas do Overworld.
