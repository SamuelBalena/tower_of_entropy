# W002 — Retirada da instância jogável

O teste manual reprovou a adoção do Distant Horizons pelo custo de desempenho e pelo baixo benefício visual percebido. O `runClient` voltou a carregar Embeddium e Oculus pelo fluxo habitual e a selecionar o ZIP Fantasy Foundation. O script Gradle ativo deixou de aplicar a integração Horizon.

O ZIP Horizon, suas preferências de shader, os scripts de instalação, o TOML e a seleção anterior do Oculus ficam em `.logs/tree-sky/baseline/`. O JAR verificado está no cache local de downloads. As fontes, os registros W002 e o roteiro de laboratório continuam em `validation/horizon-lod/` e `.logs/horizon-lod/`. Os caches vinculados a saves foram preservados.

- `gradle/run-client-shaders.gradle` segue como entrada gráfica do cliente, com a integração Horizon retirada.
- `gradle/run-client-horizon.gradle`, `gradle/distant-horizons-defaults.toml` e `scripts/install-run-client-horizon.ps1` foram arquivados.
- `run/config/DistantHorizons.toml`, o ZIP Horizon e o arquivo de opções desse ZIP saíram das pastas ativas. `run/config/oculus.properties` voltou a selecionar Fantasy Foundation.

As mudanças de terreno e de shader das frentes W003 e S007 são independentes da retirada do DH.

O teste do `runClient` em `minecraft/run` confirmou DH ausente e Embeddium, Oculus e Polymesh carregados. O Oculus abriu o ZIP atualizado do Fantasy Foundation. O teste encerrou no menu e os mundos jogáveis permaneceram intactos. [Log do cliente jogável](../.logs/tree-sky/playable.log)

Uma cópia descartável de um mundo W001.1 anterior abriu e foi salva com a pilha atual. Os presets W001 e W001.1 estavam registrados junto à W003. [Log da reabertura](../.logs/tree-sky/existing-w0011.log)

O roteiro de regressão do renderizador Classic passou com Polymesh e Oculus, usando o ZIP atual e uma cópia de QA. [Log de regressão R3](../.logs/tree-sky/r3-regression.log)

Na comparação em janela de 1280×720, o ZIP anterior e o preset Equilibrado foram usados nos dois lados. Na referência, a renderização e a geração do DH estavam desligadas e o mod continuava carregado.

| Cena | FPS com DH inativo → sem mod | 1% low | Quadro médio / P95 / P99 com DH inativo, ms | Quadro médio / P95 / P99 sem mod, ms | Pico de VRAM global |
| --- | ---: | ---: | ---: | ---: | ---: |
| Céu estrelado | 154,2 → 166,3 | 102,3 → 126,3 | 6,48 / 8,07 / 8,80 | 6,01 / 7,08 / 7,70 | 1399 → 1360 MiB |
| Floresta ao amanhecer | 77,1 → 87,8 | 54,0 → 74,0 | 12,98 / 14,87 / 15,82 | 11,39 / 12,73 / 13,22 | 1469 → 1424 MiB |

As diferenças foram observadas em uma execução por variante, com 360 ticks de medição por cena. [Dados brutos](../.logs/tree-sky/benchmarks.csv)
