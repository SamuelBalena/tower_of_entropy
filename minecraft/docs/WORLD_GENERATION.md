# Geração vulcânica

`NoiseBasedChunkGenerator` usa os roteadores de densidade Overworld ou Amplified, regras de superfície próprias e uma única entrada de bioma via `FixedBiomeSource`. O tema define o fluido, a superfície, as formações subterrâneas e a população. Os quatro biomas do protótipo continuam registrados para permitir reabrir instâncias antigas. [Catálogo atual](D002_D004_W009_DUNGEON_CATALOG.md)

A versão 1.0.0.5 do Infiniverse usa um parâmetro derivado do Overworld. A integração do Tower também ajusta `ServerLevel.getSeed`, pois é esse método que `ChunkMap` consulta ao construir o `RandomState` e o estado das estruturas. A seed do gerenciador de biomas é inicializada no construtor para corresponder à seed enviada ao cliente.

A borda fica em 1.000 × 1.000 blocos, separada da borda do Overworld. Dependências internas do gerador e a distância de visão podem produzir chunks auxiliares fora da borda. A geração ocorre sob demanda. A criação de estruturas temáticas adicionais e um limite mensurável para a margem técnica estão pendentes.
