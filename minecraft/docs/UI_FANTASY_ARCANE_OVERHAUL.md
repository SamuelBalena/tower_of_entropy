# Fantasy Arcane Interface Overhaul

A interface é carregada pelo mod no cliente habitual `minecraft/run`. Execute `.scriptsgradle.ps1 runClient` em `minecraft`, entre em um mundo no modo Sobrevivência e pressione **E** para abrir o inventário. **F1** alterna a HUD. O livro de receitas usa o botão de fabricação, e **Esc** fecha primeiro o livro quando ele estiver aberto.

## Referência visual

A referência oficial de 1672 × 941 foi aberta e analisada antes da implementação. A moldura dourada, a moldura do retrato, os contornos dos slots, os ornamentos, os ícones e os componentes da HUD são PNGs independentes. O jogo desenha o fundo, o mapa, a bússola, o personagem, os itens e os atributos a partir do estado atual. O script `validation/arcane-hud/bake-reference.ps1` reproduz a extração dos sprites a partir da imagem oficial. A fonte estática Cormorant Garamond Bold é distribuída com sua licença OFL. [Projeto Cormorant](https://github.com/CatharsisFonts/Cormorant)

[Referência oficial](references/ui/Tower_of_Entropy_UI_Referencia_Oficial.png) · [Comparação lado a lado](references/ui/Tower_of_Entropy_UI_Comparacao.png)

O painel acompanha as proporções da referência. A captura do jogo usa o relevo, a iluminação, a pele, os itens e os atributos presentes no mundo de QA. O minimapa é um raster de superfície de 64 × 64 amostras visíveis, com estilização por material e relevo, de modo que sua textura tem menos detalhe que a ilustração oficial. A captura permite avaliar a fonte, o acabamento e a composição com esses dados reais.

## Inventário e persistência

O painel integra equipamento e ferramentas à esquerda, fabricação 2 × 2 e armazenamento 7 × 4 no centro, e atributos do personagem à direita. A hotbar conserva cinco posições. O menu mantém os índices nativos 0–45 e acrescenta 46–48. Os três slots complementares serializam pilhas, contagem e NBT no jogador do servidor sob `ForgeData.TowerOfEntropyExtraInventory` e participam das atualizações do menu normal. A lista legada de itens permanece compatível com os índices anteriores. O inventário criativo mantém a sua lista nativa de 46 posições.

A cópia de um mundo anterior foi aberta no servidor integrado. Os três slots adicionais receberam quatro tábuas de carvalho, um escudo com dados de desgaste e uma mochila. O `level.dat` gravado contém as três pilhas, e um segundo cliente reabriu a mesma cópia. O código trata respawn e a regra `keepInventory`. O servidor dedicado e o cenário de morte com `keepInventory=false` exigem validação específica.

## HUD e exploração

Vida e fome mantêm a largura anterior e ficam no canto inferior esquerdo. A hotbar foi compactada e alinhada à margem inferior. A bússola acompanha a câmera, incluindo pontos colaterais. O minimapa norte acima acompanha a posição e a orientação do jogador. Ele amostra apenas chunks presentes no cliente, atualiza até 12 linhas por tick, limita o cache a 32.768 amostras e envia uma textura RGBA de 80 × 80 pixels. Os efeitos ativos usam o espaço abaixo do minimapa.

As preferências ficam em `minecraft/run/config/towerofentropy-hud-client.toml`. `minimap`, `compass` e `themedTooltips` vêm ativos. `minimapScale`, `minimapBlocksPerPixel` e `compassScale` ajustam o mapa e a bússola. O arquivo também preserva as preferências anteriores de opacidade, escala, intensidade de animação e efeitos reduzidos. `/toe_ui_debug compare_map coast` mede a diferença entre o HUD com e sem minimapa, mantendo a bússola.

## Reversão

Para ocultar os componentes de exploração, ajuste `minimap = false` e `compass = false` no TOML e reinicie o cliente. Antes de voltar ao código anterior do inventário, transfira as pilhas dos três slots adicionais para posições nativas ou para um baú com a versão atual e faça uma cópia do mundo. Os índices 46–48 só são acessíveis com o menu desta revisão. Para testar sem usar um save de trabalho, use uma cópia descartável em `run/saves`.

## Validação

| Verificação | Resultado |
| --- | --- |
| Gradle | Compilação e preparação de recursos aprovadas. A tarefa `test` retornou `NO-SOURCE`. |
| Instância jogável | Forge 1.20.1 no `runClient` habitual, com Fantasy Foundation ativo via Oculus e modelos Polymesh R3 carregados. |
| Compatibilidade | A conexão Forge usa a revisão 14 do protocolo do mod. Builds anteriores não são pares com o mesmo esquema de inventário. |
| Mundo anterior | A cópia abriu com os índices legados da espada e da pá. O mundo original ficou fechado durante o teste. |
| Persistência | As três pilhas reapareceram na grade e foram confirmadas pelo servidor integrado após fechar o processo e reabrir o mundo. No respawn com `keepInventory`, o servidor confirmou a mochila no slot adicional. |
| Fabricação | A interface consumiu um tronco de carvalho na bancada 2 × 2 e devolveu quatro tábuas a um slot nativo. |
| Renderização | Capturas F2 em 854 × 480, 1280 × 720 e 1600 × 881. A comparação publicada usa a revisão final em 1280 × 720. Foram registrados dia, noite com vida reduzida, terceira pessoa, F1, norte e sul. O livro de receitas abriu e fechou no modo compacto. |

A costa foi medida em janela de 1280 × 720 com GUI de 427 × 240, câmera parada, horário fixo e Fantasy Foundation ativo. Cada linha agrega três passagens de cinco segundos, com dois segundos de aquecimento antes de cada passagem. O modo de diagnóstico que simplifica o HUD mede uma referência interna da primeira revisão, e a segunda medição isola o minimapa com a bússola ativa.

| Sessão | Variante | FPS médio | 1% low | Média (ms) | P95 (ms) | P99 (ms) | Quadros ≥33,3 ms |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Primeira | HUD de diagnóstico simplificado | 80,51 | 53,23 | 12,422 | 13,773 | 14,174 | 2 |
| Primeira | Arcano completo | 80,98 | 68,23 | 12,349 | 13,825 | 14,367 | 0 |
| Segunda | Arcano com minimapa desativado | 77,78 | 64,36 | 12,858 | 14,395 | 15,166 | 0 |
| Segunda | Arcano com minimapa ativo | 78,04 | 66,06 | 12,814 | 14,201 | 14,897 | 0 |
| Final | Inventário aberto com minimapa desativado | 74,37 | 59,81 | 13,446 | 14,898 | 16,200 | 0 |
| Final | Inventário aberto com minimapa ativo | 74,42 | 60,16 | 13,438 | 14,834 | 16,043 | 0 |

O minimapa ficou dentro da variabilidade dessa cena parada. A diferença média observada de 0,044 ms em favor do modo ativo é pequena para atribuir ganho de desempenho. O heap variou de 1.261,7 a 1.382,6 MiB na segunda sessão. Um instantâneo do processo em jogo registrou 1.615 MiB de memória residente. VRAM, tempo de CPU isolado para amostragem do minimapa, custo incremental de abrir o inventário na mesma revisão, comparação pareada com a UI002.4 e cenários em movimento continuam pendentes.

O inventário criativo segue o fluxo nativo durante o modo Criativo. Para QA do painel arcano, use Sobrevivência. Validação de sincronização em servidor dedicado e cobertura completa de gestos de inventário seguem pendentes. A aprovação visual e manual do desenvolvedor permanece pendente.


O SHA-256 de `New World/level.dat`, `options.txt` e `oculus.properties` coincide com o registrado antes das execuções. A cópia de QA ficou em `.logs/ui-arcane/disposable-world`, fora de `run/saves`. [Capturas F2](../.logs/ui-arcane/Tower_of_Entropy_UI_Capturas.zip) · [Log da sessão final](../.logs/ui-arcane/release-runtime.log)
