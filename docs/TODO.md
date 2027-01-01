# Tower of Entropy — Roadmap & TODO

## Status Atual
- **Árvore de Passivas `[Parcialmente Concluída — finalizar antes da v1.0]`** *(ref. commit `af4a1940`)*:
  - Implementadas 3 árvores puras exclusivas por classe (`tree_warrior.json`, `tree_archer.json`, `tree_mage.json` — `60` nós cada, `crossings = 0`, zero fallback para 300 nós) + troca de classe ao vivo (`/toe class <warrior|archer|mage> [equip]`).
  - **Pendências pré-1.0:** revisão visual/balanceamento final das 3 árvores, conferência fina dos ícones, adicionar nós de **`DEFLECT_CHANCE` (~40% distribuíveis)** nas árvores/acessórios para permitir fechar `100%` de Deflexão junto com as 4 peças de armadura (`4 × ~15% = 60%`), decisão sobre os **120 nós arquivados** em `docs/legacy/passive_tree/` (`feiticeiro`, `universal`, `hibrido`), e futura mesa/itens de respec reutilizando o BFS já pronto em `PassiveTreeRules`/`PassiveTreeData`.
- **Itemização (Implícitos + Prefixos/Sufixos) `[Em Implementação]`:**
  - Implícitos dinâmicos por base/material (`ItemImplicitRules`) + separação explícita de `Implícito`, `Prefixos` e `Sufixos` nos tooltips (compatível com os 21 orbes de `GearOrbsRules`) + novos status de combate (`chill`, `burn`, `stun`, `extra projectile`, `pierce`) e escalonamento ARPG de `GearAilments`.
- **Camadas Defensivas PoE (`CombatDefenseRules`) `[Concluído]`:**
  - **Armadura (mitigação física):** `A / (A + 5 * D)` com teto rígido de **`80%`**.
  - **Evasão (hits/ataques normais):** teto rígido de **`75%`** com contador determinístico de entropia por UUID (ignora DoTs e magias/AoE).
  - **Deflexão (Spell Suppression — magia, elemental e projéteis):** chance **`0–100%`**, mitigação fixa de **`40%`** (combinada com `75%` de resistência = `15%` do dano original / `85%` mitigado).
  - **Resistências Elementais (`Fogo`, `Gelo`, `Trovão`, `Necrótico`):** teto rígido de **`75%`** cada, **sem penalidade de resistência elemental** (base `0%`). Tabela oficial `T7 → T1`: `T7: 4–6%`, `T6: 7–9%`, `T5: 10–12%`, `T4: 13–15%`, `T3: 16–19%`, `T2: 20–23%`, `T1: 24–28%`.
  - **Evitar Aflições Elementais:** **`0–100%`** integrado em `GearAilments` (bloqueia `burn`, `chill`, `venom`/choque).
  - **Arcane Shield / Armadura / Evasão locais:** `flat * (1 + %increased)`.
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
