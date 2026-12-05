# G004.9, G006.15–18 e M012.1–4

## Instância e controles

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. O perfil padrão usa `minecraft/run`. Use **B** para a mochila e **Y** para Curios. **Espaço** no chão continua pulando. No ar, solte a tecla e faça uma nova pressão.

| Entrada | Resultado |
| --- | --- |
| Soltar antes de 5 ticks no ar, perto de parede elegível | Agarrar ou pendurar na borda |
| Soltar antes de 5 ticks no ar, sem parede elegível | Continuar a trajetória |
| Manter pressionado por 5 ticks no ar | Tentar abrir a Elytra, com o equipamento e estado permitidos |
| Pressionar enquanto já está agarrado | Saltar da parede ou subir a borda, conforme o estado |
| Soltar após abrir as asas | Continuar planando |
| Nova pressão durante a planagem junto a uma parede válida | Passar ao Wall Cling no mesmo ponto |

O cliente usa a tecla de pulo configurada. O servidor cronometra a entrada e valida o estado, equipamento, contato e conflito com a escalada. Aterrissagem, teleporte, troca de dimensão, morte e estados incompatíveis limpam a entrada. Interface bloqueante e perda de foco enviam cancelamento na próxima amostragem do cliente. A antiga captura automática estava no tick de `WallSlide`, que também convertia colisão em voo em contato de parede. O tick agora mantém apenas os estados já iniciados. [Validação da transição manual em voo](W007_W008_MACRO_REGIONS_AND_CAVES.md)

## Mochila

A antiga meia-volta em Y deixava a face interna e o eixo vertical invertidos no attachment do torso R3, conforme a captura traseira. O ajuste usa meia-volta em Z no mesmo attachment, com a compensação de paridade em X e o recálculo das normais. O fallback vanilla usa o pivô do corpo e as rotações Y/Z e o recuo da camada Sophisticated. O modelo, o contexto WORN, as UVs, a textura, o slot persistido e a integração com Curios continuam os mesmos. A textura da Elytra de dragão é carregada pelo pack anterior.

## Combate

`LocomotionController.supportedSwordPosture` rejeitava o ataque quando `hurtTime` era positivo. `AttackMovement` também encerrava o avanço no servidor, e `ClientAttackMotion` descartava a previsão correspondente. O dano comum agora deixa a ação ofensiva continuar pelos mesmos identificadores, avanço, janela de quatro ticks e registro de alvos. Defesa, escudo, dano, morte e o vermelho de impacto continuam no fluxo anterior. Morte, perda da arma, equipamento incompatível, mudança de dimensão e rolamento mantêm suas validações.

| Configuração | Padrão | Efeito |
| --- | ---: | --- |
| `player_combat_knockback_multiplier` | 0,0 | Escala o recuo proveniente das rotas comuns de ataques de mobs e de seus projéteis |
| `normal_mob_melee_knockback_multiplier` | 0,0 | Escala o recuo comum dentro da varredura da espada contra mobs elegíveis |
| `enemy_hitstun_ticks` | 9 | Duração da interrupção no relógio do servidor |
| `elytra_activation_hold_ticks` | 5 | Limiar de pressão prolongada no ar |

O recuo recebido é filtrado no ponto em que o dano tentaria aplicar o impulso. Queda, água, explosões, colisões, forças do mundo e impulsos especiais que seguem outras rotas conservam seu comportamento. Na espada, o filtro usa o contexto do alvo atual da varredura. As rotas de armas e encantamentos fora desse contexto mantêm as regras anteriores. As distâncias configuradas da espada e a geometria da varredura permanecem intactas.

O Hitstun aceita mobs comuns, inclusive passivos, neutros e tipos adicionados por mods. A tag de datapack `towerofentropy:hitstun_resistant` começa com Dragão do End, Wither e Warden. Uma espada só aplica interrupção depois de perda efetiva de vida ou absorção. Flechas do jogador e ataques diretos elegíveis usam o evento de dano final. Cada acerto independente renova a expiração para agora mais nove ticks. A navegação para e o servidor suspende o passo de AI, zera a intenção de movimento e bloqueia o impacto direto ainda pendente. Gravidade, colisão, efeitos e projéteis já disparados seguem ativos. Alvos e memória permanecem e o passo de AI volta ao expirar. Creepers comuns reduzem o pavio durante a interrupção. A ignição manual mantém sua regra.

## Validação

Passaram 104 casos de rolamento, 60 de combate e 43 de movimento, além de 41 verificações no cliente Forge em save descartável. O cliente usou Fantasy Foundation em janela com framebuffer de 1280 × 720.

- O impacto comum fora de ataque baixou a vida de 20 para 18,52 com a velocidade registrada igual antes e depois.
- Quatro leves consecutivos e um pesado receberam dano em andamento sem knockback. As cinco janelas de impacto foram registradas, e a sequência atingiu mobs na arena. O teste retirou a invulnerabilidade entre injeções de dano para exercitar impactos próximos. Essa retirada existe apenas na fixture.
- A fixture confirmou Hitstun no mob comum, bloqueio do ataque direto ainda pendente, expiração com alvo preservado e imunidade do Warden. A validação de IA por espécie, flechas e renovação independente segue pendente.
- O contato com parede sem nova pressão manteve a queda. O toque curto agarrou perto da parede e manteve a Elytra fechada longe dela. Manter a pressão abriu as asas, com a textura do pack de dragão.
- Colocação em primeira e terceira pessoa, coleta de pedra, Tree Capitator, Vein Mining, portas, baú, inventário, mochila e iluminação do cinto também passaram.

O log completo está em `.logs/m012-delivery-qa.log`. [Mochila traseira com armadura](../run-placement-qa/screenshots/external-qa-worn.png) · [Elytra e mochila durante planagem](../run-placement-qa/screenshots/external-qa-elytra.png) · [Clipe de combate](../run-placement-qa/screenshots/m012-combat.gif)

O comando habitual sem flags abriu o menu de `minecraft/run` offline. O hash de `options.txt` foi conferido e os saves originais permaneceram fechados. Log em `.logs/m012-normal.log`.

Ainda faltam benchmarks comparáveis com 1, 10 e 50 mobs e medições dedicadas do custo de Hitstun. As capturas publicadas cobrem a vista traseira e a planagem. Vistas laterais e a matriz visual de todas as animações seguem para validação manual.

## Reversão

- Reversão parcial de combate pelo `serverconfig/towerofentropy-combat-server.toml` do mundo. Ajuste a duração para `0` para desativar Hitstun, o multiplicador do jogador para `1.0` e o da varredura para `0.25` para voltar às intensidades comuns anteriores. O controle de duração aérea está em `serverconfig/towerofentropy-wall-server.toml`.
- Para restaurar os controles automáticos ou as regras anteriores da ação ofensiva, volte à revisão anterior dos arquivos de entrada e combate indicados no diff. Cliente e servidor precisam da mesma versão do protocolo `visual_actions`.
- Para restaurar a orientação anterior, reverta as transformações de mochila em `PlayerRendererR3.java`. Esta alteração não exige conversão de itens ou de saves.
