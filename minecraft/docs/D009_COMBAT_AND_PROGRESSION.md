# D009 — Combate e progressão

Execute `.\scripts\gradle.ps1 runClient --offline` a partir de `minecraft`. A instância habitual é `minecraft/run`. O QA usa `minecraft/run-placement-qa` e mundos descartáveis.

## Combate

- A varredura da espada já intersectava a caixa real do alvo, mas a lâmina era amostrada numa altura rígida. Cada amostra aceita até 1,05 bloco de ajuste vertical e mantém o limite horizontal e o raio de visibilidade do servidor.
- O combo em jogo alterna os clips `sword` e `sword_b`, com janelas de impacto existentes. O ataque pesado volta como animação das ferramentas. O servidor rejeita pedidos de ataque pesado e o botão direito volta às interações normais.
- O rolamento usa Alt esquerdo e cancela a preparação de golpes e projéteis. Um projétil já emitido continua em voo. O custo é debitado no lançamento. Distância de 5,625 blocos e invulnerabilidade de 14 ticks permanecem as da D008. A migração da opção reconhece Ctrl esquerdo e V, que era o padrão no código da D008. Associações com modificadores e outras teclas ficam como estavam.
- Com a arma desembainhada pela tecla configurada no Tower, o Arqueiro dispara pelo botão de ataque. A preparação leva cinco ticks e o ciclo nove. O custo inicial é 10 de estamina por flecha virtual. A velocidade inicial passa de 3,0, na carga completa da D008, para 4,2. A gravidade efetiva no ar cai de 0,05 para 0,005 por tick. A pista plana mediu 24,23 → 97,08 blocos até o primeiro contato, com mira horizontal e altura inicial de 1,52 bloco. Ângulo, água e terreno afetam o alcance em jogo.
- O Mago recebe o Grimório de Fogo no slot de arma de índice 5. O ataque usa uma adaptação do clip `punch_jab`, lança no sexto tick e encerra o ciclo no décimo segundo. A carga usa 10 de mana. O projétil usa a aparência da carga de fogo e causa um único impacto com base 6 e bônus de INT, sem explosão ou fogo nos blocos. A migração grava a concessão e conserva o livro antigo.
- A regeneração padrão de estamina e mana é 5 por segundo. As cadências máximas teóricas gastam 22,2 de estamina ou 16,7 de mana por segundo, com a regeneração efetiva limitada à metade do consumo da respectiva cadência. Fúria continua restrita a ações válidas.

## Atributos

No nível `L`, o atributo principal recebe `L−1` e os dois secundários recebem `floor((L−1)/3)`, somados aos valores iniciais de cada classe. O atributo principal é STR no Guerreiro, DEX no Arqueiro e INT no Mago. A migração calcula o excesso dos três valores legados sobre as bases de configuração e o devolve aos pontos livres uma vez. O código preserva o nível, o XP, a classe e os índices dos equipamentos.

| Atributo | Efeito por ponto padrão | Limite de pontos |
| --- | --- | ---: |
| Vigor | 2 de vida máxima | 100 |
| Poder | 1% de dano | 100 |
| Vitalidade | 0,5 ponto percentual de mitigação | 60 |
| Precisão | 0,5 ponto percentual de chance crítica | 60 |
| Ferocidade | 2 pontos percentuais no multiplicador crítico | 50 |
| Agilidade | 0,3% de velocidade terrestre | 50 |
| Capacidade | 2 de recurso máximo | 100 |
| Recuperação | 1% de regeneração ou de geração de fúria | 50 |

O crítico é sorteado no servidor com 5–35% de chance e multiplicador de 1,5–2,5. O HUD mostra o dano pós-defesas em âmbar quando crítico. A tela Atributos é acessível pelo painel Character e o servidor valida os limites ao investir. A notificação de subida de nível exibe o nível RPG e os pontos concedidos. O subtítulo de região usa a média esperada da faixa territorial, o bônus subterrâneo ou o nível central da instância com sua dificuldade.

## Coleta e criaturas

Cada conclusão pode destruir o bloco-alvo. O progresso de blocos resistentes continua acumulando entre ciclos e a destruição, loot e durabilidade passam por `ServerPlayerGameMode.destroyBlock`. A animação pesada é reutilizada e os sistemas conectados ficam fora do fluxo ativo.

