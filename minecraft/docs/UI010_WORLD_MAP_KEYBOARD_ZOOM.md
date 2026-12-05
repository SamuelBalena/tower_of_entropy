# UI010.13–14 · Navegação no World Map

Abra o cliente habitual em `minecraft/run` com `.\scripts\gradle.ps1 runClient --offline` e pressione **M** dentro de um mundo.

| Controle | Ação |
| --- | --- |
| Roda para cima ou para baixo | Aproxima ou afasta no ponto sob o cursor |
| Numpad + ou Numpad − | Aproxima ou afasta no centro da região visível |
| Botão esquerdo arrastado | Desloca o mapa e mantém a posição ao soltar |
| Botão esquerdo sobre um marcador, ao soltar | Abre o waypoint |
| Botão direito | Abre um marcador ou propõe um destino no terreno |
| W | Propõe um waypoint na posição atual |
| R | Recentraliza no jogador |
| M ou Esc | Fecha o mapa. Esc primeiro dispensa um diálogo aberto |

`WorldMapScreen` encaminha roda e teclado à mesma transformação, com limites de 0,25 a 12 blocos por unidade de GUI. A roda ancora o ponto geográfico sob o cursor. O teclado mantém a região centralizada no mesmo ponto. A repetição usa os eventos do teclado, com mínimo de 300 ms até a primeira repetição e intervalo mínimo de 100 ms depois. Os diálogos têm precedência sobre os atalhos.

O arraste começa após três unidades de GUI entre o ponto de pressão e o cursor. Depois dele, o gesto continua mesmo quando o cursor cruza a borda cartográfica. O delta é convertido pela escala atual. A seleção por clique simples acontece ao soltar antes desse limite. As ações de edição, exclusão e Fast Travel usam os diálogos preexistentes.

O World Map continua com textura interna de 256 × 160, amostragem do cache de exploração, norte fixo e marcadores projetados na escala do mapa. O minimapa continua com **I** e **U** e preferência independente.

## Validação

Em uma cópia de mundo, a suíte verificou o zoom ancorado no cursor e no centro, os limites de 0,25 e 12, arraste iniciado sobre marcador e além da borda, recentralização pelo R e fechamento por M e Esc. Digitou num diálogo de waypoint com os atalhos suspensos e conferiu que a escala do minimapa permaneceu igual.

O ciclo de waypoint criou, selecionou, renomeou, confirmou Fast Travel, recebeu a confirmação de chegada do servidor e excluiu o ponto. A medição com marcadores usou quatro destinos no mesmo chunk já explorado. [Vista inicial](../.logs/a007-release-qa/screenshots/map-initial.png) · [Zoom e arraste](../.logs/a007-release-qa/screenshots/map-zoom-pan.png) · [Quatro Waypoints](../.logs/a007-release-qa/screenshots/map-four-waypoints.png) · [Gravação dos controles](../.logs/a007-release-qa/world-map.gif)

## Reversão

O arquivo `client/ui/WorldMapScreen.java` fazia parte das alterações locais anteriores. A partir da raiz do repositório, use `git apply --reverse --check minecraft/.logs/a007-release-qa/world-map-a007.patch` para conferir a reversão isolada. Depois, aplique o mesmo comando sem `--check` e reinicie o cliente. A etapa de QA acrescenta `StudioMapNavigationQa.java` e opções em `validation/m003e1/forge.init.gradle`. [Patch desta etapa](../.logs/a007-release-qa/world-map-a007.patch)
