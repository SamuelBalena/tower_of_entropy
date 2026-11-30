# W001 — World Expansion

> Desde a W005.1, a criação padrão usa a geração consolidada. Os presets deste relatório são controles históricos disponíveis para QA. [Integração padrão](W005_1_WORLD_GENERATION_UNIFICATION.md)

## Ativação e reversão

Crie um mundo separado em **Um jogador → Criar novo mundo → Mundo → Tipo de mundo**. Selecione **Tower of Entropy — Expansão do Mundo**. Em inglês, o nome é **Tower of Entropy — World Expansion**. Em servidor novo com o mod, use `level-type=towerofentropy:world_expansion`.

Para voltar ao controle vanilla, crie outro mundo com o tipo **Normal**. Um save experimental guarda a referência às configurações W001. Mantenha o mod e seus recursos disponíveis para reabri-lo. A troca de preset em um save já utilizado não recalcula chunks existentes.

## Arquitetura encontrada

O módulo Forge usa o ID `towerofentropy` e empacota dados em `src/main/resources/data`. A tag legada de itens em `toe` coexiste com esse namespace principal. A inspeção não encontrou registros ou substituições de dimensões, biomas, estruturas ou geradores na produção, nem um vínculo do gerador com regiões, andares ou progressão. O QA gráfico já usa um cliente Forge isolado com Embeddium e Oculus.

## Geração

O preset `towerofentropy:world_expansion` seleciona o gerador nativo `minecraft:noise`. O Overworld usa um registro próprio de `noise_settings` baseado no Overworld de 1.20.1. Nether e End mantêm as entradas do preset Normal. Uma adição à tag `minecraft:normal` torna o preset selecionável.

| Parte | Implementação |
| --- | --- |
| Relevo regional | Ruído horizontal com octava inicial −10 e amplitudes 1, 0,42 e 0,12. A curva produz bacias rasas, faixas quase neutras e áreas elevadas mais largas. |
| Detalhe de cristas | Segundo ruído horizontal com octava inicial −8 e amplitudes 1 e 0,33. Sua contribuição se concentra nas regiões altas e cai de forma suave com a erosão. |
| Margens e água | A máscara continental zera a intervenção em continentalidade ≤ −0,15. A máscara de `ridges` zera a contribuição entre −0,06 e 0,06 para proteger a faixa de vales fluviais. As duas máscaras são splines contínuas. |
| Limite vertical | O deslocamento atua entre Y −24 e 248, com transições até Y 32 e a partir de Y 208. O Overworld mantém Y −64 a 319 e nível do mar 63. |
| Terreno e cavernas | A profundidade experimental alimenta a densidade inicial usada nas estimativas de superfície e o relevo que entra na composição vanilla de cavernas. A altura aproximada do deslocamento de profundidade em terra firme vai de −11 a +44 blocos antes das máscaras, do ruído 3D e da composição final. |

Os dois ruídos e o deslocamento horizontal usam cache nativo. O router mantém as entradas climáticas de bioma, inclusive a profundidade usada pelo seletor, e preserva as configurações de aquíferos, minérios, carvers, estruturas, vegetação e regras de superfície. O encontro de uma caverna ou estrutura com a superfície pode mudar onde o relevo muda. A proteção de rios é uma máscara de terreno e não uma simulação de drenagem.

### Extensão futura

O terreno é identificado pelo preset, pelas configurações de ruído e pelas funções em `density_function/terrain`. A seleção de biomas pode evoluir no `BiomeSource` sem substituir o gerador. Flora e geologia podem usar recursos de features e regras de superfície. Fauna pode usar tabelas de spawn dos biomas. Atmosfera pode continuar lendo os biomas produzidos, e cada dimensão tem sua própria entrada no preset. Um futuro Horizon LOD pode consumir os chunks gerados por essa interface vanilla.

## Referências

