# Correções do QA manual das dungeons

## Entrada e recompensas

Interaja com um portal de entrada no Overworld. A instância só é criada depois que o servidor validar a opção. Esc cancela a seleção sem criar uma dungeon. Se o jogador receber um ataque enquanto escolhe, a tela fecha e o dano segue as regras normais do Overworld.

O servidor registra o nível RPG do criador e a dificuldade da instância. Fácil aplica −4, Médio aplica 0 e Difícil aplica +4. Cada criatura recebe uma variação de −3 a +3, limitada ao intervalo de 1 até 150 ou ao limite de servidor, se menor. O nível de cada criatura é persistido após a criação. Instâncias anteriores ganham dificuldade Média ao carregar. A referência compartilhada do criador é provisória para multiplayer.

O Guardião materializa um baú compartilhado e abre a passagem de volta. As três tabelas ficam em `data/towerofentropy/loot_tables/chests/dungeon`. Elas usam 3, 4 e 6 rolagens de materiais e uma rolagem separada de ferramenta. A raridade e os materiais da tabela ainda precisam de balanceamento por tema e nível. Baú, conteúdo e estado de derrota usam o armazenamento normal do mundo. A entrega ainda não cobre recuperação transacional de desligamento abrupto.

O desafio de 100 aceita qualquer criatura elegível gerada naturalmente e consome sua marca ao contabilizar a morte. O Guardião e criaturas geradas por comando ficam fora da contagem. Após morrer, o jogador volta ao Overworld pelo fluxo de respawn e as penalidades RPG continuam sob responsabilidade do sistema de morte existente.

## Geração e atmosfera

As tentativas das features recentes foram reduzidas à metade. As árvores da Floresta Sombria passam de 16 para 4 tentativas por chunk e o marco florestal também vai a um quarto da frequência. As ossadas de superfície e subsolo das Terras Putrefatas vão a um décimo, com crânios, espinhas e costelas variadas na superfície. O Vale dos Cristais usa ardósia e ametista, inclusive nas pontas das formações subterrâneas. Mudanças de colocação e superfície aparecem em chunks novos.

O Fantasy Foundation mantém a direção de luz e o sombreamento das dungeons. O passe de céu pula nuvens, discos e halos celestes quando o perfil temático está ativo. O passe de texturas celestes também descarta seus fragmentos. O Overworld mantém o caminho original.

A regra de iluminação dos spawns temperados passou de 7 para 15, mantendo o limite de luz de bloco em zero. O spawner de superfície tenta pontos entre 24 e 68 blocos de jogadores próximos do relevo, em chunks com entidades ativas. Usa as tabelas do tema, a regra de colocação da espécie, a checagem de chão e fluido, a distância de todos os jogadores, obstrução e o veto de outros mods. Nas tentativas de superfície, o limite de luz da dimensão substitui a preferência vanilla de navegação por áreas escuras. O spawner só complementa regiões com menos de quatro hostis expostos e menos de 72 hostis no volume consultado. Hoglins admitidos no Bosque Carmesim recebem a imunidade própria ao entrar. A regra vanilla de conversão continua em outros níveis.

## Tumbleweed

