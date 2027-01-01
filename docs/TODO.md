# Tower of Entropy — Roadmap & TODO

## Status Atual
- **Árvore de Passivas `[Parcialmente Concluída — finalizar antes da v1.0]`** *(ref. commit `af4a1940`)*:
  - Implementadas 3 árvores puras exclusivas por classe (`tree_warrior.json`, `tree_archer.json`, `tree_mage.json` — `60` nós cada, `crossings = 0`, zero fallback para 300 nós) + troca de classe ao vivo (`/toe class <warrior|archer|mage> [equip]`).
  - **Pendências pré-1.0:** revisão visual/balanceamento final das 3 árvores, conferência fina dos ícones, decisão sobre os **120 nós arquivados** em `docs/legacy/passive_tree/` (`feiticeiro`, `universal`, `hibrido`), e futura mesa/itens de respec reutilizando o BFS já pronto em `PassiveTreeRules`/`PassiveTreeData`.
- **Itemização (Implícitos + Prefixos/Sufixos) `[Em Implementação]`:**
  - Implícitos dinâmicos por base/material (`ItemImplicitRules`) + separação explícita de `Implícito`, `Prefixos` e `Sufixos` nos tooltips (compatível com os 21 orbes de `GearOrbsRules`) + novos status de combate (`chill`, `burn`, `stun`, `extra projectile`, `pierce`) e escalonamento ARPG de `GearAilments`.
- **Acessórios (2 Anéis, 1 Colar, 1 Cinto) `[Concluído]`:** slots nativos em `AccessoryStorage`, 5 tiers de Anéis/Colares com 6 núcleos, Cintos (`leather_belt`, `iron_belt`) e comando `/toe kit starter [warrior|archer|mage]`.
- **Requisitos de Atributo (`FOR` / `DES` / `INT`) `[Concluído]`:** travas duras de classe removidas de equipamentos; validação efetiva sem auto-habilitação.

---

## Backlog
- **Shader do Gelo Translúcido (`ice` fino de rio/mar):** ajustar apenas a cor/brilho/reflexão/albedo do gelo translúcido de rio/mar para criar contraste visual claro entre gelo fino e água aberta (o gelo compactado/azul dos icebergs já se destaca bem). **REGRA OBRIGATÓRIA: NÃO alterar o shader do mar/oceano (já aprovado).**
- **Reembolso de Passivas via Mesa / Itens:** reutilizar a lógica BFS já pronta em `PassiveTreeRules` / `PassiveTreeData`.
- **Céu Dinâmico & Shaders por Dimensão:** perfis atmosféricos dedicados por dimensão preservando o céu customizado do Overworld.
- **Separação de Save (Personagem × Mundo) + Customização Inicial:** desacoplar perfil do personagem do mundo e adicionar tela de customização.
- **Sistema de Profissões:** Ferraria (travamento `Locked` de afixos), Alquimia, Joalheria e Coleta.
- **Site Oficial + Wiki Completa:** documentação automatizada gerada diretamente dos JSONs e `RpgConfig`.
- **Itens Únicos:** fase posterior com passivas transformadoras exclusivas.
