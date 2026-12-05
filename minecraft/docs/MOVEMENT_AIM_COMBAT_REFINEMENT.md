# Movimento, ferramentas, mira e combate

## Movimento e animação

- Entrar na água durante o voo encerra o estado `FallFlying` antes da movimentação terrestre ou aquática no tick. A água também bloqueia a consulta de asas e a propulsão de foguetes anexados. `GlideInput` limpa os toques acumulados dentro da água. O R3 reutiliza `swim` e `swim_idle`.
- Escadas e vinhas integram a animação R3 através de `onClimbable()`. A auditoria encontrou `ClimbUp_1m` no catálogo da biblioteca. A escalada contínua usa braços e pernas alternados, fase proporcional ao deslocamento vertical, fase invertida na descida e interpolação de entrada e saída. Wall cling e mantle conservam a precedência. A física de escalada usa as regras do jogo.
- A etapa anterior usava `chop` para picareta e machado e o swing nativo para pá e enxada. O relógio de `chop` avançava em tempo real a partir do relógio global. A seleção do clipe dependia da atividade de mineração, que pode cessar entre blocos e fazer a pose entrar no meio do ciclo. Os novos movimentos têm fase própria, independente da velocidade de mineração. A picareta sobe acima do ombro, o machado usa uma varredura lateral e pá e enxada compartilham uma ação dirigida ao solo. A cadência padrão é cerca de 0,68 s por ciclo para picareta, pá e enxada e 0,74 s para machado. As poses de ferramentas e escalada foram criadas proceduralmente no rig existente.

## Mira, combate e equipamento

- A mira em terceira pessoa parte do centro da câmera após a preparação da perspectiva. A seleção verifica a distância a partir dos olhos e obstruções entre o jogador e o ponto visível. Mineração, destaque do bloco e seleção automática da ferramenta usam o mesmo resultado. Na primeira pessoa, a seleção de bloco continua no caminho nativo.
- O ataque de espada recebe a entidade sob a mira em terceira pessoa e valida o alvo no servidor no momento do impacto. Um alvo inválido resulta em golpe sem acerto. A direção do avanço usa o alvo indicado e validado, quando disponível. A câmera conserva a orientação manual.
- O arco em terceira pessoa envia uma intenção no momento da soltura. O servidor confere que o jogador estava usando um arco, limita a distância e o ângulo e consome a intenção no próximo disparo. A flecha sai do jogador e mantém velocidade, dispersão e colisões nativas.
- O sprint segue o keybinding nativo. Com a arma sacada, a borda do keybinding de salto solicita o rolamento no solo. Água e escalada preservam o uso contextual de pulo. Tab controla a arma dedicada do índice persistido 5. O protocolo de ações é 17.
- A área de seleção de hostis usa multiplicadores iniciais 1,15 na largura e profundidade e 1,05 na altura. A caixa de colisão permanece a mesma. O impulso emitido pelo impacto customizado da espada é multiplicado por 0,25 antes da resistência do alvo. Essa rota usa o dano de espada configurado e o desgaste do item real. Encantamentos de knockback em outros ataques seguem a rota nativa.
- O flash vermelho dos hostis usa o intervalo sincronizado de dano dos três primeiros ticks. O avanço das espadas usa o multiplicador padrão 1,20 com teto de 0,90 bloco e as restrições existentes de colisão. A espada guardada foi baixada junto à cintura, com afastamento adicional para peitoral e calças. Saque e guarda interpolam entre essa posição e o antebraço.

## Instância e reversão

Execute `.\scripts\gradle.ps1 runClient` em `minecraft`. O cliente usa `minecraft/run`. Para testes manuais, comece em um mundo descartável. Mantenha dois blocos adjacentes à frente para distinguir o bloco sob o retículo do bloco alinhado aos olhos. Compare a identidade e o desgaste de cada slot antes e depois da ação. Teste a espada sem armadura, com peitoral, com calças e com Elytra.

Para reverter, restaure os arquivos desta etapa e recompile a revisão anterior com a mesma versão de cliente e servidor. Os índices persistidos permanecem os mesmos. Os parâmetros novos pertencem a `serverconfig/towerofentropy-combat-server.toml` e podem ser retirados ao voltar a uma revisão anterior.

