# Mochilas, ambiente e dependências externas

## Dependências e inicialização

A instância de desenvolvimento é `minecraft/run`. Em `minecraft`, use `.\scripts\gradle.ps1 runClient --offline`. O perfil habitual usa Minecraft 1.20.1, Forge 47.4.28, Java 17, Polymesh R3, Embeddium 0.3.31 e Oculus 1.8.0. A configuração padrão inclui as etapas 1 a 3, com Sophisticated Core, Sophisticated Backpacks, ModernFix e FerriteCore.

`gradle/external-mods.lock.json` lista as versões, origem, arquivos, licenças e SHA-512. Em uma cópia sem cache, execute `.\scripts\install-external-mods.ps1` antes de iniciar offline. Os arquivos externos são baixados do distribuidor oficial para `.downloads/toe-integrations` e usados como dependências de runtime do Gradle. Não são incorporados ao JAR do Tower.

| Etapa cumulativa | Mod novo | Versão para Forge 1.20.1 |
| --- | --- | --- |
| 1 | Sophisticated Core e Backpacks | 1.20.1-1.5.42.2509 e 1.20.1-3.26.22.2264 |
| 2 | ModernFix | 5.28.9+mc1.20.1 |
| 3 | FerriteCore | 6.0.1 |
| 4 | Entity Culling | 1.7.4 |
| 5 | ImmediatelyFast | 1.3.4, arquivo Forge marcado pelo projeto para Minecraft 1.20 a 1.20.4 |

Para testar uma etapa de desempenho, baixe até ela com `-Stage N` e use `runClient --offline -PtoeExternalStage=N -PtoePlacementTest -PtoePlacementShaders`. O teste usa `run-placement-qa`, cria um mundo separado e registra resultados `TOE_PLACEMENT`. Em diagnóstico, `-PtoeSkipEntityCulling` permite testar o ImmediatelyFast independentemente do Entity Culling. O cliente habitual agora usa a etapa 5, conforme a [validação de equipamento e desempenho](BACKPACK_BELT_ELYTRA_PERFORMANCE.md). A distância de renderização da instância habitual permanece 12.

## Benchmark de floresta

Comparação em GTX 1050 Ti, janela com framebuffer de 1280 × 720, distância 12, Fantasy Foundation Equilibrado e VSync desativado. Três passagens por configuração no mesmo cenário e em cópias do mesmo save. A etapa 1 é a referência para isolar a adição de ModernFix e FerriteCore na etapa 3.

| Mediana das três passagens | Etapa 1 | Etapa 3 |
| --- | ---: | ---: |
| FPS médio da passagem | 97,06 | 96,27 |
| 1% low | 77,47 | 74,22 |
| Frametime P95 | 11,48 ms | 11,90 ms |
| Frametime P99 | 12,16 ms | 12,45 ms |
| Heap Java em uso no fim da passagem | 1.298 MiB | 629 MiB |

A redução observada foi no heap Java. O teste não mediu RAM total do processo ou VRAM e não demonstrou ganho de FPS. Os logs completos estão em `.logs/external-forest-base.log` e `.logs/external-forest-candidate.log`.

## Mochila e lanterna

O inventário preserva o índice persistido 35 da mochila e os 28 slots de armazenamento. O item básico é `sophisticatedbackpacks:backpack`. A receita antiga produz a mochila funcional quando o mod está presente. O registro `towerofentropy:backpack` permite carregar itens anteriores. A primeira entrega em um personagem de classe converte as mochilas provisórias presentes no menu, copiando o NBT, e marca `backpackGrantV1` no RPG. Mochilas funcionais existentes e slots ocupados são preservados. Se a concessão não couber imediatamente, a fila persistente do kit a entrega quando houver espaço.

Personagens novos recebem a lanterna do kit já anexada à mochila inicial em condições normais de criação. No inventário arcano, clique com o botão direito no slot da mochila com uma lanterna normal no cursor para anexá-la. Clique com o cursor vazio para recuperá-la. Personagens anteriores mantêm suas lanternas, sem conversão automática do estoque. A lanterna segue o ItemStack da mochila e adota a política de morte existente.

Pressione **B** para abrir a interface original do Sophisticated Backpacks. O comando pode ser remapeado em Controles. O R3 usa o torso animado para desenhar a mochila equipada e o modelo vanilla da lanterna, com balanço de caminhada. A lanterna alimenta a iluminação visual do Fantasy Foundation com o perfil quente da lanterna vanilla. A emissão segue a mochila equipada e não altera blocos, o nível de luz no servidor ou o surgimento de inimigos.

