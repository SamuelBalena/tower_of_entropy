# Tower of Entropy — Roadmap & TODO

## Status Atual (Concluído)
- **3 Árvores de Passivas Exclusivas por Classe** (`tree_warrior.json` 100 nós, `tree_archer.json` 100 nós, `tree_mage.json` 120 nós) com geometria 100% planar (`crossings = 0`), curva Perto / Metade / Longe, bolinhas de tamanho único (`32×32`) com bordas diferenciadas, 8 ícones 8-bit centralizados, busca inteligente com pulso e troca de classe ao vivo (`/toe class <warrior|archer|mage> [equip]`).
- **Acessórios (2 Anéis, 1 Colar, 1 Cinto):** slots nativos em `AccessoryStorage` / aba Inventory, 5 tiers de Anéis e Colares com 6 núcleos (`TowerGear.Core`), Cintos (`leather_belt`, `iron_belt`), rolagem de `FOR`/`DES`/`INT` e soma autoritativa no servidor.
- **Comando `/toe kit starter [warrior|archer|mage]`:** funcional em singleplayer (sem exigir argumento obrigatório), entregando armadura, armas, lanterna, bolsinha, 2 Anéis, 1 Colar (`+FOR/+DES/+INT`), 1 Cinto e `21×20` orbes.
- **Requisitos de Atributo (`FOR` / `DES` / `INT`):** travas duras de classe removidas de equipamentos; requisitos validados contra `base da classe + ganhos por nível + árvore de passivas + equipamentos/acessórios` sem auto-habilitação e sem apagar itens já equipados.

---

## Próxima Etapa Prioritária
- **Itemização (Implícitos por base/material + separação explícita de Prefixos e Sufixos):** consolidar implícitos em todas as bases de armas/armaduras e separar visualmente Prefixos e Sufixos nos tooltips para preparar a integração completa com o sistema de Orbes de Crafting.

---

## Backlog
- **Reembolso de Passivas via Mesa / Itens:** reutilizar a lógica BFS já pronta em `PassiveTreeRules` / `PassiveTreeData`.
- **Céu Dinâmico & Shaders por Dimensão:** perfis atmosféricos dedicados por dimensão preservando o céu customizado do Overworld.
- **Separação de Save (Personagem × Mundo) + Customização Inicial:** desacoplar perfil do personagem do mundo e adicionar tela de customização.
- **Sistema de Profissões:** Ferraria (travamento `Locked` de afixos), Alquimia, Joalheria e Coleta.
- **Site Oficial + Wiki Completa:** documentação automatizada gerada diretamente dos JSONs e `RpgConfig`.
- **Itens Únicos:** fase posterior com passivas transformadoras exclusivas.
