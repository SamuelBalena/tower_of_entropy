# Roadmap

| Frente | Estado |
| --- | --- |
| W001 e W001.1 | Presets disponíveis, com geografia de referência |
| W002 e W002.1 | Adoção reprovada, laboratório e evidências arquivados |
| S007 Fantasy Sky | Base atmosférica preservada na S008 |
| S008 Cosmic Sky Expansion | Direção cósmica e faixa roxa validadas manualmente |
| S008.1 Cosmic Sky Density | Aprovada visualmente pelo desenvolvedor |
| UI001 + UI002 | [Fundação e HUD do jogador](UI_ROADMAP.md) disponíveis para avaliação manual |
| UI002.1 + UI004.1 | [HUD compacta](UI002_1_HUD_SIMPLIFICATION.md) e [inventário de personagem](UI004_1_INVENTORY_STRUCTURE_FOUNDATION.md), aguardando avaliação manual |
| UI002.2 + UI004.2 | [Refinamento de HUD e inventário](UI002_2_UI004_2_HUD_AND_INVENTORY_POLISH.md), aguardando avaliação manual |
| W003 Tree Foundation | Color Lock em geração nova e galeria atualizada, aguardando aprovação manual |
| W004 Flora e Geologia | Preset experimental e galeria disponíveis para aprovação manual |
| W005 Vanilla Biomes Reforged | 41 perfis preservados. A integração ao padrão foi reprovada no teste manual |
| W005.1 | Geração padrão consolidada e aprovada no teste manual |
| W005.2 / W004.1 | Paletas por bioma e reforço de flora e geologia revisados manualmente antes da W006 |
| W006 | Sete biomas exclusivos e correção de copas disponíveis no padrão, aguardando aprovação manual |
| W007 | Fauna reservada para etapa futura |

A expansão do mundo está temporariamente pausada. A frente ativa é a interface Fantasy Arcane.

## Diretriz permanente da fauna

Animais, criaturas ambientais, insetos, peixes, pássaros e outros seres vivos do Tower of Entropy devem seguir a identidade mágica, colorida, exótica e encantada do mundo. Futuras etapas devem dar a cada fauna uma paleta e uma relação visual coerentes com o habitat, da margem luminosa ao sub-bosque sombrio. A W004 estabelece a flora e a geologia que servirão de referência para essa direção.

## Diretrizes permanentes do Overworld

- A geração experimental usa copas coloridas e Color Lock antes da gravação dos chunks. Mudanças em saves antigos e árvores plantadas manualmente seguem o comportamento já documentado.
- Flora mágica e geologia dialogam com o relevo e as famílias cromáticas de cada região. O Fantasy Foundation anima a vegetação por vértices, com perfis de movimento coerentes com o tipo de planta.
- A instância jogável fica em `minecraft/run`. Execute benchmarks em janela e registre o framebuffer real, com saves descartáveis e preferências habituais preservadas.
- A validação técnica precede a aprovação artística manual do desenvolvedor.