A versão [Toni’s Immersive Lanterns Forge 1.0.5](https://modrinth.com/mod/immersive-lanterns/version/cqsBjv7t) requer TxniLib, Accessories e Sodium Dynamic Lights. O [Dynamic Lights Forge 1.0.10](https://modrinth.com/mod/sodium-dynamic-lights/version/I156ee3A) requer Sodium Options API e opera com outro backend de luz. A etapa jogável usa o emissor que o Tower já integra no shader. A troca de backend e a iluminação da lanterna com shaders desativados continuam pendentes.

## Vegetação, água e Elytra

- A geração de florestas selecionadas pela tag `reduced_tree_density` admite 65% das tentativas anteriores do recurso de árvores do Tower. O ajuste mantém o ruído de distribuição, as paletas e a passagem separada de detalhes. Vale ao gerar chunks. A variação real depende de relevo, bioma e tentativas bem-sucedidas.
- A óptica de água do Fantasy Foundation aplica 0,85 à saída da composição da água. Espuma, reflexos, absorção e transparência continuam usando seus cálculos anteriores. A leitura visual ainda depende da exposição, da iluminação e da posição da câmera.
- O R3 usa a altura de fluido medida a partir do jogador. O limiar é 0,75 bloco, com caminhada quando apoiado em água rasa e pose aquática quando o estado real de natação ou submersão se aplica. A lógica de movimento e de voo continua no Minecraft e no fluxo existente da Elytra.
- O pack [Elytra (Ender Dragon) para 1.20.1](https://modrinth.com/resourcepack/vanilla-collective-ender-dragon-elytra/version/SlqwHa8t) foi verificado e copiado sem alteração para `run/resourcepacks`. Ative em **Opções → Pacotes de recursos**. O arquivo contém a textura `assets/minecraft/textures/entity/elytra.png` e os sprites do item. O R3 chama a camada vanilla da Elytra durante a planagem, que usa a textura padrão quando a skin/capa não a substitui. Em outra cópia, baixe o pack com `install-external-mods.ps1 -Elytra`.

## Reversão

Feche o jogo antes de trocar o perfil. Use `-PtoeExternalStage=1` para voltar da etapa 3 às dependências de mochila. Para usar um mundo existente sem Sophisticated Backpacks depois da migração, restaure a cópia do mundo feita antes de abri-lo com a integração. `-PtoeExternalStage=0` não converte IDs de itens no sentido inverso. A Elytra é revertida desativando o pack. Para reverter a água, restaure o ZIP anterior em `minecraft/shaderpacks`; a cópia anterior de `minecraft/run` está em `.logs/external-integration-original-Fantasy-Foundation.zip`. A vegetação anterior exige a revisão anterior do gerador em chunks ainda não gerados.

## Validação e compatibilidade

- As etapas 1, 2 e 3 passaram a regressão em mundos descartáveis com Embeddium, Oculus e Fantasy Foundation em 1280 × 720. Foram verificadas a mochila e a lanterna do guerreiro novo, o atalho B, construção e interações em primeira e terceira pessoa e a coleta comum, de árvore e de veio.
- Entity Culling 1.12.2 falhou no ForgeGradle por causa do remapeamento de TRansition. A versão 1.7.4 inicializou, mas o primeiro teste terminou em uma falha do driver NVIDIA durante o upload OpenGL da luz equipada. O Tower passou a guardar e restaurar o buffer e os parâmetros de desempacotamento desse upload. A repetição com 1.7.4 passou os 20 checks.
- ImmediatelyFast 1.5.5 falhou ao aplicar o mixin de HUD no ambiente de desenvolvimento. A versão 1.3.4 com refmaps passou os 20 checks acumulando a etapa 4. Essa rodada abriu uma cópia de um save da revisão anterior, confirmou a concessão ao personagem existente e encontrou a lanterna antiga no inventário. As versões que falharam ficam fora do perfil de execução.
- A rodada final com a combinação padrão e o pack da Elytra selecionado passou os 22 checks. Confirmou a origem da textura e a planagem mantendo a mochila equipada. As capturas `external-qa-backpack.png`, `external-qa-worn.png` e `external-qa-elytra.png` estão em `run-placement-qa/screenshots`. O encaixe durante a planagem ainda precisa de revisão visual em movimento.
- Os testes de regras passaram, com 104 checks de rolamento, 60 de combate e 43 de movimento.

A aprovação visual em cavernas e nos diferentes estados de água, a contagem comparativa de árvores, os kits de arqueiro e mago, morte, Fast Travel, upgrades e uma medição abrangente de desempenho permanecem pendentes. As validações foram feitas em perfis isolados. Os saves e os arquivos de preferências da instância habitual foram preservados.
