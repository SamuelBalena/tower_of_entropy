# W003 — Color Lock

> Desde a W005.1, a criação padrão usa a geração consolidada. Os presets deste relatório são controles históricos disponíveis para QA. [Integração padrão](W005_1_WORLD_GENERATION_UNIFICATION.md)

O refinamento anterior preservava manchas verdes de propósito. A feature de decoração pulava cerca de um quarto das manchas, alcançava quatro tipos de folhas em biomas listados e examinava até 18 blocos por coluna. As árvores vanilla restantes ainda dominavam alguns trechos, e a galeria reservava um carvalho verde. O tint de bioma não era a origem da cor das copas personalizadas.

O Color Lock troca a folhagem vanilla no momento em que a geração a deposita no Overworld do preset W003. O jogo continua posicionando as árvores vanilla e os 12 modelos W003, com os mesmos troncos, galhos, copas e raízes. A troca mantém as propriedades de distância ao tronco, persistência e água. Funciona também em folhas depositadas por árvores que atravessam a fronteira do chunk. A seleção é calculada por seed, bioma e manchas de aproximadamente 38 blocos.

| Composição | Paleta de copa |
| --- | --- |
| Floresta escura | Grafite, violeta, magenta e lilás |
| Taigas e regiões frias | Azul, ciano, pérola e lilás |
| Demais regiões do Overworld W003 | Pérola, rosa, dourado, laranja e vermelho |

O carvalho antes verde na galeria recebe folhas rosas. A antiga folhagem turquesa mudou para um tom mais azulado. A integração de vento, sombras e recorte do Fantasy Foundation segue pelo mapeamento das folhas já registrado. Grama, musgo, trepadeiras e cobertura baixa permanecem disponíveis.

## Teste manual

Inicie o Minecraft por `runClient` e **crie um mundo novo** com **Fundação de Árvores (W003)**. Na seed 42, a vista de referência fica em X 154, Y 100, Z 46. Use `/toe_tree_gallery` em um mundo plano descartável, em Criativo com comandos. A galeria continua com seis famílias e dois exemplares por família.

Chunks que já foram gravados continuam com seus blocos. A trava cobre a geração em chunks novos do preset W003. Árvores plantadas manualmente por mudas vanilla seguem a mecânica normal de crescimento. Os presets Normal, W001 e W001.1 usam seu caminho de geração habitual.

## Validação natural

Na seed 42, os 1057 chunks completos gravados somaram 232.041 blocos de folhas das paletas W003 e zero blocos de folhas vanilla. No recorte de 25 chunks da vista de referência, a versão anterior tinha 1126 blocos de folhas vanilla de 14.755. O Color Lock tinha zero em 14.446. Esses números descrevem os chunks auditados.

A inspeção das 11 texturas não encontrou pixels opacos em que o canal verde superasse os dois outros canais. A comparação dos 12 modelos configurados encontrou mudanças apenas no fornecedor de folhas do carvalho antes verde. [Auditoria de chunks](../.logs/color-lock/canopy.jsonl)

No controle da W001.1, os 1033 chunks completos somaram 212.342 blocos de folhas vanilla e zero folhas W003. O JSON de terreno da W001.1 conservou o mesmo hash. [Auditoria de controle](../.logs/color-lock/control-canopy.jsonl)

## Desempenho

GTX 1050 Ti, janela real de 1280×720, com o mesmo shader e configurações de cliente. Cada variante teve cerca de 18 s de medição. O panorama usa a mesma posição e o mesmo horário do dia em cópias da seed 42.

| Cena | FPS anterior → Color Lock | 1% low | Médio / P95 / P99 anterior, ms | Médio / P95 / P99 Color Lock, ms |
| --- | ---: | ---: | ---: | ---: |
| Floresta natural | 55,2 → 55,1 | 35,2 → 36,3 | 18,11 / 20,25 / 21,45 | 18,16 / 20,54 / 21,44 |
| Galeria | 118,2 → 118,6 | 83,9 → 82,8 | 8,46 / 9,75 / 10,50 | 8,43 / 9,88 / 10,67 |

A abertura de um mundo novo com Color Lock levou 34,2 s no ensaio. A referência histórica da W003 refinada levou 36,6 s. Esses tempos incluem geração de spawn e entrada no mundo. [Floresta anterior](../.logs/color-lock/forest-before.log) · [Floresta Color Lock](../.logs/color-lock/forest-after.log)

A galeria voltou a criar os 12 exemplares e ficou próxima do limite de 120 FPS nos dois lados. O cliente habitual iniciou com o Fantasy Foundation, Oculus, Embeddium e Polymesh. [Capturas da floresta e da galeria](../.logs/color-lock/compare.html) · [Inicialização jogável](../.logs/color-lock/playable.log)

O empacotamento passou em `jar` e `reobfJar`. [Log do build](../.logs/color-lock/jar.log)

## Arquivos

- `ForestPalette.java`, `TreeFoundation.java`, `coremods/w003_color_lock.js` e `META-INF/coremods.json` aplicam a troca durante o worldgen.
- Saíram a feature de varredura `ForestPaletteFeature.java` e seus registros de feature, modificador de bioma e tags de ativação.
- `natural_oak_0.json` troca só o fornecedor de folhas. `teal_leaves.png` e `bake-refinement.cjs` trocam a cor turquesa.
- `validation/tree-sky/` registra os testes em saves descartáveis. A versão anterior dos recursos de geração está em `.logs/color-lock/baseline/`.
