# Spawn e Guardião Vulcânico

Os biomas de dungeon usam spawn vanilla com peso e grupos definidos nos arquivos de bioma. A lista de permissão do tema também filtra a entrada de entidades do tipo `Mob` em um nível temporário. Nas Terras Vulcânicas, a lista inclui cubos de magma, zumbis, esqueletos e aranhas. Jogadores, itens, efeitos e projéteis ficam fora desse filtro. [Catálogo atual](D002_D004_W009_DUNGEON_CATALOG.md)

O Guardião é um magma cube persistente com UUID próprio. O arquivo do tema configura tamanho, vida e dano. A barra de boss aparece para jogadores próximos da arena. A derrota fica associada ao UUID do Guardião, portanto a divisão em magma cubes menores não reabre a saída.