O cliente de desenvolvimento usa o artefato oficial Tumbleweed 0.5.5 para Forge 1.20.1, LGPLv3, carregado por ForgeGradle quando presente em `.downloads/toe-integrations/tumbleweed-forge-1.20.1-0.5.5.jar`. O repositório não incorpora o JAR. O Gradle verifica o SHA-512 e remapeia o mod para a execução local. O datapack restringe o spawner do mod ao Deserto Eterno, que já possui arbustos secos. [Arquivo oficial](https://www.curseforge.com/minecraft/mc-mods/tumbleweed/files/4891607) · [Licença](https://www.curseforge.com/minecraft/mc-mods/tumbleweed/license)

O Enderman Overhaul oferece Forge 1.20.1 e publica os assets como ARR. As novas variantes daqui usam padrões próprios na textura base e preservam as camadas emissivas existentes. [Enderman Overhaul](https://modrinth.com/mod/enderman-overhaul)

O Medieval Armory 1.2.0 para Forge 1.20.1 traz modelos e texturas de armadura. A página lista MIT, mas o JAR oficial declara `license="Not specified"` e não inclui um arquivo de licença. O JAR também aplica penalidade de velocidade às armaduras vanilla. Por isso ele ficou na análise de candidatos, sem redistribuição de assets ou instalação. [Projeto Medieval Armory](https://www.curseforge.com/minecraft/mc-mods/medieval-armory-armor-classes/license) · [Artefato 1.2.0](https://www.curseforge.com/minecraft/mc-mods/medieval-armory-armor-classes/files/8434200)

## Combate e criaturas

O rolamento padrão passou de 3,75 para 7,5 blocos com o multiplicador padrão 1,5. Sua janela de invulnerabilidade passou de 7 para 14 ticks, do tick 3 ao 16 inclusive. O deslocamento mantém os 14 ticks. A sessão permanece em recuperação até o fim da janela. A validação aceita dois passos de rede agrupados no mesmo tick, preservando o limite acumulado e a colisão vanilla.

As raridades de hostis processados pelo RPG persistem em NBT, com pesos iniciais configuráveis 75/18/6/1 e limites de raros na vizinhança ativa. Elites e minichefes podem causar lentidão, queimadura ou veneno em acertos confirmados. Zumbis explosivos carregam TNT, sinalizam a detonação e causam dano de combate em alcance curto, sem destruir blocos. O tempo de aviso, raio e dano inicial são configuráveis. As cores das raridades aparecem separadas da cor relativa de nível no indicador existente. Zumbis e esqueletos podem receber armas e peças de armadura pelos slots nativos, com conjuntos completos para elites e minichefes. As seis picaretas compartilham um modelo com cabo, encaixe e ponteiras tridimensionais. A espada comum recebeu um pequeno ajuste no attachment local sem mudar a lâmina.

O canal de rede RPG passou para a revisão 4 para enviar nível e raridade juntos. Use a mesma revisão do mod no cliente e no servidor. O Nether e o End também podem receber raridades em criaturas hostis, preservando o escopo do nivelamento territorial.

## Teste e reversão

Na pasta `minecraft`, use `.\scripts\gradle.ps1 runClient --offline`. Crie um mundo descartável com comandos habilitados e use `/toe dungeon giveportal desert`. Coloque o portal e interaja para abrir a seleção. O comando `/toe dungeon enter desert` abre a mesma tela. Para QA administrativo direto, use `/toe dungeon enter desert hard`, `/toe dungeon info`, `/toe dungeon tp boss` e `/toe dungeon exit`. No Overworld, `/toe mob spawn minecraft:zombie glacial elite explosive` mostra um zumbi com variante glacial, raridade elite e afixo explosivo.

Para reverter, feche o cliente, descarte os mundos de teste e restaure os recursos e o código desta revisão a partir de uma cópia anterior. A camada do Tumbleweed é desativada ao retirar o JAR local e o datapack correspondente. A geração gravada em chunks antigos permanece até restaurar uma cópia do save.

| Frente | Arquivos principais |
| --- | --- |
| Entrada, loot e descarte | `TemporaryDimensions.java`, `InstanceStorage.java`, `DungeonDifficulty.java`, `DungeonEntryMenu.java`, `DungeonEntryScreen.java`, `DimensionPortals.java`, `loot_tables/chests/dungeon/` |
| Geração e shader | `DungeonSurfaceSpawns.java`, `DungeonLandmarkFeature.java`, `DungeonCaveFeature.java`, `VolcanicArena.java`, arquivos de temas e features do datapack, `skydome.glsl`, `gbuffers_skytextured.fsh`, `dungeon_profile.glsl` e ZIP do Fantasy Foundation |
| Raridades e variantes | `MobRarity.java`, `RpgMobs.java`, `RpgEvents.java`, `ExplosiveMobAffix.java`, `MobVariants.java`, `RegionalMobTextures.java`, `MobHealthBars.java` e rede RPG |
| Equipamento e rolamento | `PlayerRendererR3.java`, os seis modelos de picareta, `forged_pickaxe.json`, `RollRules.java`, `RollController.java` e `LocomotionController.java` |
| Dependência externa | `build.gradle`, tag `tumbleweed:whitelist` e JAR local com SHA-512 travado |

## Evidências

A matriz em `run-placement-qa` passou 171 verificações no log `.logs/d006-final-qa.log`. A seleção apareceu no cliente antes da criação. O servidor confirmou a escolha, gravou a loot table Média no baú e abriu a saída após a derrota do Guardião. O teste confirmou a proteção de um Hoglin inserido no Bosque Carmesim e a inscrição do Deserto Eterno no tag do Tumbleweed. A captura `run-placement-qa/screenshots/polish-desert.png` mostra a entidade original em uma execução com uma instância de teste criada pelo QA. Ela não mede a frequência do spawner.

Em janela a 1280 × 720, os 1.282 quadros obtidos nas chegadas das 15 dungeons tiveram médias por tema entre 16,54 e 16,70 ms, p95 de 18,95 a 21,55 ms e p99 de 23,29 a 53,32 ms. A execução inclui o limite de quadros e o carregamento inicial. Também passaram 109 verificações isoladas de rolamento, 60 de combate, 43 de movimento e a conferência dos filtros de raridade das 30 decorações próprias.

O teste de rolamento em cliente passou 172 verificações em `.logs/d006-roll-release-qa.log`. A distância foi de 7,50 blocos em linha reta e na diagonal e de 0,20 junto à parede de teste. Antes da rodada final, o personagem de QA precisava selecionar uma classe para que a tela de seleção deixasse de interceptar o teclado. A execução com a classe escolhida também detectou o agrupamento de dois pacotes que provocava a interrupção prematura.

O QA de equipamento passou as 63 verificações do cliente em `.logs/d006-equipment-qa.log`, incluindo seis modelos 3D carregados de cada família de ferramentas e espadas. As amostras de UV das seis picaretas foram conferidas nos pixels do atlas original. A validação técnica de carregamento precede a aprovação de enquadramentos em uso.

A rodada `.logs/d006-validation-release.log` passou 178 verificações, incluindo morte, respawn no Overworld, descarte da instância vazia e detonação sem quebra do bloco de controle. O censo após 100 ticks registrou spawns naturais nos 15 temas, com criaturas expostas em 13. Pântano e Afogada tiveram apenas criaturas classificadas como cobertas nessa amostra. O Deserto Eterno, observado por 420 ticks, gerou sete Tumbleweeds espontâneos além da entidade de captura. Em 1.286 quadros a 1280 × 720, as médias por tema ficaram entre 16,44 e 16,83 ms e o p95 ficou entre 19,07 e 20,58 ms. O contador de 100 foi validado no limiar em uma instância preparada pelo QA.

O teste `.logs/d006-worldgen-qa.log` criou pela interface o mundo de seed 42 em `run-placement-qa` e confirmou o gerador padrão `towerofentropy:macro_overworld`, com a feature de decoração registrada. A captura da interface fica em `run-placement-qa/screenshots/w007-default-world.png`.

O cliente habitual abriu no menu de `minecraft/run`, com Oculus, Fantasy Foundation e Tumbleweed carregados, conforme `.logs/d006-normal-client.log`. O ZIP instalado tem o mesmo SHA-256 do ZIP de origem. O SHA-256 de `options.txt` e os valores de `oculus.properties` permaneceram iguais. Nenhum save pessoal foi aberto.

## Lacunas para aprovação

Restam a repetição do censo natural em mais seeds, os casos de reconexão em multiplayer e a comparação controlada de desempenho. Na arte, seguem pendentes os 15 conjuntos de armadura com silhuetas por classe e a validação de ferramentas em cada pose e anatomia. No combate, faltam a correção visual do terceiro ataque e a captura em câmera lenta. O catálogo de raridades ainda não cobre todos os afixos nem a regionalização dos pesos. A entrada continua indisponível em mundos Pacíficos, pois as criaturas hostis usam as regras vanilla de despawn.