O sorteio 50/50 vale para esqueletos comuns gerados naturalmente no Overworld e em instâncias temporárias. A arma fica no equipamento salvo e o próprio esqueleto alterna o objetivo de IA conforme a arma. Nas dungeons, os tamanhos de grupos naturais dobraram com limite de 8. A reposição de superfície passa de 40 para 20 ticks e o teto de superfície passa de 4 para 8. A reposição próxima de jogadores em cavernas procura chão livre ou uma coluna submersa e usa as regras de posição e iluminação do tipo de criatura. A população observada depende dos caps, das condições ambientais e da distribuição natural.

## Verificações

- Os testes locais passaram em 60 verificações de combate, 109 de rolamento e 43 de movimento.
- A bancada final passou em 31 verificações server-side e confirmou o acesso à tela de atributos pelo inventário. A amostra final contou 66 arqueiros e 62 espadachins entre 128 esqueletos. Os testes incluíram golpe um bloco acima, sequência de dois ataques, ataque pesado rejeitado, cancelamento pelo rolamento, acertos de arco e bola de fogo, bloqueio sem mana, concessão única de grimório e uma quebra com um ponto de durabilidade.
- A suíte de dungeons passou em 178 verificações. O framebuffer em janela foi 1280×720, com GTX 1050 Ti e Fantasy Foundation. O p95 foi de 18,98–21,54 ms e o p99 de 23,51–47,42 ms, contra 18,96–20,75 ms e 20,83–55,07 ms na D008.
- Os logs de combate registraram MSPT médio de 11,18 ms em 2.177 ticks no QA D009, contra 12,64 ms em 2.179 ticks no D008. São janelas de perfil do servidor integrado e incluem geração de terreno. RAM, heap e VRAM não foram medidos em cenários equivalentes.
- Na amostra de entrada dos 15 temas, a superfície passou de 49 para 117 criaturas naturais e as áreas cobertas de 324 para 331, somando 373 → 448. As seeds diferem entre as duas execuções. No Pântano, 8 → 38 no total. No Afogado, 101 → 97, com as criaturas medidas em áreas cobertas ou submersas. A meta de dobrar o total observado ainda não foi confirmada. A reposição guiada pela exploração de cavernas foi acrescentada após essa medição.
- Uma cópia descartável de um save anterior preservou classe de Guerreiro, nível 1, 20 XP e STR/DEX/INT 9/4/2. A tela Atributos abriu pelo controle no inventário durante o QA.
- O rolamento interrompeu uma conjuração antes da emissão sem debitar mana. A arma e os arquivos das animações desativadas continuam disponíveis como recursos.

As capturas do inventário, Atributos e aviso de evolução estão em `run-placement-qa/screenshots/d009-character.png`, `d009-attributes.png` e `d009-rpg.png`.

A instância habitual chegou ao menu em 28,9 s com Fantasy Foundation e Presence Footsteps. A comparação do `options.txt` confirmou uma única alteração, a associação do rolamento de V para Alt esquerdo. Ctrl esquerdo continuou no agachamento. Os valores do Oculus permaneceram iguais e o launcher regravou o comentário de data.

Os pontos de entrada alterados estão em `combat/CombatController.java`, `SwordSweep.java`, `RollController.java`, `rpg/RpgBow.java`, `RpgData.java`, `RpgEvents.java`, `Gathering.java`, `RpgMobs.java` e `dimensions/DungeonSurfaceSpawns.java`, além dos perfis de spawn, do grimório e das telas em `client/ui`. Durante a edição, o arquivo do controlador de combate precisou ser recuperado a partir da classe compilada da revisão anterior. O QA final revalidou suas ações ativas.

## Validação pendente

A densidade total e a reposição prolongada ainda precisam de uma comparação com seeds iguais, incluindo exploração de cavernas e zonas aquáticas. A matriz de terreno para a espada, os oito atributos em todos os limites, a taxa real de críticos e as quatro ferramentas com encantamentos ainda têm cobertura parcial. O uso em jogo fora da bancada e as animações aguardam aprovação manual.

## Comandos

Com permissão de operador, use `/toe rpg class mage` em personagem sem classe, `/toe rpg level 15`, `/toe rpg points 50`, `/toe rpg xp 100` e `/toe rpg resource refill`. O comando de nível serve à bancada e zera o XP da faixa atual. `/toe mob inspect` permanece disponível para inspeção de criaturas.

## Reversão

Para reverter após uma gravação, use a revisão D008 junto de uma cópia do mundo anterior ao D009. Dados das builds, armas de esqueletos e o grimório podem ter sido gravados pelo D009. A tecla pode ser remapeada em Controles. Cliente e servidor devem usar o mesmo protocolo RPG.
