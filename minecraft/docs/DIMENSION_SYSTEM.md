# Dimensão vulcânica

O catálogo expandido inclui 15 temas com portais próprios. [Catálogo e comandos atuais](D002_D004_W009_DUNGEON_CATALOG.md)

Na pasta `minecraft`, rode `.\scripts\gradle.ps1 runClient --offline`. Para preparar a dependência em outra máquina, use `.\scripts\install-external-mods.ps1` com rede disponível antes da primeira compilação offline. O mesmo artefato pode ser obtido pelo repositório CurseMaven na compilação online.

Em um mundo descartável com dificuldade Fácil ou superior, fabrique o Portal Vulcânico numa bancada. Coloque obsidiana nos quatro cantos, obsidiana chorona nas quatro bordas e um bloco de magma no meio. Coloque o bloco e clique nele com o botão direito no Overworld. Explore a partir da plataforma de chegada, derrote o Guardião Vulcânico e use a Saída Vulcânica que aparece na arena. O retorno tenta a posição de origem e procura uma superfície segura perto do spawn se ela estiver bloqueada.

Administradores podem usar `/dungeon create volcanic`, `/dungeon list`, `/dungeon info <uuid>`, `/dungeon enter <uuid>`, `/dungeon exit` e `/dungeon destroy <uuid>`. A destruição exige instância vazia. A saída administrativa permite sair antes de derrotar o Guardião.

Até quatro instâncias podem coexistir. O UUID determina a seed e o ID de registro. A visita começa após a preparação de um ponto de chegada e de uma arena, usando o terreno ao redor. O estado de derrota é individual por instância.
