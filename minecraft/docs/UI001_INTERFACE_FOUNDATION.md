# UI001 — Fantasy Arcane Interface Foundation

## Auditoria

A HUD original vinha dos overlays Forge, com uma mira própria para a câmera de ombro. O Animation Studio é uma tela independente.

| Elemento | Origem dos dados | Classe e método anterior | Problema visual | Estratégia |
| --- | --- | --- | --- | --- |
| Vida e absorção | `LocalPlayer` e atributos | `ForgeGui.renderHealth` | Vida distribuída em corações | Barra rubi, trilho de absorção e dano recente |
| Armadura | `Player.getArmorValue()` | `ForgeGui.renderArmor` | Valor distribuído em ícones | Escudo e valor efetivo |
| Fome | `FoodData.getFoodLevel()` | `ForgeGui.renderFood` | Ocupava a área inferior | Barra âmbar compacta |
| Fôlego | Ar restante e fluido nos olhos | `ForgeGui.renderAir` | Bolhas em composição separada | Barra azul contextual |
| Nível e XP | Nível e progresso vanilla | `Gui.renderExperience` | Sem hierarquia com a hotbar | Nível no medalhão e trilho violeta |
| Hotbar e offhand | Inventário, mão dominante e cooldowns | `Gui.renderHotbar` e `renderItemDecorations` | Moldura genérica | Slots autorais e acabamento dos itens pelo Minecraft |
| Efeitos | Efeitos ativos e extensões Forge | `Gui.renderEffects` | Molduras genéricas | Molduras arcanas e ícones reais |
| Montaria | Entidade e `getJumpRidingScale()` | `ForgeGui.renderHealthMount` e `Gui.renderJumpMeter` | Salto compete com a hotbar | Vida nativa e salto no trilho de XP |
| Mira | Minecraft, `ShoulderCamera` e combate | `Gui.renderCrosshair` e `CameraCrosshair` | Já integrada ao gameplay | Preservar ambas |
| Telas, chat e avisos | Menus, jogadores e opções | GUI nativa e widgets do Studio | Identidade heterogênea | Revisões próprias previstas no roadmap |

A auditoria encontrou XP vanilla, cooldowns de itens e janelas de combate. O limite de aderência de `WallSlide` é local àquela ação. A HUD lê dados já sincronizados. Mana, stamina geral e nível de classe ficam reservados para quando existirem fontes reais.

## Tema e componentes

- `ArcaneTheme` centraliza atlas, cores, margens, medidas e limiar crítico. Usa obsidiana, bronze, ouro envelhecido, marfim e violeta. Ícones, posições e valores complementam as cores de recursos.
- `ArcaneGraphics` oferece painel de nove partes, barras, slots normais, selecionados ou desativados, medalhão, cristais, ícones e rótulos. O painel mantém os cantos fixos.
- `arcane_hud.png` reúne aros, cristais, metais, ícones, slots e preenchimentos num atlas RGBA de 128 × 128. O gerador é `validation/arcane-hud/bake.ps1`.
- `GuiAnchor` oferece nove âncoras a partir da GUI escalada. O layout limita a largura e reserva espaço para os overlays inferiores.
- `HudMotion` representa dano recente, recuperação e movimento do cristal com tempo monotônico. Troca de mundo ou jogador reinicia o estado visual.
- `HudData` lê `LocalPlayer`. `PlayerResources`, `PlayerHotbar` e `PlayerEffects` compõem o desenho registrado por `ArcaneHud`.
- `HudConfig` registra preferências no Forge. `HudDiagnostics` abre a galeria local `/toe_ui_debug`. Os valores animados da galeria são demonstrações.
- O desenho usa a fonte do cliente nos números e rótulos curtos, com traduções pt-BR e en-US. Uma fonte ornamental fica para a etapa de telas.

As duas imagens conceituais não vieram no anexo. A direção escrita orientou o tema dourado, os fundos escuros e os cristais violetas. O cristal do medalhão é a representação atual do personagem. A ornamentação e a comparação de fidelidade ficam sujeitas à revisão visual do desenvolvedor.

As referências orientaram barras reutilizáveis, hierarquia dos recursos e relevância contextual. [Dynamic RPG Resource Bars](https://modrinth.com/mod/dynamic-resource-bars) · [RPG-HUD](https://modrinth.com/mod/rpg-hud) · [Auto HUD](https://modrinth.com/project/autohud)

As bordas livres e a aparição em contexto têm precedentes no Immersive HUD e na configuração Auto de Elden Ring. A organização conjunta de equipamento, crafting e atributos fica como referência para a UI004. [Immersive HUD](https://steamcommunity.com/sharedfiles/filedetails/?id=306423895) · [Elden Ring Starter Guide](https://en.bandainamcoent.eu/elden-ring/news/elden-ring-starter-guide-tips-know-playing-the-game) · [Better Integrated Inventory](https://modrinth.com/mod/better-integrated-inventory)
