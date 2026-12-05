# D008 — Progressão, dungeons e exploração

Entrega em validação. A instância jogável fica em `minecraft/run`. Execute `.\scripts\gradle.ps1 runClient --offline` a partir de `minecraft`. Os mundos descartáveis da automação ficam em `minecraft/run-placement-qa`.

## O que testar

| Mudança | Teste manual |
| --- | --- |
| XP RPG | Crie um personagem, escolha uma classe, derrote criaturas de níveis e raridades diferentes e observe o nível, os pontos e as duas barras de XP. A curva para avançar é `100 + 25 × (L−1) + floor(0,65 × (L−1)²)` e o limite é 150. A migração preserva a fração de XP no nível atual, com arredondamento para baixo. |
| Torres | Em um mundo novo criado pela tela padrão, use `/toe tower list` e `/toe tower locate glacial` com permissão de operador. `/toe tower place glacial` é um comando de QA e exige um volume vazio em chunks carregados a partir da posição de execução. Abra o portal identificado na entrada e selecione a dificuldade. |
| Dungeons | Teste caminhada, corrida, salto e rolamento junto ao limite. As instâncias usam uma borda física de 1.000 blocos sem o desenho ou o dano da borda vanilla. Compare mineração em chunks de dungeon com o Mundo Superior. As 15 dungeons acrescentam tentativas de geração de minério. Ouro e diamante recebem metade da frequência adicional dos demais, em média. |
| Rolamento | Compare o rolamento em terreno plano, junto a um obstáculo e em declive. A distância configurada padrão é 5,625 blocos, com 14 ticks de avanço, 14 de invulnerabilidade e recuperação até o tick 17. |
| Títulos e dano | Atravesse fronteiras de bioma, entre em uma dungeon e acerte alvos simples e múltiplos. O título exige 20 ticks estáveis, dura 72 ticks e tem intervalo de 200 ticks. Os números usam o dano pós-mitigação e pós-absorção do servidor, limitado pela vida atual. O HUD usa ArcaneFont sem sombra. |
| Picaretas | Compare os seis materiais na hotbar e no inventário. O modelo 3D reaproveita os tons do material da lâmina e usa luz frontal no GUI. Teste também em mão e no chão com Fantasy Foundation. |
| Passos | Compare madeira, pedra, terreno natural e superfícies da dungeon com áudio ligado. Presence Footsteps é uma dependência local de cliente. Em uma instalação nova, execute `.\scripts\install-external-mods.ps1` para obter o artefato verificado. |
| Música | O volume geral da instância habitual está em 0. Ajuste-o no menu de som para escutar os passos e a trilha. Entre em jogo, atravesse uma caverna, aproxime-se de uma vila e entre em uma dungeon. O controlador vanilla mantém uma faixa por vez e usa o controle de volume de música existente. |

## Origem das torres

