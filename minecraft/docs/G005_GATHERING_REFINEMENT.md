# Refinamentos de coleta, rolamento e indicadores

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. A implementação entra pelo código normal de `minecraft/run`. Use um mundo descartável para a avaliação. Equipe as ferramentas nos slots dedicados e embainhe a arma para coletar. Segure o ataque para repetir a ação e pressione Tab para cancelar. Em combate, use Ctrl com uma direção para rolar.

## Coleta

A revisão anterior configurava sete candidatos para diamante. Madeira, pedra, ferro, ouro e netherita usavam limites diferentes. Agora picareta, machado, pá e enxada usam sete candidatos em todos os materiais, seguindo a ordem do diamante no plano da face atingida. A velocidade nativa da ferramenta, requisitos de coleta, resistência, efeitos e encantamentos continuam participando do cálculo.

A inspeção encontrou dois fatores para investigar. O ciclo aplicava 65% do progresso nativo calculado para sua duração, o que podia pedir outro golpe contra blocos comuns. A liberação podia chegar ao cliente antes da atualização de mundo, o que permitia mirar novamente no bloco já quebrado. O novo padrão aplica o progresso integral do ciclo, mostra rachaduras no alvo se restar trabalho e envia as atualizações ao coletor antes da confirmação. A coleta reavalia a mira na sequência e aplica o trabalho no tick de conclusão lógica. A picareta mantém `UAL_heavy` e 29 ticks de duração padrão.

- **Árvores.** A busca usa troncos compatíveis pela tag da espécie, com suporte a diagonais entre alturas e raízes de mangue. Para reconhecer a estrutura, procura uma base coerente no solo e parte da copa com folhas não persistentes ligadas ao tronco. Isso inclui mudas crescidas e paletas do Tower que usam troncos e copas vanilla. O reconhecimento é heurístico. Uma construção integrada a uma árvore pode compartilhar essas características, e árvores incomuns ou muito próximas podem cair no modo comum. O modo árvore remove troncos e raízes reconhecidos e deixa folhas e vinhas seguirem o comportamento do mundo.
- **Veios.** A busca segue as seis faces. Tags Forge `ores/<família>` agrupam as variantes de carvão, ferro, cobre, ouro, redstone, lápis-lazúli, diamante, esmeralda e quartzo quando os blocos as declaram. Ouro do Nether usa a família declarada pelo seu bloco. Detritos ancestrais ou minérios na tag geral sem família formam grupos do mesmo bloco. Datapacks podem declarar famílias próprias em `data/<namespace>/tags/blocks/ore_families/<família>.json`, com prioridade sobre a classificação Forge.
- **Limites.** A busca usa chunks carregados, com 256 blocos por árvore e raio de 12 horizontal e 48 vertical. Veios usam 128 blocos. Árvore incerta volta à coleta comum. Veio acima do limite ou com fronteira desconhecida fica restrito ao alvo inicial. O servidor valida alcance e visibilidade no alvo inicial, revalida a estrutura no final e passa cada quebra especial pelas permissões e pelo modo de jogo vanilla. Fortune, Silk Touch e desgaste saem desse caminho por bloco. Uma ferramenta que quebra ou uma quebra recusada interrompe o lote.

As opções de mundo estão em `serverconfig/towerofentropy-rpg-server.toml`. A seção `gathering` contém `cycleWorkPerTick` (1,0), `treeLogLimit`, `treeHorizontalRadius`, `treeVerticalRadius` e `veinBlockLimit`. O antigo `toolArea` foi substituído pelo limite comum. Para diagnóstico, use `.\scripts\gradle.ps1 runClient --offline -PtoeGatheringTrace` e consulte `run/logs/latest.log`. As linhas `Gather client` e `Gather server` registram etapas em ticks e milissegundos monotônicos. Entre processos distintos, compare intervalos locais.

## Machado, rolamento e indicadores

No corte lateral, o machado usa o encaixe neutro da mão direita no antebraço animado e o display do item. O encaixe anterior aplicava meia-volta adicional depois do posicionamento do item, o que deslocava a empunhadura em relação ao ponto de apoio. O clipe lateral continua sendo `UAL_sword`, com ciclo padrão de 17 ticks.

As medições anteriores documentadas em [M002.1](M002_1_ROLL_ARCHITECTURE.md) registraram 2,50 blocos em chão livre. O multiplicador `rollDistanceMultiplier` tem padrão 1,50 e produz um alvo de 3,75 blocos em 14 ticks. O servidor envia a distância aprovada ao cliente e mantém os limites de colisão, a animação, a janela de invulnerabilidade e o cooldown existentes.

Nome, nível, altura, espessura e escala de largura dos indicadores crescem 25%. Criaturas pequenas têm largura mínima maior. O alcance padrão configurável é 40 blocos em `config/towerofentropy-hud-client.toml`, com oclusão e texto sem sombra. A configuração local de `minecraft/run` passou de 32 para 40.

## Estado da entrega e reversão

A implementação aguarda avaliação manual. A rodada foi feita sem iniciar o cliente, compilar ou executar testes. O atraso observado, a nova distância efetiva, o encaixe em movimento, a legibilidade em abelhas e o impacto no desempenho ainda precisam de medição.

Para voltar à revisão anterior, inicie uma cópia do código anterior e ajuste `mobHealthBarRange` para o valor anterior, caso tenha atualizado a configuração local. Use a cópia do save feita antes da avaliação se quiser recuperar blocos já coletados.
