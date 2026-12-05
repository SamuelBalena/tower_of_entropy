# Polimento de dungeons, espada e variantes

Na pasta `minecraft`, use `.\scripts\gradle.ps1 runClient --offline`. Em um mundo descartável, fabrique o portal do tema ou, como administrador, use `/toe dungeon enter swamp`, `/toe dungeon enter ancestral_forest`, `/toe dungeon enter fungal`, `/toe dungeon enter crystal`, `/toe dungeon enter glacial` e `/toe dungeon enter desert`.

## Geração e direção visual

A composição de referência está organizada por tema e combina a leitura de formas naturais das imagens de Monster Hunter Wilds com a geologia, a altura e a luz pontual das cavernas de Alex’s Caves. A implementação usa blocos vanilla em formas procedurais próprias. [Referências dos 15 temas](references/dimensions/COMPOSITION.md)

`DungeonLandmarkFeature` popula os 15 temas com uma frequência individual no datapack. O pântano ganhou mangues espessos, raízes radiais e uma pequena poça de um bloco de profundidade quando encontra um banco plano de lama. A floresta ancestral combina árvores monumentais raras com carvalhos esparsos. O reino fúngico ganhou cogumelos altos com haste deslocada, chapéu largo, pontos de luz e esporos. O vale cristalino ganhou aglomerados roxos, azuis, cianos e rosas. O glacial ganhou agulhas de gelo e gelo azul. O deserto usa ossadas e seus cactos e arbustos secos existentes. Os demais temas receberam suas próprias formações.

O preenchimento contínuo foi reduzido de 70 para 46 no pântano, de 61 para 36 na floresta ancestral, de 48 para 16 no vale cristalino e de 62 para 34 no glacial. A alteração vale para instâncias novas. A preparação da chegada posiciona uma formação do tema num chunk ao sul da plataforma. As features existentes do Overworld não recebem as novas formações.

No subterrâneo, os perfis de gelo e cristal podem formar pontas suspensas em tetos sólidos. Os cristais do chão recebem pontas coloridas e o fungo luminoso pode ganhar uma copa. Ruínas glaciais completas, túmulos com props próprios e feno rolante permanecem pendentes.

## Entrada, desafio e saída

O ponto de chegada é preparado independentemente da arena. Em uma borda de 1.000 blocos, os centros são separados por 160 blocos no eixo Z. O jogador pode caminhar até o Guardião ou, depois de receber crédito por 100 abates de criaturas hostis na instância, usar `/toe challenge` para chegar à entrada da arena. A saída comum continua aparecendo após a derrota. Em caso de morte durante uma instância ativa, o respawn tenta voltar à entrada segura.

Para reproduzir a falha antiga, entre em quatro dungeons no mesmo mundo descartável e use `/toe dungeon exit` em cada uma antes de derrotar o Guardião. A implementação anterior mantinha cada uma ativa durante a tolerância de abandono e podia recusar a quinta entrada. Na revisão atual, a saída explícita do último jogador sinaliza o descarte e a vaga deixa de ficar ocupada por cinco minutos. `/dungeon exit keep` permite manter deliberadamente uma instância ativa para a comparação, e desconexões continuam com a tolerância normal. A exclusão ainda aguarda o desregistro e o fechamento do Anvil.

## Aparência e arquivos

`PlayerRendererR3` aplica escala 1,22 e desloca o ponto de fixação das espadas comuns que estão na mão. As armas registradas de outras categorias usam seu ajuste anterior. `RegionalMobTextures` dá três quartos do peso ao pigmento regional no cálculo da cor, mantendo a alpha e os detalhes tonais. A alteração atua sobre as mesmas criaturas e mantém o fallback para texturas de packs externos.

O agrupamento de código está em `dimensions/DungeonLandmarkFeature.java`, `dimensions/VolcanicArena.java`, `dimensions/TemporaryDimensions.java`, `client/PlayerRendererR3.java` e `client/RegionalMobTextures.java`. Os recursos ficam nos temas, biomas, features configuradas e posicionadas e nas traduções. O roteiro automatizado fica em `validation/placement/java/com/towerofentropy/validation/TemporaryDimensionQa.java`.

Para reverter, descarte as instâncias de teste e restaure os arquivos de código e dados da revisão anterior. Use uma cópia de save anterior para comparar as features. O terreno já gerado não é redesenhado no disco.

## Evidências de QA

A matriz final com Fantasy Foundation passou 130 verificações, incluindo oito saídas administrativas antes da derrota do Guardião, as seis capturas prioritárias, descarte dos diretórios, entrada distante, textura regional e o limiar do atalho. O roteiro colocava o contador em 99 e creditava um abate real. A amostragem mediu 0 de 25 colunas com fluido na superfície perto da entrada do pântano e da floresta ancestral. As medições são locais. O servidor registrou atraso de até 4.847 ms no roteiro de entradas e descartes sucessivos. Não houve benchmark comparativo de FPS. As suítes independentes passaram 60 casos de combate, 104 de rolamento e 43 de movimento. [Log da matriz](../.logs/dungeon-polish-release-qa.log)

Capturas em janela de 1280 × 720. [Pântano](../run-placement-qa/screenshots/polish-swamp.png) · [Floresta Ancestral](../run-placement-qa/screenshots/polish-ancestral_forest.png) · [Reino Fúngico](../run-placement-qa/screenshots/polish-fungal.png) · [Cristais](../run-placement-qa/screenshots/polish-crystal.png) · [Glacial](../run-placement-qa/screenshots/polish-glacial.png) · [Deserto](../run-placement-qa/screenshots/polish-desert.png) · [Espada e atalho](../run-placement-qa/screenshots/temporary-volcanic-qa.png)

O cliente habitual abriu com Fantasy Foundation em 34,184 s. O hash de `minecraft/run/options.txt` permaneceu igual e os saves originais ficaram fechados. A leitura visual e a pegada da espada aguardam aprovação manual. [Log da instância habitual](../.logs/dungeon-polish-release-normal.log)
