# UI002 — HUD do jogador

A HUD é registrada no cliente Forge 1.20.1 acima da experiência. A supressão verifica cada ID individualmente e compartilha a condição do desenho. São substituídos hotbar, vida, armadura, fome, fôlego, XP, salto de montaria e molduras dos efeitos. Espectador mantém sua hotbar. Criativo conserva itens e omite os recursos de sobrevivência. F1 respeita o controle do cliente.

| Região | Conteúdo |
| --- | --- |
| Superior esquerda | Medalhão, nível vanilla, vida rubi, absorção, armadura, fome e fôlego contextual |
| Inferior central | Nove slots reais, XP violeta ou salto, cristais, offhand no lado oposto à mão dominante |
| Superior direita | Ícones de efeitos reais, organizados por categoria, com borda destacada perto do fim |

O estado crítico troca ícone, exibe o valor mesmo com números desativados e pulsa de forma localizada quando as animações estão ativas. Veneno, Wither e congelamento mudam o preenchimento. A trilha suaviza a queda visual enquanto o valor já reflete o dano. `renderItem` e `renderItemDecorations` preservam quantidades, desgaste, cooldowns de item e brilho de encantamento. Coleta, teclas, roda, inventário e troca de mão continuam no cliente. O indicador de ataque da hotbar lê a carga real. Permanecem mira, nome do item, vida da montaria, chat, bosses, placar, debug, notificações, efeitos de tela e interfaces de contêiner.

O desenho usa `GuiGraphics` e o estado de overlay do Forge após o mundo. A integração preserva os pontos de entrada de Oculus, Embeddium e Polymesh R3. O medalhão usa um sprite, sem desenhar outro modelo.

## Ativação, teste e reversão

Execute `./scripts/gradle.ps1 runClient` em `minecraft`. O cliente gera `run/config/towerofentropy-hud-client.toml`.

| Opção | Função |
| --- | --- |
| `enabled` | A HUD arcana vem ativa. Defina `false` e reinicie para restaurar os overlays originais |
| `scale` | 0,75 a 1,35, limitado pela largura e pela faixa inferior |
| `opacity` | Opacidade dos painéis, molduras e preenchimentos |
| `resourceNumbers` | Valor de vida, com exceção do alerta crítico sempre visível |
| `slotKeys` | Atalhos compactos em sobrevivência ou aventura fora de montarias |
| `animation`, `ornament`, `reducedEffects` | Intensidade de animação, cristais e redução de movimento |

Teste pegando itens, trocando de slot, equipando um escudo e usando F1. `/toe_ui_debug vanilla` mostra a HUD anterior durante a sessão. `/toe_ui_debug restore` restaura a configuração. `/toe_ui_debug compare <cena>` alterna seis amostras de 5 s com 2 s de aquecimento. O log `TOE_HUD` registra FPS médio, frametime médio, P95, P99, 1% low, stutters e heap Java.

## Capturas do cliente habitual

A seed 42 foi criada pelo menu de `minecraft/run`, com `towerofentropy:exclusive_overworld`. A cena aberta ficou na mesma posição e câmera nas duas variantes, com proteção contra queda abaixo da vista e nove slots ocupados. Um ajuste na preparação carregou os chunks antes de colocar a plataforma para as capturas. [Metadados do mundo descartável](../.logs/ui002/playable-save.json)

| Cena | Capturas nativas |
| --- | --- |
| Comparação | [HUD anterior](../.logs/ui002/day-vanilla.png) · [Fantasy Foundation](../.logs/ui002/shader-on.png) · [Sem shader](../.logs/ui002/shader-off.png) |
| Horários | [Dia](../.logs/ui002/day.png) · [Amanhecer](../.logs/ui002/dawn.png) · [Pôr do sol](../.logs/ui002/dusk.png) · [Meia-noite](../.logs/ui002/midnight.png) |
| Ambientes | [Céu cósmico](../.logs/ui002/night-cosmic.png) · [Floresta](../.logs/ui002/forest.png) · [Subterrâneo](../.logs/ui002/underground.png) · [Fôlego submerso](../.logs/ui002/air.png) |
| Recursos | [Dano e absorção](../.logs/ui002/damage-effects.png) · [Vida crítica e efeitos visíveis](../.logs/ui002/final-visible-effects.png) |
| Modos e telas | [Criativo](../.logs/ui002/creative.png) · [Aventura](../.logs/ui002/adventure.png) · [Espectador](../.logs/ui002/spectator.png) · [Inventário](../.logs/ui002/inventory.png) · [F1](../.logs/ui002/f1.png) · [Terceira pessoa](../.logs/ui002/third-person.png) |
| Framebuffer | [854 × 480](../.logs/ui002/854x480.png) · [1280 × 720](../.logs/ui002/shader-on.png) · [1600 × 881](../.logs/ui002/1600x881.png) · [1604 × 881](../.logs/ui002/1604x881.png) |

A segunda inicialização confirmou [reabertura do mundo](../.logs/ui002/reopened.png), [galeria revisada](../.logs/ui002/gallery-final.png), [troca de mão](../.logs/ui002/offhand-swap.png), [seleção por tecla](../.logs/ui002/slot-four.png), [F3](../.logs/ui002/debug-f3.png), [vida máxima alterada](../.logs/ui002/raised-health.png), [morte](../.logs/ui002/death.png) e [respawn](../.logs/ui002/respawn.png). O cliente registrou o carregamento do Fantasy Foundation e dos dez modelos GLTF. A cópia descartável foi arquivada fora da lista de mundos.

