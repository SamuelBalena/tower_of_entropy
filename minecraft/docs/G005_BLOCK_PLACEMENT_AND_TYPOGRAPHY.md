# Colocação de blocos e tipografia do Tower

## Colocação

Os handlers de uso no cliente e no servidor consultavam a arma no slot dedicado. Quando ela estava embainhada, o bloqueio alcançava o item da hotbar e o `RightClickBlock` marcava o uso do item como `DENY`. O clique de uso no ar também podia ser cancelado. A verificação agora usa a pilha da mão que executa a interação, e as regras de postura dos ataques continuam no fluxo de combate.

O segundo conflito estava na seleção automática. A seleção de ferramenta podia permanecer disponível ao resolver a mão fora da quebra. A ferramenta dedicada agora só assume a mão durante a resolução síncrona da quebra ou durante a enxada contextual. A seleção para a animação é independente. O clique de uso durante a coleta solicita o cancelamento e segue para o Minecraft. Com uma pilha na hotbar, a enxada contextual não é acionada.

## Tipografia

As superfícies personalizadas usam `ArcaneFont`, inclusive HUD e hotbar, inventário e seus widgets, mapa, waypoints, seleção de classe, galeria de diagnóstico, indicadores de criaturas e Animation Studio. O adaptador usa Cormorant Garamond Bold de peso 700, mede a mesma fonte que desenha e remove os efeitos de negrito, sombra e contorno do renderizador vanilla. O atlas mantém a escala anterior. Os caracteres fora da cobertura do atlas usam a mesma face Bold em TTF.

Os níveis já eram armazenados e enviados como inteiros. A escrita usa `Lv. ` seguido de dígitos decimais. O atlas usa os dez desenhos alinhados do recurso OpenType `lnum` de Cormorant, para evitar os números de altura e linha de base variáveis da fonte. Os indicadores mantêm as dimensões, o alcance, as cores de dificuldade e a oclusão existentes. A etiqueta vanilla é suprimida quando o indicador personalizado está visível.

No painel Character, foram retirados os traços horizontais das linhas de vida, defesa, nível e XP. Permanecem a barra de XP, o espaçamento, os atributos, os ícones, o investimento de pontos e a moldura principal. A regra tipográfica permanente está no `AGENTS.md`.

## Execução e reversão

Em `minecraft`, use `.\scripts\gradle.ps1 runClient --offline` para abrir `minecraft/run`. Os ajustes entram no fluxo habitual. O perfil `-PtoePlacementTest` cria um mundo Survival descartável em `minecraft/run-placement-qa` e registra os checks com prefixo `TOE_PLACEMENT`. O gerador `validation/arcane-hud/BakeLiningDigits.java` valida e grava os dez algarismos alinhados no atlas.

### Resultados

- Compilação do perfil habitual concluída. O cliente Forge com Polymesh R3 foi executado no perfil isolado, em janela com framebuffer de 1280 × 720.
- 17 de 17 checks no cliente. Foram colocados pedra, tábuas, terra, tocha, porta, baú, escada, vidro pela lateral e pedregulho com a mão secundária. Os casos cobriram primeira e terceira pessoa, consumo do item, abertura de porta e baú e colocação após mineração comum, cancelamento com clique direito, derrubada de árvore e quebra do veio de ferro. O teste confirmou a tela arcana e a largura dos dígitos Bold com e sem a marca de negrito artificial. A captura está em `run-placement-qa/screenshots/placement-qa-inventory.png`.
- 104 checks de rolamento, 43 de movimento, 60 de combate e 10 glifos alinhados passaram. A asserção de ordem do combo foi atualizada para o quarto golpe que o código já executava.

Na avaliação manual, ainda faltam alimentação, baldes, sementes, escudo, troca de ferramenta, saída de combate e criaturas pequenas nomeadas em diferentes distâncias. Compare o painel Character nas três classes e verifique visualmente a leitura no HUD, mapa e Studio.

Para reverter colocação, use as revisões anteriores de `ActiveTools`, `EffectiveEquipment`, `WeaponReadiness`, `CombatInput`, `Gathering` e `ClientGathering`. Para reverter tipografia, volte o seletor de fonte das superfícies, o manifesto e o atlas de fontes. A restauração das linhas do painel é independente, em `ArcaneInventory`. A revisão de código não altera os blocos já gravados em um mundo.
