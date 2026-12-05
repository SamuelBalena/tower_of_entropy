# UI002.3 + UI004.3 — Escala da HUD e leitura dos slots

`PlayerResources` elevou a altura de vida e fome de 12 para 17 unidades de GUI. `ArcaneHud` ajustou o limite de largura do conjunto de 13% para 14% da tela. Vida segue rubi, fome segue âmbar e a camada de absorção preserva sua posição. A barra de classe continua mais fina e depende de dados reais. A leitura em jogo segue por preenchimento, sem números.

`PlayerHotbar` e `HudMotion` retiraram o losango que acompanhava a seleção. A moldura do slot selecionado continua mostrando o foco. `ArcaneInventory` retirou o cristal do retrato. `HudDiagnostics` agora demonstra os seis ícones no lugar do medalhão. O gerador `validation/arcane-hud/bake.ps1` retirou os sprites decorativos do atlas `arcane_hud.png`.

`ArcaneInventory` retirou os rótulos de equipamento, ferramentas e reserva. A fabricação mantém a entrada nativa 2×2, a seta e um único resultado. Os dois slots de reserva foram movidos para baixo, separados por uma linha discreta. São os mesmos índices de armazenamento. O par de arma e escudo e o grupo de quatro ferramentas usam a mesma distância de 20 unidades entre origens. A mochila continua em três fileiras.

`ArcaneGraphics` desenha as silhuetas de espada, escudo, picareta, machado, enxada e pá a partir do atlas. Cada ícone aparece em seu slot vazio. Quando há item, o ícone do próprio item assume a posição. O inventário retorna cor transparente para o destaque do slot e mantém o hit test, a dica sob o ponteiro e os cliques.

Execute `.\scripts\gradle.ps1 runClient` em `minecraft`. Use **E** para abrir o inventário, **F1** para ocultar a HUD e **F5** para alternar a perspectiva. Para reverter, restaure os fontes e o atlas da UI002.2/UI004.2 com o cliente fechado. A estrutura dos saves e os índices dos itens são os mesmos.

## Verificação no cliente habitual

- Capturas com céu claro, noite, perspectiva em terceira pessoa e F1 conferem as barras e a seleção dos cinco slots. Foram usadas janelas com framebuffer de 854 × 480, 1280 × 720 e 1600 × 881. [Dia](../.logs/ui004-3/day.png) · [Noite](../.logs/ui004-3/night-low.png) · [Terceira pessoa](../.logs/ui004-3/third-person.png) · [F1](../.logs/ui004-3/f1.png)
- Em uma cópia descartável, os seis itens foram retirados e recolocados. A fabricação converteu um tronco em quatro tábuas e o servidor confirmou os destinos dos itens. [Ícones dos slots vazios](../.logs/ui004-3/slot-icons.png) · [Saída única](../.logs/ui004-3/crafting-result.png)
- A amostra de 462 pixels no interior de um slot vazio ficou igual antes e depois da passagem do ponteiro. As células antigas do cristal e do medalhão no atlas ficaram transparentes. [Inventário](../.logs/ui004-3/inventory.png) · [Ponteiro sobre slot](../.logs/ui004-3/hover-off.png)
- A reabertura confirmou a espada, o cobre da reserva e as tábuas na mochila. Conferi o livro de receitas compacto e lado a lado. O `level.dat` do save existente, as opções gráficas, o arquivo de configuração do Oculus e o ZIP do shader mantiveram seus hashes. [Mundo reaberto](../.logs/ui004-3/world-reopened.png) · [Livro lado a lado](../.logs/ui004-3/recipe-wide.png) · [Hashes](../.logs/ui004-3/preservation.json) · [ZIP com 15 capturas](../.logs/ui004-3/UI002.3-UI004.3-capturas.zip)

A verificação usa o servidor integrado. A revisão não tem nova medição de FPS.
