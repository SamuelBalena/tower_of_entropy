# Core RPG, coleta por ação e combate

## Instância jogável

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. O cliente carrega os sistemas direto do projeto, com `minecraft/run` como diretório de jogo. Ao entrar em um mundo sem classe registrada, escolha uma classe e confirme. A escolha fica associada ao personagem naquele save. Para comparar as três classes, use três mundos descartáveis ou cópias separadas.

Equipe ferramentas nos slots dedicados, embainhe a arma e clique em um bloco ao alcance. Soltar o botão permite que o ciclo em andamento termine. Segurá-lo permite iniciar outro ciclo. Tab cancela o ciclo antes de processar a entrada em combate. O comando de agachar aciona o rolamento em combate, e o comando de pular volta a saltar. O arco dedicado precisa estar sacado para disparar.

Para voltar à versão anterior, feche o cliente e use uma cópia do código anterior com o backup do mundo correspondente. A reversão de código não desfaz blocos coletados, kits já entregues ou a recuperação de Elytras gravada no save.

## Coleta e animações

- `Gathering` mantém um ciclo por jogador com dimensão, bloco, face, ferramenta e posição travados. O servidor verifica alcance, visibilidade, borda, permissão, modo de jogo, apoio e validade da ferramenta. A quebra nativa é interceptada enquanto a ferramenta dedicada assume a ação.
- O ciclo da picareta dura 29 ticks e usa `UAL_heavy`. O machado usa `UAL_sword` em 17 ticks com contribuição do quadril, tronco e pernas. Pá e enxada usam poses procedurais de 17 ticks. As poses não aplicam deslocamento físico.
- A coleta comum usa até sete candidatos de qualquer material de ferramenta, com o plano de 3 × 3 e a ordem antes usados pelo diamante. A face e o alcance limitam quantos candidatos podem ser processados. Árvores reconhecidas e veios seguem regras próprias de conectividade. Veja [Refinamentos de coleta, rolamento e indicadores](G005_GATHERING_REFINEMENT.md).
- A resistência usa o progresso nativo da ferramenta e do bloco. O progresso entra no fim do ciclo. A memória temporária é limitada a 128 blocos por jogador, com expiração após 600 ticks. O servidor delega a quebra efetiva, os drops, encantamentos e o desgaste ao caminho nativo do Minecraft.
- As entradas de direção, salto, agachamento e sprint são bloqueadas enquanto o ciclo está ativo. O corpo permanece orientado para o bloco e o jogador mantém o controle da câmera. Dano, morte, Tab, perda do apoio, deslocamento excessivo, fast travel, troca de dimensão e invalidação do bloco ou da ferramenta interrompem o ciclo sem computar o impacto.

## RPG e persistência

| Classe | STR | DEX | INT | Recurso e defesa | Kit específico |
| --- | ---: | ---: | ---: | --- | --- |
| Guerreiro | 9 | 4 | 2 | Fúria e armadura | Espada de pedra e túnica de couro |
| Arqueiro | 2 | 9 | 4 | Estamina e evasão | Arco e botas de couro |
| Mago | 2 | 4 | 9 | Mana e escudo arcano | Livro e gorro de couro |

Todos recebem cinco bifes assados e uma lanterna. A concessão inicial preexistente da Elytra continua independente. O kit tenta ocupar arma e armadura quando vagas. Sobras entram no armazenamento do inventário e, quando falta espaço, ficam em uma fila persistente. Os índices nativos de arma e ferramentas permanecem 5 a 9. O armazenamento continua com 28 slots, sendo três nos índices de menu 46 a 48. As asas continuam no índice de menu 49.

Os dados do personagem são persistidos em `ForgeData.TowerOfEntropyRpg`. O servidor valida a seleção e a distribuição de pontos. XP de RPG é independente do vanilla. O avanço usa `100 + 30*n + floor(n²/2)`, com `n = nível - 1`, três pontos livres por nível ganho e teto inicial 150. A morte retira 10% arredondados para cima do XP necessário ao próximo nível, sem reduzir o nível. O desgaste existente continua valendo para os equipamentos elegíveis. A Elytra fica isenta e o dano acumulado é zerado pelo caminho de leitura e gravação.

STR adiciona 2% ao dano corpo a corpo por ponto. DEX adiciona 2% ao arco por ponto, registrado no projétil no momento do disparo. O Arqueiro usa flechas comuns virtuais, não recolhíveis, com 5 de Estamina por flecha criada. Estamina e Mana recuperam 5/s. O Guerreiro ganha 10 de Fúria por dano corpo a corpo válido. O Guerreiro ganha 0,5 de Armor por STR, somada ao equipamento físico. O Arqueiro ganha 0,3% de evasão por DEX, até 35%. O Mago ganha 1 de escudo máximo por INT, começa com ele cheio e regenera 20% do máximo por segundo após cinco segundos. A Mana fica disponível para as futuras armas mágicas.

