# Equipamento por classe, arsenal e modelos 3D

Na pasta `minecraft`, rode `.\scripts\gradle.ps1 runClient --offline`. Use um mundo descartável para escolher uma classe e fabricar seu equipamento. As receitas de armadura continuam sendo as do Minecraft. O servidor atribui a classe antes de publicar o resultado da bancada ou da ferraria. A identificação fica em `TowerEquipmentClass` no NBT da armadura, junto com os dados vanilla. O nome traduzido inclui a classe quando a peça ainda usa o nome padrão.

Há vinte combinações de material e slot por classe, em couro, ferro, ouro, diamante e netherita. Cota de malha e casco de tartaruga também recebem identificação ao serem equipados. As peças ainda usam a geometria, textura e ícone vanilla pelo caminho existente de Polymesh R3. Os modelos próprios dos quinze conjuntos ainda estão pendentes.

Armaduras equipadas de saves antigos recebem a classe atual se estiverem sem marca. Itens incompatíveis nos slots de equipamento vão para a fila persistente do personagem e voltam ao armazenamento quando há espaço. As leituras dos slots no servidor excluem equipamentos incompatíveis do uso e dos atributos. Os índices continuam iguais. O slot de arma usa o índice nativo 5, a mochila usa 35, armadura usa 36–39 e mão secundária usa 40. A recuperação ainda precisa de um reteste com inventário cheio e cópia de save preexistente.

| Arma | Classe | Receita e uso |
| --- | --- | --- |
| Machado pesado de ferro | Guerreiro | Ferro e gravetos na bancada. Use o slot de arma e saque com Tab. O golpe usa o clipe pesado provisório e oculta o escudo enquanto sacado. |
| Adaga de patrulheiro | Arqueiro | Ferro, cobre e graveto em coluna. Coloque uma segunda adaga no slot secundário para alternar os golpes leves B e D. Cada golpe usa uma resolução e desgasta a adaga usada ao acertar. |
| Adaga arcana | Mago | Ferro, fragmento de ametista e graveto em coluna. Usa DEX para dano físico e o slot principal. |

Os perfis reaproveitam os clipes atuais da espada. Machado pesado usa STR e a economia existente de Fúria. As adagas usam DEX. O grimório inicial, os cajados, a conjuração, o Iron’s Spells e a integração de Mana continuam pendentes.

## Modelos e licença

As seis espadas, os seis machados de coleta, as seis pás e as seis enxadas usam geometria e texturas derivadas do *Actually 3D Equipment!* r1.0-beta1, por Matt_Crowberry, sob CC BY 4.0. A adaptação converte a rotação das lâminas de pá de −90° para as coordenadas da caixa, aproxima outros ângulos aos aceitos pelo 1.20.1 e retira a herança de modelos gerados que descartava a geometria. A fonte é o ZIP com SHA-512 iniciado por `30b9a7cdf61e7e08`. [Pack original](https://modrinth.com/resourcepack/3d-equipment) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)

As seis picaretas usam geometria dividida por linhas de pixels opacos e referenciam as texturas vanilla. As três novas armas usam modelos próprios compostos de cubos e texturas de blocos do Minecraft. O Forge carrega os modelos pelos recursos do Tower. As categorias de arco, escudo, armadura visual, consumíveis, objetos e vegetação ainda precisam de seus modelos.

## Validação

O cliente habitual carregou a revisão de equipamentos com Fantasy Foundation em 28,642 s na GTX 1050 Ti. A rodada final em QA descartável passou 63 de 63 verificações em 1280 × 720. Passaram os 60 resultados de armadura, os 30 modelos de ferramentas e espadas, as três melhorias para netherita com desgaste e encantamento, o acesso às três receitas do arsenal somente pela classe correspondente e as cinco janelas de ataque com dano recebido sem knockback comum. A transição da Elytra para a parede passou no reteste após uma falha na rodada anterior. As suítes independentes passaram 60 casos de combate, 104 de rolamento e 43 de movimento. O QA ainda precisa exercitar os três perfis novos de combate em partidas completas. [Log do QA de equipamentos](../.logs/rpg008-009-art003-release-qa.log)

## Reversão

Feche o cliente e reverta somente as alterações de `ClassEquipment`, `ClassArsenal`, os ganchos de inventário e combate relacionados e os recursos listados acima. Use uma cópia de save anterior à alteração se precisar retirar os identificadores das armas novas. Um save gravado com essas armas depende do registro dos seus IDs. A marca de classe das armaduras vanilla é NBT adicional.
