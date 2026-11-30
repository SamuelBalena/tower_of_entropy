# W002 — Horizon LOD

A integração foi reprovada para adoção no cliente habitual. Este documento preserva a pesquisa e os resultados de QA. [Registro de retirada](W002_RETIREMENT.md)

Experimento de renderização distante em instâncias de QA descartáveis, com mundos novos da W001.1. O perfil padrão permanece disponível sem Distant Horizons. A geração de terreno do Overworld continua sob o controle do preset escolhido na criação do mundo.

## Matriz técnica

| Componente | Versão de QA |
| --- | --- |
| Minecraft Java Edition | 1.20.1 |
| Forge | 47.4.28 |
| Java | Microsoft OpenJDK 17.0.20.1 amd64 |
| Embeddium | 0.3.31 |
| Oculus | 1.8.0 |
| GPU e API do driver | GeForce GTX 1050 Ti, OpenGL 4.6 |
| Distant Horizons | 3.3.2, arquivo oficial para Forge 1.20.1 |

O artefato foi escolhido pela disponibilidade para esta versão do Forge, bytecode Java 17 e correção de profundidade do framebuffer para Oculus descrita na release. A licença indicada é LGPL-3.0-only. O JAR é obtido de fonte oficial e guardado no diretório local ignorado pelo Git. Voxy não oferece um artefato para Forge 1.20.1. [Release oficial do Distant Horizons](https://modrinth.com/mod/distanthorizons/version/YftyOfg5) · [Voxy](https://modrinth.com/mod/voxy)

A documentação de Iris descreve os programas `dh_terrain`, `dh_water` e `dh_shadow`, texturas de profundidade e matrizes de projeção próprias. A disponibilidade no Oculus depende da versão e deve ser comprovada em runtime antes de alterar a composição do shader. [Referência de integração DH com Iris](https://shaders.properties/current/reference/mod-support/distant_horizons/)

## Ativação e reversão

Use PowerShell na pasta `minecraft`. Baixe o JAR da release vinculada acima, mantenha o nome `distanthorizons-3.3.2.jar` e compare o SHA-256 com `84d1477e04eacf61142dde72b5fcfa9f4e0e7ea673753d157f3f5b175155a8d8`. O init Gradle também verifica esse hash antes de carregar o arquivo.

```powershell
.\validation\horizon-lod\smoke.ps1 -Artifact '.logs/horizon-lod/artifacts/distanthorizons-3.3.2.jar' -Reference '.logs/world-expansion/windowed' -RunRoot '.logs/horizon-lod/replay'
```

O diretório de referência fornece `options.txt` e `viewpoints-42.csv` do QA W001. O launcher usa o cache Gradle local e cria uma instância nova por combinação. Cada uma tem logs, configurações, capturas, saves e cache LOD próprios. Use outro `RunRoot` para repetir uma série com cache frio. Para encerrar o experimento, volte a executar o projeto pelo launcher habitual, sem o init `validation/horizon-lod/forge.init.gradle`. Dentro de uma instância experimental nova, use a opção de renderização no menu do DH para desativar o LOD e selecione o ZIP original do Fantasy Foundation nas opções do Oculus. Mantenha caches distintos para cada versão da geração.

O ensaio inicial fixa 8 chunks normais, 5 de simulação, janela de 1280×720 e raio LOD configurado em 32 chunks. `MINIMAL_IMPACT` limita a carga de trabalho do DH e `DISABLED` desliga a geração distante em segundo plano. Nesse ensaio o cache vem da exploração normal. O valor configurado para a distância LOD não comprova que existam dados renderizáveis em todo o raio. Nas instâncias novas, o launcher final configura o DH para renderizar apenas no Overworld, usa o céu do pipeline existente e deixa as opções gráficas do Minecraft sob controle do perfil. Os benchmarks listados visitaram somente o Overworld e usaram a configuração anterior, com o padrão de dimensões e nuvens do DH.

## Integração com o Fantasy Foundation

O Oculus 1.8.0 carregou os eventos de integração do DH 3.3.2, que registrou suporte parcial. A opção `-Stage Fantasy` aplica os passes experimentais `dh_terrain` e `dh_water` a uma cópia do ZIP aprovado. Os passes usam posição, cor, normal e luz dos vértices LOD. O terreno distante acompanha a luz solar e a neblina atmosférica. A água usa a transparência dos dados LOD e uma aproximação de reflexão do céu. As cores seguem pela composição do shader. O teste usa o fornecimento de matrizes de vértice do Oculus. A cópia mantém o shader original como fonte, com os dois passes da W002 e bibliotecas no overlay.

O Oculus inclui a macro `DISTANT_HORIZONS` e os samplers `dhDepthTex`, `dhDepthTex0` e `dhDepthTex1`. A W002 usa os shaders de terreno e água e deixa a junção por profundidade no caminho de integração de Oculus e DH. O primeiro voo com a cópia do shader completou e salvou o mundo, com lacunas visíveis na captura. Para o teste com cache reaberto, a leitura de luz passou a usar os centros normalizados dos texels que o Oculus fornece a `gl_MultiTexCoord2`. A revisão seguinte aproximou a água distante da cor de espalhamento do shader próximo usando o identificador de material do DH.

## Ensaios em janela

As três combinações sem shaders ativos concluíram a rota de voo de 400 blocos e salvaram o mundo. Em cada uma, o chunk central estava presente nos 120 ticks medidos. Com Forge puro, o DH inicializou o contexto de renderização LOD em OpenGL 4.6.0, driver NVIDIA 582.28. O DH também registrou aviso sobre o coletor G1 e o servidor integrado registrou atrasos ao entrar em regiões novas.

| Combinação de inicialização | FPS médio no voo | P95, ms | MSPT ao fim |
| --- | ---: | ---: | ---: |
| Forge + DH | 404 | 3,90 | 10,80 |
| Forge + Embeddium + DH | 457 | 3,49 | 11,68 |
| Forge + Embeddium + Oculus + DH, shader desligado | 380 | 3,91 | 12,06 |

A série de desempenho mantém 8 chunks normais, 5 de simulação, janela fixa, seed 42 e rota idêntica. Para reproduzir os casos com mundo novo, use `-Stage Baseline` para Embeddium sem DH e `-Stage Embeddium -GenerateLod -Radius 32` para ativar DH com geração de superfície. Repita em raízes separadas para 64 e 128. Use `-Reopen` na mesma raiz para reexecutar com o save e o cache existentes. A geração continua ativa ao reabrir um save cuja configuração original a habilitou, então a segunda execução inclui leitura e possíveis atualizações do cache.

`-GpuTelemetry` amostra uso e VRAM globais da placa NVIDIA a cada segundo. O log `TOE_WORLD_FRAMETIME` registra tempo médio, P99, média dos 1% de quadros mais lentos convertida em FPS, CPU do processo em equivalentes de núcleos, heap JVM em uso e TPS estimado pelo MSPT. `TOE_WORLD_TRAVERSE` registra FPS médio, P95, MSPT e presença do chunk central. O trecho medido é de 240 blocos. O CSV de cache inclui tamanhos SQLite por dimensão depois de fechar o jogo.

| Ensaio de voo, 1280×720 | FPS | 1% low | Média / P95 / P99, ms | CPU, núcleos | Heap, MiB | GPU média / VRAM pico | MSPT | Cache Overworld |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Embeddium, sem DH | 1381 | 305 | 0,72 / 1,30 / 2,05 | 5,38 | 818 | 26% / 1152 MiB | 8,89 | — |
| Embeddium + DH 32, frio | 405 | 105 | 2,47 / 3,61 / 4,61 | 8,60 | 1410 | 38% / 1224 MiB | 8,36 | 4,65 MiB |
| Embeddium + DH 64, frio | 353 | 97 | 2,84 / 4,12 / 5,08 | 6,94 | 1323 | 36% / 1203 MiB | 11,14 | 4,23 MiB |
| Embeddium + DH 128, frio | 352 | 96 | 2,84 / 3,87 / 4,56 | 7,72 | 1342 | 32% / 1218 MiB | 10,46 | 4,55 MiB |
| Embeddium + DH 32, reaberto | 281 | 86 | 3,56 / 4,95 / 6,10 | 9,19 | 1700 | 44% / 1289 MiB | 12,70 | 6,25 MiB |
| Fantasy Foundation, sem DH | 222 | 53 | 4,50 / 6,48 / 8,29 | 4,91 | 924 | 87% / 1350 MiB | 7,43 | — |
| Fantasy Foundation + DH 32, frio, overlay inicial | 221 | 60 | 4,53 / 6,47 / 9,59 | 7,54 | 1301 | — | 9,56 | 4,52 MiB |
| Fantasy Foundation + DH 32, frio, overlay final | 212 | 52 | 4,72 / 6,77 / 8,18 | 7,94 | 1394 | 89% / 1297 MiB | 11,24 | 4,56 MiB |
| Fantasy Foundation + DH 64, frio, overlay final | 213 | 53 | 4,69 / 6,57 / 8,05 | 7,77 | 1045 | 93% / 1290 MiB | 12,37 | 4,45 MiB |
| Fantasy Foundation + DH 128, frio, overlay final | 213 | 65 | 4,70 / 6,79 / 8,10 | 7,84 | 1474 | 95% / 1287 MiB | 10,26 | 4,52 MiB |
| Fantasy Foundation + DH 32, reaberto, overlay final | 176 | 55 | 5,69 / 7,78 / 10,58 | 7,68 | 988 | 86% / 1472 MiB | 12,56 | 8,93 MiB |

Foram 120/120 ticks de disponibilidade do chunk central nesses voos. O TPS estimado no fim foi 20, com alertas de atraso do servidor durante a carga inicial. O tempo até entrar no mundo ficou em 31,8 s sem DH, 35,2–36,5 s nos três raios sem shader e 15,5 s ao reabrir o raio 32. Com shader, o mundo novo sem DH abriu em 32,4 s, a primeira execução fria com raio 32 levou 38,7 s e a reabertura com o overlay final levou 13,2 s. O trecho cronometrado dura cerca de 6 s, com pouca geometria visível em alguns quadros frios. Os dados medem o custo conjunto de exploração, construção e desenho naquele trecho. O processo com o overlay final e cache reaberto ocupou 2209 MiB de memória residente na amostra de voo. Cobertura integral e custo isolado por chunk exigem medições adicionais. Os dados brutos estão em `.logs/horizon-lod/flight.csv` e nos logs de cada instância.

Na sessão reaberta sem shader, o DH recuperou o cache. A captura mostra silhuetas distantes e uma faixa pontilhada na transição da água. O mundo abriu mais rápido e o voo teve FPS menor, compatível com mais geometria disponível e geração de superfície ainda ativa. A captura fica em `.logs/horizon-lod/benchmark-32/Embeddium/screenshots/refined-42-reopened-waterside.png`.

Para avaliar o horizonte com a câmera de QA mais próxima da horizontal e mais tempo parado, use `-Panorama -CaptureTicks 480`. Os modos `FantasyBaseline` e `Fantasy` carregam, respectivamente, o ZIP original e a cópia com os passes LOD. Os logs e imagens ficam em `.logs/horizon-lod`.

Em `.logs/horizon-lod/compare.html`, a margem oposta do vale e o penhasco da direita aparecem com o DH. No cache reaberto com o overlay final, o tom da água distante fica mais próximo do material próximo, com um contorno geométrico ainda visível na emenda. A captura confirma o ganho de alcance nesse ponto da seed 42. O cache cresceu ao longo das reaberturas e a comparação visual inclui diferenças de cobertura. A aprovação depende de revisão em movimento e em outras condições de iluminação.

Nos dois enquadramentos mantidos por 480 ticks após a chegada dos chunks de referência, a média sem DH e com DH 32 reaberto foi 143 / 124 FPS na montanha e 168 / 101 FPS no vale. O P95 foi 11,58 / 11,75 ms na montanha e 10,86 / 13,97 ms no vale. Essas janelas incluem o deslocamento de câmera até as vistas e a montagem do terreno. O residente medido com DH foi de 2250 MiB na montanha e 2063 MiB no vale.

Para testes na GTX 1050 Ti, o ponto de partida é 8 chunks normais, 32 de LOD e `MINIMAL_IMPACT`. A qualidade permaneceu média nos eixos horizontal e vertical em toda a série. Os raios 64 e 128 são pontos de comparação. Os perfis completos com qualidade variável e a combinação de 12 chunks normais com 128 de LOD ainda precisam de validação visual e ensaios de duração maior.

Os três raios frios com o overlay final ficaram entre 212 e 213 FPS no voo curto, com 1831–2369 MiB de memória residente. Em cada execução, o cache Overworld tinha cerca de 4,5 MiB ao fechar. Os resultados refletem uma cobertura parcial durante a exploração e não permitem concluir que os raios tenham o mesmo custo após preencher toda a área.

## Pilha completa e aprovação

O modo `FullR3` executa o laboratório existente de Polymesh R3 no projeto completo, com uma cópia descartável de um save W001.1 passado em `-R3Save`. O primeiro ensaio parou em `processResources` porque o R3 legado e os recursos oficiais fornecem tabelas distintas no mesmo caminho `r3-poses.json`. A correção no init da W002 preserva a tabela correspondente às malhas desse laboratório e inclui os demais recursos oficiais. A revisão automática de autorização impediu executar a nova tentativa devido ao limite de uso. O resultado da pilha completa permanece pendente.

A W002 fica disponível para QA opcional. A emenda da água, a travessia a pé, a iluminação ao longo do dia e o comportamento da pilha completa ainda precisam de validação para adoção.

## Arquivos da W002

- `validation/horizon-lod/forge.init.gradle` adiciona o JAR verificado só ao runtime experimental.
- `validation/horizon-lod/smoke.ps1` executa a matriz em diretórios separados e reabre a mesma instância para a medição de cache.
- `validation/horizon-lod/shaders/` contém o overlay opcional do Fantasy Foundation.
- `validation/world-expansion/` fornece o gerador de casos, capturas e medições de quadros.
- Este relatório e o link correspondente no README.