O personagem aparece na coluna existente do inventário. A HUD usa uma barra para o recurso da classe, e o Mago tem um indicador claro do escudo na barra de vida. A mira identifica o mob elegível com nível e vida em até 16 blocos e requer linha de visão.

## Território e parâmetros

O Overworld guarda a âncora X/Z em `data/tower_rpg_anchor.dat`. Mobs elegíveis recebem `ForgeData.TowerMobLevel` e modificadores persistentes, sem varrer chunks descarregados. Começam em níveis 1–5, avançam cinco níveis por faixa de 500 blocos e recebem até cinco níveis extras no subterrâneo se estiverem fora da visão do céu e pelo menos oito blocos abaixo de `WORLD_SURFACE`. Vida e ataque crescem 4,5% e 3,5% por nível acima de 1. Armor adicional é 0,15 por nível acima de 1, até 20. Nether e End usam atributos vanilla para as entidades nascidas nessas dimensões. Abates elegíveis rendem `12 + 4 × nível`, com um quarto para passivos.

Os valores de classe, curva de XP, defesa, penalidades, território, área, duração e resistência da coleta ficam em `<save>/serverconfig/towerofentropy-rpg-server.toml`. O avanço de espada usa o valor já configurado vezes 1,35 por padrão, com teto de 1,215 bloco e a validação de colisão existente. O multiplicador é `attackMovement.rpgAdvanceMultiplier` no arquivo `towerofentropy-combat-server.toml`. Foi removido o modificador negativo de velocidade de combate.

## Evidências e aprovação

- Java e cliente Forge testados com Fantasy Foundation e Polymesh R3 carregados. As suítes independentes passaram 60 verificações de combate, 104 de roll e 43 de movimento.
- Na cópia de QA, um clique de 120 ms removeu a pedra após o ciclo e aumentou o dano da picareta em 1. O bloco no slot selecionado permaneceu com 16 unidades.
- A gravação `mining-cycle.gif` registra a coleta com netherita. A ferramenta acumulou nove pontos de desgaste, os oito vizinhos foram conferidos e o bloco central recolocado permaneceu inteiro com o cancelamento por Tab.
- A cópia manteve a Elytra equipada ao selecionar Arqueiro. Um disparo com arco no slot dedicado preservou 16 flechas físicas, criou uma flecha não recolhível, registrou multiplicador de dano 1,18 e consumiu um ponto de durabilidade do arco.
- Um abate creditado ao jogador concedeu 32 XP. Após a morte o personagem permaneceu no nível 1, com 22 XP e 100 de Estamina.
- O Mago iniciou com escudo 9 e Mana 100. Um golpe de 5 reduziu o escudo a 4. O seguinte, de 7, zerou o escudo e deixou 17 de vida. O escudo voltou a 9. Uma Elytra de teste com dano 431 voltou a 0 e preservou `RepairCost:3`.
- Um abate controlado deixou o Mago no nível 2 com 12 XP excedentes e três pontos livres. O botão de INT elevou o atributo a 10 e deixou dois pontos livres.
- A cópia do Mago reabriu no cliente após nova compilação com a classe, nível 2, INT 10, dois pontos livres e 12 XP persistidos. O SHA256 de `New World/level.dat` e de `options.txt` conferiu antes e depois, e os valores das preferências do Oculus foram preservados.
- Em um mundo novo criado pelo fluxo padrão, o Guerreiro recebeu espada de pedra e túnica equipadas, cinco bifes, lanterna e a Elytra inicial. O valor interno de armadura foi 7,5. Um golpe válido elevou a Fúria de 0 a 10.
- Em repouso, três passagens alternadas, com framebuffer de 1280 × 720 e GUI de 427 × 240, produziram 95,49–97,50 FPS no modo de comparação vanilla e 95,33–97,54 FPS com HUD arcana. P95 variou de 11,73 a 11,86 ms no primeiro modo e de 11,73 a 11,93 ms no segundo, com zero stutters registrados nas seis passagens. O comparativo troca a HUD, mantendo o mesmo código de jogo.
- Com o inventário aberto, o mesmo comparativo da HUD registrou 91,51–112,80 FPS no modo vanilla e 112,97–115,97 FPS no modo arcano. Os P95 foram 10,66–17,48 ms e 9,89–10,56 ms. Os 1% lows foram 43,48–73,61 FPS e 68,08–81,66 FPS. As seis passagens registraram zero stutters. A primeira passagem teve os maiores frametimes, portanto a diferença não serve como estimativa de ganho de desempenho.
- O cliente registrou o aviso já observado de timeout do registro de poses CPM. O Polymesh R3 carregou. A equivalência visual de todas as ferramentas, a reprodução em multiplayer remoto e a medição do avanço por clipe ainda precisam de homologação.
- As capturas, o GIF e os logs estão em `minecraft/.logs/core-rpg`. Gravações das demais ferramentas, testes de todos os tiers com encantamentos, carga territorial e benchmarks nos cenários de combate e coleta ainda estão pendentes. Aprovação manual do desenvolvedor pendente.
