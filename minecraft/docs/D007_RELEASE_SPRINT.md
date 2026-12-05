# D007, ART006 e UI005

## Cliente habitual

O `runClient` usa `minecraft/run`. As implementações estão em `src/main/java` e usam o mesmo pipeline de recursos gerados do Polymesh R3 nas duas instâncias. O diretório `validation/placement/java` entra com `-PtoePlacementTest` e contém apenas ferramentas e cenários de QA. A ausência anterior de silhuetas vinha do uso das mesmas malhas de armadura vanilla para todas as classes. O QA anterior conferia a armadura equipada e o layer R3, sem distinguir a geometria por classe.

## Indicadores

`MobHealthBars` desenha as barras em um passe do mundo com seu próprio buffer. Antes, o desenho dependia do pós-render da criatura e o raio de visibilidade terminava nos olhos. Agora o passe filtra distância e enquadramento, mede oclusão até a região superior do modelo e consulta a vida real mesmo antes de receber o nível RPG. Dragão e Wither continuam com seus indicadores próprios. Jogadores, suportes e entidades decorativas ficam fora do indicador de criaturas.

O comando administrativo `/toe mob inspect` seleciona a criatura na direção do olhar ou a mais próxima em até 12 blocos. Mostra tipo, UUID, vida, nível, raridade, variante e a elegibilidade avaliada pelo servidor. A oclusão nesse diagnóstico é medida a partir dos olhos do jogador. O indicador no cliente considera a câmera e as preferências do HUD.

## Armaduras

`R3Armor.java` seleciona a silhueta pelo vínculo persistido do item. O Guerreiro tem placas, ombreiras e grevas. O Arqueiro tem aba, capuz curto, braçadeiras e bolsa. O Mago tem capuz aberto, punhos, manto e painéis inferiores. Cada silhueta usa os cinco materiais e quatro slots. As peças são ligadas aos mesmos nós e anéis de dobra do R3. A camada de armadura vanilla continua fornecendo o material, corante, ornamento e brilho de encantamento.

Usei geometria original nesta revisão. O artefato Forge do Medieval Armory inclui mudanças de velocidade para armaduras vanilla. O Immersive Armors possui uma distribuição Forge 1.20.1 própria. Ambos ficaram como referências, sem dependência de armadura adicional. [Medieval Armory](https://www.curseforge.com/minecraft/mc-mods/medieval-armory-armor-classes/files/8434200) · [Immersive Armors Forge](https://modrinth.com/mod/immersive-armors/version/Ivcp8xyi)

## Interfaces

Edite `ArcaneTheme.java` para ajustar os tokens de fundo, painel, slot, seleção, borda e texto. `ArcaneGraphics.java` e `ArcaneSkin.java` aplicam os mesmos tokens ao HUD, hotbar, slots, inventário, mapa e telas de classe. O seletor de dificuldade usa os mesmos componentes e a cor dos tooltips segue a paleta com a opção correspondente do HUD. As cores funcionais continuam definidas separadamente.

`ThemedContainers.java` usa os menus e a interação nativos para baús, barris, baú do Ender, shulkers, funis, dispensadores, ejetores e bancada. Fornalha, alto-forno e defumador usam os dados reais do menu para mostrar combustível e cozimento. A bancada e as fornalhas mantêm o livro de receitas.

## Teste manual e reversão

Na pasta `minecraft`, rode `.\scripts\gradle.ps1 runClient --offline`. Use uma cópia ou um mundo descartável para testar uma armadura vinculada à sua classe, aproximar-se de criaturas e abrir inventário, baú, bancada e fornalha. Com permissões de administrador, use `/toe mob inspect` e `/toe dungeon enter glacial` para testar o diagnóstico e o seletor.

Para reverter, feche o cliente e restaure os arquivos de renderização e tema desta revisão a partir de uma cópia anterior. As peças vestidas continuam sendo os mesmos itens e vínculos de classe. A revisão mantém a persistência existente e não adiciona IDs de equipamento ao save.

## Resultados

- `.logs/d007-gallery-complete.log` registrou 126 tipos no registry. A galeria instanciou 80 tipos de entidades vivas e classificou 77 como elegíveis. No teste visual, as 23 criaturas amostradas exibiram indicadores e a vaca atrás da parede foi ocultada. O comando de diagnóstico identificou a oclusão no mesmo cenário.
- A galeria confirmou as quatro peças equipadas e o passe R3 nos 15 conjuntos. Também confirmou o tema no baú, na bancada e no seletor de dificuldade, além de combustível e cozimento ativos nas três fornalhas. As capturas ficam em `run-placement-qa/screenshots/d007-*.png`.
- Em janela com framebuffer de 1280 × 720 e GTX 1050 Ti, com Fantasy Foundation ativo, 1.395 quadros tiveram média de 16,96 ms, p95 de 21,39 ms e p99 de 29,24 ms. A medição inclui cenas diferentes e o limite de quadros do QA. Falta uma comparação controlada com a revisão anterior.
- O minimapa usa textura de 144 × 144 com área útil de 128 × 128. O cache agregado da instância de QA tinha 4.904.441 bytes na medição. A paleta dá contraste de 9,35:1 para texto principal sobre painel e 5,80:1 para texto secundário sobre painel.
- Passaram 60 verificações isoladas de combate, 109 de rolamento e 43 de movimento. A validação de equipamentos continua usando os índices de inventário arma 5, ferramentas 6–9, mochila 35 e mão secundária 40. No menu, arma 41, mão secundária 45 e asas 49.
- A regressão `.logs/d007-regression-final.log` passou 63 verificações com personagem novo. Incluiu concessão inicial, visualizações de crafting das 60 peças, colocação, coleta, abertura de baú e Elytra.
- A reabertura de `External Migration QA` passou 26 verificações e confirmou a mochila e a lanterna existentes. O log está em `.logs/d007-migration.log`.
- O comando habitual abriu `minecraft/run` sem as flags de QA. Carregou o Fantasy Foundation e os modelos R3 com braços normais e finos. A compilação normal continha `R3Armor`, `MobHealthBars` e `ThemedContainers`, enquanto a galeria ficou fora. Nenhum save pessoal foi aberto. O hash de `options.txt` e os valores de configuração do Oculus permaneceram iguais. O log está em `.logs/d007-normal-client.log`.

Continuam pendentes o passe de arte da mochila e do cinturão externos, os menus principais, as demais bancadas e interfaces vanilla, a validação das armaduras em todos os movimentos e o terceiro ataque leve. O tipo de malha usado por criaturas humanoides continua sendo o do seu renderer de entidades. A aprovação visual do desenvolvedor permanece pendente.
