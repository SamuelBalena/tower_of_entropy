# Armazenamento e descarte

Os níveis usam Anvil. O registro mínimo fica no `SavedData` do Overworld e as coordenadas de retorno ficam no NBT do jogador. A abertura de um save reconcilia os registros conhecidos com as dimensões carregadas pelo Forge. Quando uma dimensão tiver jogadores, o subsistema mantém o nível carregado.

Após uma saída final ou o período configurado de abandono, o Tower solicita o desregistro ao Infiniverse. Confirma a ausência do nível e do `LevelStem` antes de chamar `ServerLevel.close()`. A fase assíncrona de limpeza só opera quando o `level.dat` confirma que o registro saiu. O alvo precisa coincidir com o diretório Anvil de um UUID registrado em `dimensions/towerofentropy/temporary`. Entradas simbólicas, caminhos desconhecidos e falhas de fechamento impedem a exclusão.

Para reverter em QA, use um backup anterior à criação das instâncias. Em um save que já conteve o recurso, saia das instâncias e aguarde o descarte dos UUIDs em `/dungeon list` antes de retirar o código e a dependência. Nunca remova o diretório completo de dimensões.