- **Tectonic** demonstrou como cadeias longas, picos de alturas variadas e cursos que atravessam relevo elevado podem organizar a exploração. A página indica MIT, e a versão 2.0 documenta os cuidados históricos com planícies e posicionamento de biomas. [Projeto](https://modrinth.com/datapack/tectonic) · [2.0 para 1.20.1](https://modrinth.com/datapack/tectonic/version/2.0)
- **Lithosphere** serviu de referência para a transição de costas para serras e para vales de rio abertos. A página descreve seus noise settings e a entrada de densidade final e indica ARR. A série 1.7 inclui versões para 1.20–1.20.4. [Projeto](https://modrinth.com/datapack/lithosphere) · [Versões](https://modrinth.com/datapack/lithosphere/versions)
- **Terralith** ilustrou como a geografia pode dar identidade à fantasia natural e como suas estruturas e biomas se relacionam com o relevo. Esses componentes pertencem a etapas futuras da W001. O projeto usa a Stardust Labs License. [Projeto](https://modrinth.com/datapack/terralith) · [Versões para 1.20.1](https://modrinth.com/datapack/terralith/versions?g=1.20.1)
- **Geophilic** mostrou o valor de aprofundar biomas vanilla e manter suas paletas e recursos reconhecíveis. Esse princípio orienta a separação de flora e terreno. A página indica ARR. [Projeto](https://modrinth.com/datapack/geophilic) · [2.0.0 para 1.20.1](https://modrinth.com/datapack/geophilic/version/2.0.0)

A implementação deriva do preset e dos dados nativos presentes no Minecraft 1.20.1. As referências externas foram consultadas para estudar as técnicas descritas pelos autores.

## QA

A galeria isolada em `validation/world-expansion` cria seis mundos com as seeds **42**, **123456789** e **−8675309**. O preset experimental e o Normal têm saves separados. Cada processo executa um mundo. Ele amostra a altura do piso do terreno em 1.089 colunas, repete uma amostra com outro `RandomState` da mesma seed e fotografa dois pontos. A execução experimental grava as posições que serão usadas no controle da mesma seed.

Use uma pasta de instância nova em `.logs`. Para reproduzir a parte visual, coloque nela uma cópia das preferências do Oculus e do ZIP do Fantasy Foundation. Use resolução em janela e registre as distâncias de renderização e simulação efetivas.

```powershell
$instance = '.logs/world-expansion-replay'
New-Item -ItemType Directory -Path $instance
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-user-home'
foreach ($trial in 0..7) {
    .\gradlew.bat --offline -I validation/s001/forge.init.gradle -I validation/world-expansion/forge.init.gradle runClient `
      -PtoeS001Standalone -PtoeS001Loader "-PtoeS001Bench=$instance" "-PtoeWorldTrial=$trial" -PtoeWorldCaptureTicks=220
    if ($LASTEXITCODE -ne 0) { throw "Falha no mundo de QA $trial" }
}
```

Os registros `TOE_WORLD_START`, `TOE_WORLD_TERRAIN` e `TOE_WORLD_VIEW` distinguem abertura do mundo, amostragem do gerador e prontidão de cinco chunks observados pelo cliente após o teleporte. Os números dessa última etapa incluem sincronização com o servidor integrado e renderização. Eles não equivalem ao custo isolado de geração de um chunk.

Os ensaios 6 e 7 criam outros dois saves para repetir a seed 42 e registram um percurso de voo de 400 blocos. `TOE_WORLD_TRAVERSE` mede os 240 blocos finais e registra por quantos ticks o chunk central estava disponível.

### Primeira rodada em janela

Minecraft 1.20.1, Forge 47.4.28, Embeddium 0.3.31, Oculus 1.8.0, Java 17, i5-10400F e GTX 1050 Ti. Framebuffer 1280×720, renderização 8 chunks, simulação 5, FOV 50 e Fantasy Foundation no Equilibrado.

| Seed | Maior altura amostrada, Normal → W001 | Abertura, Normal → W001 | Sondagem de alturas, Normal → W001 |
| --- | ---: | ---: | ---: |
| 42 | 171 → 166 | 29,71 → 31,95 s | 16,20 → 19,13 s |
| 123456789 | 169 → 178 | 29,70 → 29,94 s | 13,46 → 18,28 s |
| −8675309 | 190 → 183 | 27,50 → 28,39 s | 15,28 → 18,74 s |

A auditoria dos chunks completos encontrou minérios, `cave_air`, minas abandonadas, ruínas oceânicas, portais em ruínas e cidade ancestral. Chunks em estágios parciais registraram inícios de vilas de taiga, planície, deserto e savana em ambos os presets. A conferência do posicionamento de casas e caminhos em vilas completas permanece pendente.

A repetição da seed 42 em saves independentes produziu o mesmo digest de alturas para cada preset. No percurso final de 400 blocos com shader, ambos disponibilizaram o chunk central nos 120 ticks medidos. O Normal registrou 218,8 FPS médios, P95 de 6,86 ms e 9,68 MSPT. O W001 registrou 220,8 FPS médios, P95 de 6,73 ms e 8,94 MSPT. No diagnóstico sem shader, o P95 foi de 1,74 ms no Normal e 1,45 ms no W001. Esses resultados são amostras curtas de cada configuração. As leituras de CPU, heap, FPS e timings da primeira matriz ficam em `.logs/world-expansion/metrics.csv`. Os logs `shader-gallery-*.log` e `no-shader-*.log` registram as rodadas panorâmicas.

As primeiras capturas variaram de altura até o ajuste da câmera de QA, e algumas vistas amplas mostram chunks ainda sem malha renderizada. A galeria final da seed 42 repete a posição, orientação e espera de 220 ticks por vista, com e sem o Fantasy Foundation. As capturas estão em `.logs/world-expansion/shader-gallery/screenshots` e `.logs/world-expansion/no-shader/screenshots`. Os mapas SVG representam os dados de altura dos chunks salvos.

A sondagem de alturas inclui consultas auxiliares para margens, limites locais e determinismo e não mede geração por chunk. O custo isolado por chunk, a navegação a pé e a revisão manual das paisagens permanecem verificações para a aprovação.
