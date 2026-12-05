# Arquitetura das dimensões temporárias

O subsistema fica em `com.towerofentropy.dimensions`. `DimensionTheme` carrega e valida a configuração do datapack. `InfiniverseBackend` concentra a integração com a API pública e as correções específicas da versão 1.0.0.5. `TemporaryDimensions` controla as transições de ciclo de vida. `InstanceStorage` mantém o registro de recuperação e valida os caminhos. `VolcanicArena` prepara o ponto de entrada e o Guardião. `DimensionPortals` registra os blocos de acesso.

O Forge executa criação, teletransporte e mudança de estado na thread do servidor. A exclusão em disco usa uma tarefa assíncrona depois da confirmação de fechamento. O protótipo usa Forge 47.4.28, Minecraft 1.20.1, Java 17 e [Infiniverse 1.0.0.5, licença MIT](https://www.curseforge.com/minecraft/mc-mods/infiniverse/files/4597298). O binário baixado fica no cache de dependências do projeto. [Fonte do release](https://github.com/Commoble/infiniverse/tree/v1.20.1-1.0.0.5)
