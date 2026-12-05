# Mochila, lanterna de cintura, Elytra e desempenho

## Instância jogável

Para o controle atual de planagem e o ajuste posterior de orientação, consulte [G004.9 e M012](M012_COMBAT_IMPACT_AND_MOVEMENT_INPUT.md).

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. O diretório do cliente é `minecraft/run`. O cache local de mods e recursos fica em `minecraft/.downloads/toe-integrations`. Em outro checkout, execute `.\scripts\install-external-mods.ps1` uma vez com acesso à rede antes de abrir o jogo offline.

- **Mochila.** Abra com **B**. O modelo original do Sophisticated Backpacks é renderizado no torso animado. O adaptador corrige a reflexão herdada do R3 antes de desenhar a mochila. Slot persistido no inventário do jogador **35**.
- **Lanterna.** Abra o inventário do Curios com **Y** ou com a tecla configurada em Controles. A tecla padrão deixa **G** disponível para os gestos do CPM. Equipe uma lanterna comum no slot **Belt**, índice **0** da capacidade do Curios. O modelo tridimensional suspenso do Minecraft acompanha a pelve no lado oposto ao punho da espada e oscila com a caminhada. O Fantasy Foundation recebe a emissão da lanterna diretamente do slot. Para verificar em jogo, deixe as mãos livres, retire a mochila e observe o chão e as paredes de uma caverna ao remover e recolocar a lanterna.
- **Personagem novo.** A seleção de classe usa a mesma concessão de mochila e de lanterna para Guerreiro, Arqueiro e Mago. O save anterior com lanterna presa na mochila transfere o ItemStack para o cinto. Com o cinto ocupado, a antiga lanterna vai para a fila persistente de itens até haver espaço no inventário. Mochilas guardadas mantêm o NBT legado até serem equipadas.
- **Elytra.** O cliente carrega automaticamente o ZIP Ender Dragon Elytra 1.0.1 verificado por SHA-512. A asa padrão do pack tem prioridade sobre a textura da capa quando o recurso efetivo vem desse pack. Use o slot de asas do Tower of Entropy e inicie a planagem no ar. [Ender Dragon Elytra 1.0.1](https://modrinth.com/resourcepack/elytra-ender-dragon/version/SlqwHa8t)

## Integração da lanterna

A distribuição oficial Forge 1.20.1 de Toni’s Immersive Lanterns 1.0.6 exige TxniLib e uma pilha de acessórios e luz dinâmica. Em QA, Accessories beta49 primeiro exigiu Cloth Config. Com essa dependência instalada, o cliente falhou no mixin `MinecraftClientMixin` de `fabric-screen-api-v1`, no campo `f_91080_`. A troca pelo backend Curios produziu o mesmo erro. O TxniLib 1.0.24 inclui Forgified Fabric API e o encapsulamento Fabric também aparece nas versões anteriores inspecionadas. As reproduções estão em `.logs/belt-first.log`, `.logs/belt-cloth.log` e `.logs/belt-curios.log`. [Immersive Lanterns 1.0.6](https://modrinth.com/mod/immersive-lanterns/version/bKAfmaXM)

A integração jogável usa Curios Forge 5.14.1, o modelo vanilla da lanterna e a iluminação equipada do Fantasy Foundation. Curios conserva o slot, a sincronização e o NBT. Com os JARs de `gradle/belt-mods.lock.json` no cache, `.\scripts\gradle.ps1 runClient --offline -PtoePlacementTest -PtoePlacementShaders -PtoeExternalStage=5 -PtoeBeltLanternQa` reproduz a integração experimental externa na instância isolada.

## Desempenho

O perfil padrão inclui Entity Culling 1.7.4 e ImmediatelyFast 1.3.4, junto de Embeddium, Oculus, ModernFix e FerriteCore. O mecanismo atual de exclusões permite testar um problema visual com `-PtoeSkipEntityCulling`; `-PtoeExternalStage=3` desativa os dois mods novos de desempenho.

As versões, distribuições oficiais, licenças e hashes dos JARs estão em [external-mods.lock.json](../gradle/external-mods.lock.json), [belt-mods.lock.json](../gradle/belt-mods.lock.json) e [extra-performance.lock.json](../gradle/extra-performance.lock.json). O instalador baixa os arquivos das distribuições originais para o cache local.

FastFurnace e Placebo têm um perfil isolado `-PtoeExtraPerfQa`. Prepare os JARs com `.\scripts\install-external-mods.ps1 -ExtraPerformance`. Dynamic FPS, BadOptimizations, Clumps e Alternate Current precisam de avaliação individual. Dynamic FPS altera a cadência fora de foco. BadOptimizations altera rotinas do cliente que se sobrepõem a trabalho de luz e céu. Clumps modifica o agrupamento de XP e Alternate Current altera a atualização de redstone. Voxy e Distant Horizons ficam para uma avaliação própria de disponibilidade no Forge, interoperabilidade com Oculus, memória e processamento de chunks.

### Medição em floresta

Três passagens por perfil em GTX 1050 Ti, janela com framebuffer de 1280 × 720, distância 12, VSync desativado e Fantasy Foundation `EQUILIBRADO`. A etapa 3 é a referência anterior capturada no mesmo equipamento. A etapa 5 também carregou Curios e o pack da Elytra. A cena não mede o custo da iluminação da lanterna equipada, nem isola a contribuição de cada mod.

| Métrica | Etapa 3 | Etapa 5 |
| --- | ---: | ---: |
| FPS, mediana das médias | 96,27 | 99,50 |
| 1% low, mediana | 74,22 | 75,19 |
| Frame time médio, mediana | 10,39 ms | 10,05 ms |
| Frame time p95, mediana | 11,90 ms | 11,58 ms |
| Frame time p99, mediana | 12,45 ms | 12,10 ms |
| Heap ao fim da terceira passagem | 629 MiB | 515 MiB |

O ganho de FPS médio mediano foi de 3,35% nessa cena. As amostras pontuais de heap variaram de 566 a 796 MiB na etapa 3 e de 515 a 714 MiB na etapa 5. Logs em `.logs/external-forest-candidate.log` e `.logs/maximum-forest.log`.

Uma passagem adicional por cenário manteve Curios e o pack da Elytra ativos nas duas etapas. A coluna FPS mostra a taxa média observada. O cenário de multidão tinha 60 zumbis sem IA. O de combate tinha um alvo.

| Cenário | FPS 3 → 5 | 1% low 3 → 5 | p95, ms 3 → 5 | p99, ms 3 → 5 |
| --- | ---: | ---: | ---: | ---: |
| Área aberta | 120,37 → 119,74 | 96,45 → 93,50 | 10,04 → 9,93 | 10,27 → 10,35 |
| Caverna com tochas | 175,06 → 173,15 | 118,72 → 127,89 | 7,22 → 7,16 | 7,67 → 7,57 |
| Multidão | 145,67 → 144,25 | 112,48 → 110,72 | 8,06 → 8,17 | 8,47 → 8,58 |
| Combate | 136,94 → 136,79 | 90,93 → 106,91 | 8,45 → 8,38 | 9,02 → 8,83 |

Os FPS médios nesses quatro recortes variaram em até 1,1% entre etapas. Uma passagem por cenário dá uma indicação, com variação de execução ainda sem estimativa. Logs em `.logs/maximum-scenes-3.log` e `.logs/maximum-scenes-5.log`. Ficam pendentes medições controladas de geração de chunks, mapa, estúdio, combate com muitos alvos ativos e uso separado de cada otimização.

## Validação e capturas

Os 104 casos de rolamento, 60 de combate e 43 de movimento passaram. O cliente Forge com Fantasy Foundation passou 25 verificações em um mundo novo descartável. O log `.logs/belt-hanging-final.log` inclui a concessão inicial ao Guerreiro, a contagem de uma lanterna no cinto e zero soltas, B, renderização da mochila, coleta, colocação, Elytra e remoção e reativação da luz com ambas as mãos livres e sem mochila. Os testes dos kits de Arqueiro e Mago confirmaram os mesmos itens. A abertura do Curios com Y passou em `.logs/belt-kit-key-final.log`.

Uma cópia de um save com `TowerOfEntropyLantern` passou pelas mesmas 23 verificações em `.logs/belt-migration-extra-qa.log`. O NBT antigo saiu da mochila e o cliente recebeu uma lanterna no cinto, sem cópia solta. FastFurnace 8.0.2 e Placebo 8.6.3 carregaram nesse teste. A avaliação de fornos sob carga e a promoção ao perfil padrão seguem pendentes.

Uma segunda cópia, criada depois de salvar a migração, manteve exatamente uma lanterna ao reabrir o mundo e depois do respawn com a regra normal de preservação do inventário. Log em `.logs/belt-lifecycle-qa.log`.

O comando habitual offline abriu o menu principal em `minecraft/run` e carregou Curios, Entity Culling, ImmediatelyFast, Fantasy Foundation e o pack automático da Elytra. A inicialização do jogo registrada pelo ModernFix foi de 27,51 s. Nenhum save original foi aberto. O hash de `run/options.txt` permaneceu igual ao anterior. Log em `.logs/backpack-normal-start.log`.

- [Mochila equipada e espada](../run-placement-qa/screenshots/external-qa-worn.png)
- [Inventário nativo da mochila](../run-placement-qa/screenshots/external-qa-backpack.png)
- [Lanterna equipada na câmara subterrânea](../run-placement-qa/screenshots/external-qa-belt-cave.png)
- [Mesma câmara com a lanterna removida](../run-placement-qa/screenshots/external-qa-belt-cave-off.png)
- [Elytra durante a planagem](../run-placement-qa/screenshots/external-qa-elytra.png)
- [Clipe da planagem](../run-placement-qa/screenshots/external-qa-elytra-flight.gif)
- [Clipe da caminhada com lanterna na câmara](../run-placement-qa/screenshots/external-qa-belt-walk.gif)

A captura da câmara mede luminância de tela em 2.210 pixels da mesma área do piso. A média passou de 14,43/255 com o cinto vazio a 24,00/255 com a lanterna equipada. Os dois estados têm as mãos livres e a mochila guardada. A aprovação visual e de usabilidade continua pendente.

Os clipes registram o framebuffer do cliente de QA em 640 × 360 e têm 20 quadros de planagem e 15 de caminhada. Podem ser repetidos com `-PtoePlacementTest -PtoePlacementShaders -PtoePlacementElytra -PtoeExternalStage=5 -PtoeCuriosBelt -PtoeEquipmentCapture`. Ainda faltam gravações específicas de corrida e rolamento e capturas dedicadas da vista lateral com diferentes armaduras.

## Reversão

- Faça uma cópia do mundo antes do primeiro acesso com a integração. Para desfazer a migração do cinto, restaure essa cópia com a versão anterior do projeto. Retire a lanterna do cinto antes de remover Curios caso queira manter os demais avanços do mundo.
- Para desativar o registro automático da Elytra, inicie com `-PtoeVanillaElytra`. Se o ZIP antigo também estiver ativo como pack opcional, desative-o no menu de recursos.
- Para investigar renderização sem os novos mods de desempenho, execute o perfil 3. A configuração e os mundos de QA usam diretórios próprios.