O cliente da versão final confirmou quatro efeitos visíveis, a ocultação completa por F1 e o retorno dos quatro ícones ao reativar a GUI. O servidor integrado também registrou uma ação de espada sem alvo e uma rolagem aceita com a HUD visível. [F1 durante os efeitos](../.logs/ui002/final-f1-visible-effects.png) · [HUD restaurada](../.logs/ui002/final-restored-effects.png) · [Log final](../.logs/ui002/client-final.log)

O `level.dat` antigo, `options.txt`, as opções do Oculus e o ZIP do shader mantêm seus SHA-256 originais. A data de geração escrita no comentário das opções do Oculus pelo teste foi restaurada. [Verificação dos hashes](../.logs/ui002/preservation.json) · [Capturas em ZIP](../.logs/ui002/UI001-UI002-capturas.zip)

A bateria curta de regressão A3.3 foi executada em duas cópias da mesma fixture. Com a HUD configurada como ativa e desativada, ambas as rodadas encontraram as mesmas 26 falhas entre 45 verificações, principalmente de autorização e impacto de ataques. Essa bateria controla a GUI por F1 e deixa a validação completa de combate em aberto. [Teste](../.logs/ui002/regression.log) · [Controle](../.logs/ui002/control.log) · [Falhas idênticas](../.logs/ui002/control-failures.txt)

A escala automática foi verificada nas quatro dimensões acima. O ambiente Windows limitou a altura a 881 pixels e a largura máxima efetiva a 1604 durante os redimensionamentos de janela para 1600 × 900 e 1920 × 1080.

## Benchmarks

GTX 1050 Ti, Fantasy Foundation ativo, framebuffer real 1280 × 720, GUI 427 × 240, sem VSync e limite de 120 FPS. Foram três passagens por variante, em janela. A cena aberta incluiu nove slots, item encantado, equipamentos desgastados e mão secundária. A cena da floresta incluiu quatro efeitos sem ícones e uma passagem dedicada avaliou os quatro ícones visíveis na área aberta. Os valores abaixo são a média das três passagens de cada variante. [Amostras e memória](../.logs/ui002/benchmark.json)

| Cena | FPS médio | Média (ms) | P95 (ms) | P99 (ms) | 1% low (FPS) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Aberto, vanilla → arcana | 80,39 → 79,41 | 12,447 → 12,598 | 14,006 → 14,213 | 14,609 → 15,189 | 64,50 → 62,28 |
| Bosque com efeitos, vanilla → arcana | 38,05 → 37,99 | 26,279 → 26,322 | 27,779 → 28,110 | 29,095 → 29,588 | 33,91 → 33,20 |
| Oculta por F1, vanilla → arcana | 77,98 → 78,62 | 12,824 → 12,720 | 14,389 → 14,270 | 14,940 → 14,618 | 64,15 → 66,75 |
| Vida variando, vanilla → arcana | 85,26 → 85,65 | 11,729 → 11,676 | 13,208 → 13,167 | 13,504 → 13,623 | 70,55 → 71,66 |
| Quatro efeitos visíveis, vanilla → arcana | 79,39 → 79,38 | 12,597 → 12,598 | 14,079 → 14,077 | 14,815 → 14,829 | 65,31 → 65,78 |

Nenhuma das 30 amostras registrou quadros de 33,3 ms ou mais. Na cena aberta a média caiu 1,22%, com aumento de 0,151 ms. As duas variantes em F1 renderizam o mundo com a GUI oculta. A diferença entre elas indica a variabilidade do ensaio.

Na floresta, o RSS do processo variou entre 1329,8–1437,2 MiB na HUD anterior e 1320,6–1426,6 MiB na arcana. A VRAM total da placa variou entre 1722–1782 MiB e 1722–1783 MiB, respectivamente. As faixas se sobrepõem. O contador de VRAM inclui o restante da GPU. O atlas ocupa 64 KiB em RGBA sem mipmaps, e o teste não isola o impacto da HUD do heap, da coleta de lixo e do restante da renderização. [Telemetria da placa e do processo](../.logs/ui002/scene-memory.csv)

A comparação de desempenho usou câmeras estacionárias, incluindo uma rodada com veneno e regeneração ativos. Combate com alvos, sprint e giro rápido de câmera seguem pendentes como benchmarks reproduzíveis.

## Arquivos da entrega

- `src/main/java/com/towerofentropy/client/ui/` contém tema, geometria de ancoragem, componentes, dados, animação, configurações, overlay e diagnóstico.
- `TowerOfEntropy.java` registra o arquivo de preferências.
- `assets/towerofentropy/textures/gui/arcane_hud.png` e `validation/arcane-hud/bake.ps1` entregam o atlas e o gerador determinístico.
- `assets/towerofentropy/lang/en_us.json` e `pt_br.json` localizam a galeria.
- As páginas UI001, UI002, UI Roadmap e Roadmap principal documentam as duas fases.