## Validação técnica

Os scripts existentes passaram em 60 verificações de combate, 104 de rolamento e 43 de locomoção. O Gradle recompilou o mod e abriu o cliente habitual com Polymesh R3 e Fantasy Foundation. O alvo `test` reportou `NO-SOURCE`.

| Cenário | Resultado no mundo descartável |
| --- | --- |
| Mira traseira e mineração | Dos dois blocos adjacentes, apenas o que estava sob o retículo quebrou. A picareta perdeu um ponto no slot dedicado. |
| Machado, pá e enxada | O machado cortou o tronco, a pá removeu terra e a enxada preparou o solo. O servidor confirmou um ponto de desgaste em cada ferramenta dedicada. |
| Espada e mira | Um pedido aceito, um impacto e um acerto no inimigo sob o retículo. Desgaste da espada de 7 para 8 unidades. |
| Arco e mira | O arco acertou o zumbi lateral a 3,8 blocos no eixo à frente, além do alcance padrão de ataque corpo a corpo. |
| Obstrução | Os dois blocos permaneceram quando o ponto sob o retículo estava bloqueado pela perspectiva do jogador. |
| Rolamento terrestre | O log registrou uma partida e uma conclusão ao manter a tecla de pulo pressionada, nos testes com espada e com arco sacados. O rolamento com arco percorreu 2,50 blocos na plataforma livre. |
| Água | Uma captura mostra a Elytra aberta antes do mergulho. O servidor confirmou `FallFlying:0b` dentro da água e 16 foguetes preservados após dois toques e tentativa de propulsão submersa. |
| Escada e vinha | Capturas do cliente mostram as duas superfícies usando o rig equipado. A validação da qualidade do ciclo em subida e descida fica para teste manual. |

### Amostra de desempenho

GTX 1050 Ti, janela com framebuffer 1280 × 720, personagem parado no cenário de QA e Fantasy Foundation ativo. Foram três passagens com HUD arcana, cada uma com dois segundos de aquecimento e cinco segundos de medição.

| Métrica | Faixa das três passagens |
| --- | --- |
| FPS médio | 113,57–117,75 |
| 1% low | 71,01–84,93 FPS |
| Frametime médio | 8,492–8,805 ms |
| P95 | 10,201–11,609 ms |
| P99 | 11,117–13,418 ms |
| Heap Java ocupado ao fim da coleta | 1.144–1.813 MiB |
| Quadros de pelo menos 33,33 ms | 0 por passagem |

A amostra caracteriza somente o cenário parado nesta versão. A comparação com a revisão anterior, VRAM por processo e as medições durante mineração, corte, escavação, combate com um ou vários inimigos, rolamento, escalada, planagem e natação seguem pendentes.

O teste de sprint pela tecla física configurada ficou inconclusivo na automação da janela. A comparação visual das cadências, a medição isolada de knockback e avanço, o flash de acerto em diferentes inimigos e os cenários completos de perspectiva frontal, morte e viagem rápida também requerem validação manual.

As capturas e os logs ficam em `.logs/aim-combat`. A cópia de QA fica fora de `run/saves`. Os hashes de `New World/level.dat`, `options.txt` e `oculus.properties` coincidiram antes e depois dos testes, conforme `preservation.csv`. A aprovação visual e funcional é manual.

### Arquivos desta etapa

- Entrada e movimento em `CombatJump` (substitui `CombatSprint`), `ClientRollMotion`, `DirectionalSprint`, `GlideInput`, `AerialExploration` e nos coremods `directional_sprint.js` e `arcane_inventory.js`.
- Pose e renderização em `R3ActionPose`, `VisualContext`, `PlayerRendererR3` e `HostileDamageOverlay`.
- Mira e rede em `CameraAim`, `BowAim`, `ActionNetwork` e no coremod `shoulder_camera.js`.
- Regras de combate em `ClientWeaponState`, `CombatController`, `SwordTargeting`, `AttackMovement`, `CombatConfig` e `RollController`.
