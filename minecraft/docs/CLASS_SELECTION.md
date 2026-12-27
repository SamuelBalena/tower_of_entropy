# Seleção de classes

A tela abre na primeira entrada de um personagem sem classe. Selecione um card com o mouse ou com Tab e Enter, depois acione **Confirm class**. Em áreas compactas, a roda do mouse ou Page Up e Page Down rolam os cards. O botão de confirmação fica fixo.

O cliente envia a mesma solicitação de classe ao servidor. O servidor continua escolhendo, gravando e concedendo o kit pelas rotinas RPG existentes.

## Trocar as ilustrações

Substitua os três PNGs de `src/main/resources/assets/towerofentropy/textures/gui/classes/` pelos novos arquivos de **384 × 256 px**. Preserve os nomes `warrior.png`, `archer.png` e `mage.png`. Deixe os rostos e as armas na metade superior para as escalas que recortam o retrato. Um pacote de recursos pode substituir os mesmos caminhos. Recarregue os recursos com F3+T.

As três ilustrações em pixel art foram criadas para os cards. O texto do anexo orientou a composição e as paletas porque a imagem de referência não veio no anexo. Os cards reutilizam a fonte Bold Arcane e as traduções `en_us` e `pt_br`.

## Teste e reversão

Execute `scripts/gradle.ps1 runClient --offline` de `minecraft` para testar em `minecraft/run`. Use um mundo descartável com um personagem novo. O perfil técnico `-PtoePlacementTest -PtoeClassSelectionQa` usa `run-placement-qa`. Para reverter, volte à versão anterior da tela com o cliente fechado. A classe já escolhida fica registrada no personagem.

## Verificações

O QA capturou os framebuffers de 1280 × 720, 1366 × 768, 1600 × 900 e 1920 × 1080 em janela, com escalas de GUI 3, 2, 3 e 4. A confirmação iniciou desabilitada, a seleção do Archer persistiu durante as mudanças de escala e o clique de confirmação fechou a tela após a resposta do servidor. A leitura dos dados gravados confirmou a classe e o arco no slot dedicado de índice 5. Passaram também 60 verificações de combate e 109 de esquiva.

O código está em `ClassSelectionScreen.java` e no ponto de abertura e fechamento em `ClientRpg.java`. A validação usa `ClassSelectionQa.java`, `MacroWorldRuntime.java` e a opção no `build.gradle`. Os textos ficam nos dois arquivos de idioma existentes. A aprovação visual manual continua pendente.