Os 15 temas foram adaptados de três estruturas do Complementary Structures: Towers 0.2.0. Os templates ganharam materiais regionais, entradas livres, identificação e um portal para a dungeon correspondente. A geração usa estruturas jigsaw do Tower e evita proximidade dos pontos de geração de vilas. O crédito e a licença MIT acompanham o recurso. [Publicação do artefato](https://modrinth.com/project/cs-towers/version/teBmxZmj)

As adaptações substituem os blocos do corpo da torre por uma paleta de materiais de cada tema e conservam os estados de orientação dos blocos reaproveitados. A entrada recebeu uma área de circulação, placa traduzida, lanterna e o bloco de portal do Tower. Spawners, inventários e recompensas dos templates de origem foram retirados. A base jigsaw acompanha a altura de superfície e usa a adaptação de terreno do Minecraft.

As medidas são do template em largura × altura × profundidade. A família de pântano conserva a altura original de 20 blocos. O espaçamento padrão é 44 chunks e a separação mínima da regra é 16 chunks. Um datapack pode substituir `data/towerofentropy/worldgen/structure_set/dungeon_towers.json` para alterar esses valores.

| Tema | Template | Biomas de geração |
| --- | --- | --- |
| `ancestral_forest` | 21×38×21 | Floresta primordial, taiga de pinheiros antigos e floresta |
| `corrupted` | 21×38×21 | Planícies de cinzas e floresta sombria |
| `crimson` | 21×38×21 | Floresta âmbar e floresta sombria |
| `crystal` | 21×38×21 | Vale cristalino e bosque de ametistas |
| `dark_forest` | 21×38×21 | Floresta sombria |
| `desert` | 41×48×41 | Deserto |
| `drowned` | 13×20×13 | Costa rochosa, praia e lagos encantados |
| `fungal` | 13×20×13 | Campos de cogumelos e vale fúngico gigante |
| `glacial` | 21×38×21 | Encostas nevadas, planícies nevadas e picos congelados |
| `primordial_jungle` | 21×38×21 | Selvas comum, esparsa e de bambu |
| `putrid` | 13×20×13 | Pântano, floresta sombria e abismo esquecido |
| `scarlet_canyons` | 41×48×41 | Terras áridas comuns, erodidas e arborizadas |
| `swamp` | 13×20×13 | Pântano, manguezal e lagos encantados |
| `titan_peaks` | 21×38×21 | Picos pontiagudos, picos pedregosos e colinas varridas pelo vento |
| `volcanic` | 21×38×21 | Montanhas de basalto, planícies de cinzas, vales de magma e picos pedregosos |

## Valores de progressão

A curva anterior usava `100 + 30 × (L−1) + floor(0,50 × (L−1)²)`. A recompensa partia de `12 + 4 × nível da criatura` e a diferença de nível entre criatura e jogador não reduzia o ganho. No D008, a recompensa base é `8 + 2 × nível da criatura`. O jogo multiplica pelo fator de raridade e aplica 100%, 75%, 40%, 15% ou 5% conforme a criatura está até 3, de 4 a 7, de 8 a 12, de 13 a 19, ou 20 ou mais níveis abaixo. Criaturas passivas recebem mais um fator de 25%. O resultado é arredondado para baixo. Um abate concede no máximo um nível.

| Nível | XP para avançar | Normal | Incomum | Elite | Miniboss | Guardião |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 100 | 10 | 12 | 25 | 50 | 100 |
| 15 | 577 | 38 | 47 | 95 | 190 | 380 |
| 50 | 2.885 | 108 | 135 | 270 | 540 | 1.080 |
| 100 | 8.945 | 208 | 260 | 520 | 1.040 | 2.080 |
| 149 | 18.037 | 306 | 382 | 765 | 1.530 | 3.060 |

As recompensas da tabela pressupõem uma criatura do mesmo nível do jogador. Os multiplicadores ficam em `progression.d008` do config de servidor. A geração anterior usava as tentativas vanilla dos minérios. A atual acrescenta uma segunda rodada para carvão, ferro, cobre, redstone e lápis-lazúli e uma segunda rodada em metade das tentativas para ouro e diamante. Esses valores representam tentativas configuradas, anteriores às restrições de altura, substituição e exposição.

## Configuração e reversão

- Ajuste `regionTitles`, `contextualMusic` e `damageNumbers.enabled`, `damageNumbers.durationTicks` ou `damageNumbers.scale` em `run/config/towerofentropy-hud-client.toml`.
- Inicie com `-PtoeDisablePresenceFootsteps` para desativar os passos adicionais. Ajuste o volume em `run/config/presencefootsteps/userconfig.json` com o cliente fechado. O menu F10 do port ainda está indisponível nessa versão. [Presence Footsteps Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/presence-footsteps-forge/files/5015286)
- Para reverter a geração e a migração de XP após salvar, use a revisão anterior do mod e restaure uma cópia do mundo feita antes do primeiro carregamento com D008. Torres já geradas fazem parte dos chunks salvos. As versões do cliente e do servidor devem usar o mesmo protocolo RPG.

## Áudio e fontes

O Reactive Music 1.3.3 para Forge 1.20.1 falhou durante a inicialização do ForgeGradle em QA. O mixin de `MinecraftClientMixin` procurou o método SRG `m_91398_` sem um refmap carregado. A solução local usa o `MusicManager` do Minecraft e cinco faixas do compositor Alexander Nakarada, obtidas nas páginas do autor e convertidas para Ogg Vorbis. [Versão testada do Reactive Music](https://modrinth.com/mod/reactive-music/version/jLWO7OV9)

| Perfil | Faixas CC BY 4.0 |
| --- | --- |
| Menu | [The Wizard](https://creatorchords.com/music/the-wizard/) |
| Exploração | The Wizard e [Medieval Chateau](https://creatorchords.com/music/medieval-chateau/) |
| Caverna e dungeon | [Grundar](https://creatorchords.com/music/grundar/) |
| Combate | [Mjolnir](https://creatorchords.com/music/mjolnir/) |
| Elites e minibosses | Mjolnir e [Dungeons and Dragons](https://creatorchords.com/music/dungeons-and-dragons/) |
| Guardiões | Dungeons and Dragons |
| Vilarejos | Medieval Chateau |

O perfil precisa permanecer estável por três segundos antes de mudar dentro da mesma dimensão. A reprodução mantém a faixa até o fim na maioria das trocas. O menu e o encontro com o guardião podem substituir a faixa atual.

## Validação registrada

- 109 verificações de rolamento, 60 de geometria e timing de combate e 43 casos de movimento passaram.
- Em jogo, a regressão passou em 172 de 172 verificações. O deslocamento medido foi 5,625 blocos em linha reta e na diagonal. O relatório está em `.logs/d008-roll-report.json`.
- A suíte de instâncias temporárias passou em 178 verificações. O cliente usou uma GTX 1050 Ti com Oculus em janela e framebuffer de 1280×720. Entre as amostras dos 15 temas, o tempo médio por quadro ficou entre 16,45 e 16,81 ms, o p95 entre 18,96 e 20,75 ms e o p99 entre 20,83 e 55,07 ms. As medições estão em `.logs/d008-dungeon-qa.log`.
- A análise dos recursos confirmou os 15 templates com um portal por torre e os 15 perfis de minérios de dungeon.
- A interface padrão criou um mundo com o gerador `towerofentropy:macro_overworld` e seed 42. O comando de localização encontrou a torre glacial a 3.030 blocos. A colocação em área vazia passou e a repetição no mesmo local foi recusada.
- Na geração natural, o portal glacial apareceu em `-2662 142 1491`. A interação com o bloco abriu o menu e a opção Médio criou uma dimensão temporária. O diretório `run-placement-qa/screenshots` contém `d008-natural-glacial-tower.png`, `d008-glacial-tower-entrance.png` e `d008-glacial-tower-portal.png`.
- O mundo descartável confirmou colisão na borda glacial, dano e aviso iguais a zero e retorno ao Mundo Superior. O cenário sintético de migração preservou classe, nível, atributos e pontos e converteu 205 XP antigos em 188 XP na curva nova no nível 10.
- Uma cópia de um save D007 preservou classe, nível 1 e 20 XP após abrir e salvar, com a marca de migração gravada somente na cópia. A instância habitual carregou Fantasy Foundation e Presence Footsteps e chegou ao menu. O SHA-256 de `run/options.txt` permaneceu idêntico.
- As capturas `run-placement-qa/screenshots/d008-region-pickaxes.png` e `d008-damage-number.png` mostram o título, as picaretas na hotbar e em mão e o número de dano. O servidor registrou 4,1101756 pontos de vida removidos e a interface exibiu 4,11 com duas casas decimais. O cliente estava em inglês na captura e usa ponto como separador nos números de dano.
- O decodificador leu integralmente os cinco Ogg. O evento de streaming do Forge confirmou a faixa de menu, e outro teste confirmou o streaming no Overworld. O QA com Fantasy Foundation registrou também a seleção do perfil Dungeon. A instância habitual chegou ao menu em 35,1 s com o controle de volume geral preservado em 0.

## Arquivos principais

- `rpg/RpgConfig.java`, `RpgData.java`, `RpgEvents.java` e `RpgNetwork.java` para curva, migração, recompensas e pacote de dano.
- `dimensions/TemporaryDimensions.java`, `DungeonTowerCommands.java` e `resources/data/towerofentropy/worldgen` para borda, comando de torre, catálogos e tentativas de minério.
- `client/ui/RegionTitles.java`, `DamageNumbers.java` e `ContextMusic.java` para feedback do cliente e perfis de música. Os créditos estão em `META-INF/tower-music-credits.txt`.
- `combat/RollRules.java`, `models/item/forged_pickaxe.json` e `gradle/presence-footsteps.lock.json` para rolamento, UV e luz das picaretas e dependência de passos.

Continuam pendentes a validação auditiva de todos os contextos, a comparação visual das picaretas nas cenas pedidas, as telas restantes da UI006, a cobertura visual restante das barras de vida, a validação manual das armaduras em movimento e a correção da trajetória do terceiro ataque leve.
