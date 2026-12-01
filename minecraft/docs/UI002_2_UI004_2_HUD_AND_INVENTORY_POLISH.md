# UI002.2 e UI004.2 — HUD e organização do inventário

`ArcaneHud` eleva o limite de largura do bloco de recursos de 10% para 13% do viewport da GUI. `PlayerResources` dá 12 unidades de altura às barras rubi e âmbar, ante 10 na UI002.1. A moldura cresce junto com o preenchimento por meio de `ArcaneGraphics`. Fôlego permanece contextual. A barra condicional de classe ocupa quatro unidades de altura quando houver dados reais. Os valores numéricos ficam no inventário.

`ArcaneInventory` reúne personagem, armadura, fabricação, arma, mão secundária e quatro ferramentas no painel principal. A lateral direita contém Vida, Armadura, Nível e XP. A mochila tem 24 posições em três fileiras de oito. Dois espaços de reserva ao lado da fabricação preservam a capacidade original de 26, além dos cinco atalhos e dos slots dedicados. A faixa de atalhos fica centralizada no conjunto, tem moldura própria e continua aceitando clique e teclas 1–5. A HUD usa a faixa do inventário enquanto a tela está aberta. O livro de receitas usa a visualização compacta ou lateral de acordo com a largura disponível.

A revisão só altera as coordenadas e a apresentação dos slots existentes. O servidor, o formato do save, a fabricação, a mão secundária real e a mineração continuam usando os mesmos mecanismos. Criativo conserva sua tela nativa. As traduções pt-BR e en-US identificam os dois espaços de reserva.

Abra o cliente com `.\scripts\gradle.ps1 runClient` em `minecraft`. Use E para abrir o inventário, F1 para ocultar a HUD e F5 para alternar a perspectiva. A reversão consiste em restaurar os fontes da UI002.1/UI004.1 com o cliente fechado. Os itens permanecem nos mesmos índices.

## Verificação no cliente habitual

Os testes usaram uma cópia da seed 42. Os seis itens de equipamento foram retirados e recolocados pelo mouse. O servidor confirmou cada destino. Um tronco foi fabricado em quatro tábuas no grid 2×2. A reabertura conferiu a espada, o cobre da reserva e as tábuas da fabricação. [Itens retirados](../.logs/ui004-2/equipment-out.png) · [Primeira rodada](../.logs/ui004-2/client-first.log)

As capturas de jogo cobrem dia, noite com vida parcial e fome, F1 e terceira pessoa. Foram usados framebuffers de 854 × 480, 1280 × 720 e 1600 × 881. A janela chegou a 1600 × 881 ao solicitar 1600 × 900. Em 1280 × 720 o bloco de recursos passou de cerca de 126 para 164 pixels de largura. [Dia](../.logs/ui004-2/day.png) · [Noite](../.logs/ui004-2/night-low.png) · [F1](../.logs/ui004-2/f1.png) · [Terceira pessoa](../.logs/ui004-2/third-person.png)

Na versão final, a tecla 2 moveu a espada da reserva de arma para o segundo acesso rápido e de volta. O servidor confirmou as duas posições. O livro foi validado no modo compacto e lado a lado. O `level.dat` do save existente, `options.txt`, a configuração do Oculus e o ZIP do Fantasy Foundation mantiveram o mesmo SHA-256. [Inventário final](../.logs/ui004-2/inventory-final.png) · [Troca rápida](../.logs/ui004-2/quick-transfer-final.png) · [Livro lado a lado](../.logs/ui004-2/recipe-wide-final.png) · [Log final](../.logs/ui004-2/client-final.log) · [Hashes](../.logs/ui004-2/preservation.json) · [ZIP com 12 capturas](../.logs/ui004-2/UI002.2-UI004.2-capturas.zip)

Essa etapa mediu dimensões e verificou interação e persistência em servidor integrado. O FPS incremental e o comportamento em servidor dedicado ficam fora da medição.
