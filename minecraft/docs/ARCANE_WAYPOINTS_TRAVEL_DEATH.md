# Refinamento arcano, waypoints, viagem rápida e morte

O refinamento usa as referências já aprovadas no repositório. O atlas ganhou peso com expansão de um pixel de cobertura na rasterização. Os textos desenhados pela interface arcana usam renderização sem sombra. Os valores de vida do painel usam arredondamento de apresentação e exibem pelo menos 1 enquanto a vida real é positiva. A rosa dos ventos e a bússola mantêm o norte em −Z e o leste em +X. Em ambos os mapas o jogador usa um triângulo vermelho.

O World Map dedica o interior da moldura ao terreno. Mantém a escala, o zoom pela roda, o arraste, a recentralização por R e o fechamento por M ou Esc. A cartografia continua amostrando os blocos reais de superfície. Caminhos de terra e alguns materiais de construção receberam cores próprias.

## Waypoints e viagem

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient` e abra o mapa com **M**. Clique com o botão direito numa área visitada ou pressione **W** para marcar a posição atual. Escolha nome e cor. Clique no círculo para ver coordenadas, distância e ações. Use **Viajar** ou **Excluir** e confirme na janela temporária. Pontos próximos aparecem em ordem de distância e a ação **Outro** percorre os pontos sobrepostos.

O servidor persiste UUID, nome, RGB, coordenadas e dimensão em `ForgeData.TowerOfEntropyWaypoints` no próprio jogador. Isso vincula os dados ao proprietário e ao save. O limite inicial é 256 pontos em `serverconfig/towerofentropy-waypoints-server.toml`. A descoberta server-side registra chunks carregados efetivamente atravessados, inclusive em voo, com teto de 32.768 por dimensão. O cache cartográfico anterior permanece visível. Para habilitar um ponto em uma região antiga, visite seu chunk nesta revisão.

Cada mapa reutiliza sua seleção de pontos visíveis até mudarem seus limites inteiros ou chegar uma nova lista do servidor. Fora da área visível os pontos não geram chamadas de desenho.

Viajar é gratuito e restrito à dimensão atual. A solicitação usa o UUID do ponto. O servidor verifica a descoberta, o estado do jogador, o limite do mundo e a existência de um pouso seguro. Em destino descarregado, verifica um chunk completo no armazenamento, carrega-o com ticket temporário e aguarda com limite de tempo. A busca de pouso tem raio de quatro blocos dentro desse chunk. Ela considera colisão, piso, altura, fluidos e perigos imediatos. Uma viagem válida encerra planagem, montaria e movimentos temporários e zera a velocidade e a distância de queda.

## Morte e Elytra

`serverconfig/towerofentropy-death-server.toml` define `keepInventoryByDefault = true` e `deathDurabilityPenalty = 0.10`. Ao iniciar o servidor, a política ativa o KeepInventory. O clone de respawn preserva itens e XP e aplica o desgaste uma vez aos equipamentos dedicados e ao item ativo. A penalidade usa a durabilidade máxima, arredonda para inteiro e conserva no mínimo um ponto restante. Itens guardados e itens indestrutíveis ficam isentos. Os encantamentos permanecem nos itens.

A concessão inicial existente continua usando o indicador persistente de Elytra. Um personagem registrado conserva seu estado. A revisão anterior já validou a concessão a um personagem novo e a planagem com peitoral equipado.

## Reversão

Para mudar a política de morte, ajuste o TOML do mundo com o cliente fechado. Se desativar a aplicação padrão, a gamerule persistida no save será a regra efetiva e pode ser ajustada explicitamente pelo administrador. Antes de voltar à revisão anterior, guarde uma cópia do save para preservar seus dados de waypoint. As versões cliente e servidor precisam compartilhar o canal de rede de waypoints.

## Evidências

- [Mapa e waypoints persistidos](../.logs/waypoints/final-waypoints-persisted.png)
- [Criação](../.logs/waypoints/final-create-name.png), [edição](../.logs/waypoints/final-waypoint-edit.png) e [confirmação de exclusão](../.logs/waypoints/final-delete-confirm.png)
- [Confirmação de viagem](../.logs/waypoints/travel-confirm.png) e [chegada](../.logs/waypoints/travel-after.png)
- [Equipamentos antes da morte](../.logs/waypoints/equipment-before.png) e [após respawn](../.logs/waypoints/equipment-after.png)
- [Tipografia antes e depois](../.logs/waypoints/font-before-after.png) e [fullscreen 1600 × 900](../.logs/waypoints/fullscreen-inventory.png)

Na cópia de um save existente, o servidor confirmou a chegada ao ponto marcado e restaurou o KeepInventory padrão após reiniciar com a gamerule previamente salva como falsa. O nível 27 foi preservado. O dano acumulado da Elytra passou de 11 para 54. A picareta ativa ficou com um ponto de durabilidade, e a picareta guardada manteve dano acumulado 40. O desgaste da Elytra permaneceu em 54 após reabrir o mundo.

A reabertura mostrou os dois waypoints anteriores. No World Map, a edição mudou nome e cor e a confirmação de exclusão removeu somente o ponto escolhido. Um clique direito num chunk não visitado exibiu a recusa do servidor. O comando de QA confirmou que o outro destino estava descarregado antes da solicitação e confirmou a chegada depois da confirmação visual.

- [Recusa de ponto não descoberto](../.logs/waypoints/unknown-rejected.png)
- [Confirmação para destino descarregado](../.logs/waypoints/unloaded-travel-confirm.png) e [chegada](../.logs/waypoints/unloaded-travel-after.png)

### Medição

Em janela de 1280 × 720 na GTX 1050 Ti, com Fantasy Foundation e dois pontos registrados, foram feitas três passagens por variante, com dois segundos de aquecimento e cinco segundos de amostra.

| Variante | FPS médio | 1% low | Média (ms) | P95 (ms) | P99 (ms) | Quadros ≥33,3 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| HUD sem minimapa | 91,77 | 76,94 | 10,896 | 12,036 | 12,497 | 0 |
| HUD com minimapa e pontos | 91,47 | 73,87 | 10,933 | 12,360 | 12,977 | 0 |

Essa medição alterna o minimapa inteiro. O custo exclusivo dos marcadores, a latência interna do carregamento de destino e a matriz de cenários de morte permanecem pendentes.

Um instantâneo após a viagem descarregada registrou cerca de 2.320 MiB de RAM residente, 493 MiB de VRAM dedicada e 53 MiB de memória gráfica compartilhada.
O cache arquivado da sessão que testou a viagem descarregada tinha 455 tiles e 510.965 bytes.

### Ambiente

O teste de `runServer` parou na exigência de aceitação da EULA, antes de carregar um mundo. A validação de gameplay em servidor dedicado fica pendente. O servidor integrado rodou o fluxo funcional completo de QA descrito acima.

O cliente habitual carregou a revisão final e abriu um waypoint persistido. A compilação e o `runClient` concluíram com sucesso. A tarefa Gradle `test` informou `NO-SOURCE`. Os hashes do `level.dat` original, de `options.txt` e de `oculus.properties` permaneceram iguais. As cópias e tiles de QA foram arquivados fora da instância jogável.

- [Capturas F2](../.logs/waypoints/TOE_Waypoints_Capturas.zip)
- [Log integrado de persistência e viagens](../.logs/waypoints/final-runtime.log)
- [Log da inicialização dedicada](../.logs/waypoints/dedicated.log)
