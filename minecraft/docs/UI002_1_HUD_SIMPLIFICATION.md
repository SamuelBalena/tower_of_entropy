# UI002.1 — HUD compacta e cinco slots rápidos

## Auditoria

A UI002 desenhava um medalhão e um bloco de 168 unidades de GUI no canto superior esquerdo. Mostrava vida numérica, armadura, nível e um trilho de XP sobre nove slots. A camada usava `ArcaneHud`, `PlayerResources`, `PlayerHotbar`, `HudData` e `HudMotion`. O atlas e o tema já ofereciam barras, ícones e frames reutilizáveis. Os slots, a roda, o pick block e as teclas eram originalmente controlados pelo Minecraft. O inventário usava `InventoryScreen` e `InventoryMenu`.

## Alterações

- `ArcaneHud` limita a largura do bloco de vida e fome a 10% da GUI. `PlayerResources` usa a barra rubi, a barra âmbar, um pequeno ícone por recurso e o aviso crítico. A absorção e o fôlego continuam contextuais. O medalhão, a gema roxa, o nível, os números e a armadura saíram da leitura de gameplay.
- `ClassResource` reserva um trilho de quatro unidades para uma fonte sincronizada por classe. Azul indica mana, verde indica estamina e dourado suave indica vigor. A galeria demonstra as cores separadamente. A barra só aparece na HUD quando houver uma fonte real.
- `PlayerHotbar` reaproveita os slots, o destaque animado, as decorações do item e a mão secundária. O trilho inferior aparece somente no salto de montaria. A barra vanilla de experiência permanece suprimida durante o gameplay normal.
- `QuickSlots` e `coremods/quick_slots.js` limitam as teclas normais, a roda, a escolha de posição no pick block e os atalhos de troca dos contêineres. O pacote vanilla de posição selecionada usa o mesmo limite no servidor. Posições antigas acima de cinco são normalizadas para a primeira posição, preservando as pilhas originais.
- O formato do inventário continua com 36 índices e o mesmo protocolo vanilla. O seletor de espectador e os presets do criativo mantêm suas interfaces próprias. A aba criativa conserva sua organização nativa.
- `enabled = false` em `run/config/towerofentropy-hud-client.toml` usa as barras nativas de sobrevivência e os efeitos vanilla. A regra de cinco slots e a supressão da XP continuam para manter a coerência com a seleção do servidor. A chave antiga `resourceNumbers` permanece compatível com arquivos de configuração anteriores. Os números de atributos agora aparecem no inventário.

O lançamento habitual é `.\scripts\gradle.ps1 runClient` em `minecraft`. Use E para abrir o inventário e F1 para ocultar a interface durante o jogo.

## Evidências e desempenho

O cliente habitual carregou a revisão com Fantasy Foundation e validou o layout em 854 × 480, 1280 × 720 e 1600 × 881. O último tamanho foi o framebuffer disponível ao solicitar 1600 × 900 em janela. A escala automática do jogo selecionou 2 e 3 unidades de framebuffer por unidade de GUI. Em 1280 × 720, o bloco superior ocupa aproximadamente 128 pixels de largura. [HUD 854 × 480](../.logs/ui004/hud-854.png) · [HUD 1280 × 720](../.logs/ui004/hud-1280.png) · [HUD 1600 × 881](../.logs/ui004/hud-large.png)

O servidor integrado confirmou a sequência de índices 0 → 4 → 4 → 2 ao usar tecla 1, uma rolagem para trás, tecla 9 e tecla 3. As capturas incluem [vida crítica e efeitos](../.logs/ui004/critical-and-effects.png), [F1](../.logs/ui004/f1.png) e [terceira pessoa](../.logs/ui004/third-person.png). [Log da primeira rodada](../.logs/ui004/client-first.log)

GTX 1050 Ti, modo janela, framebuffer de 1280 × 720 e três amostras de 5 s por configuração. O controle usa os indicadores nativos de sobrevivência com a hotbar de cinco slots. A outra variante desenha também as barras compactas.

| Variante | FPS médio | Média (ms) | P95 (ms) | 1% low (FPS) | Quadros ≥33,3 ms |
| --- | ---: | ---: | ---: | ---: | ---: |
| Indicadores nativos | 83,67 | 11,953 | 13,181 | 62,90 | 1 |
| HUD compacta | 84,20 | 11,877 | 13,116 | 69,07 | 0 |

O resultado indica custo semelhante no cenário medido. Esse A/B compartilha a hotbar nova nas duas variantes. O desempenho comparativo da UI002 original de nove slots e o custo da tela de inventário aberta não foram isolados. [Amostras](../.logs/ui004/benchmark.log)
