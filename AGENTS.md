# Desenvolvimento do Tower of Entropy

A instância jogável de desenvolvimento é `minecraft/run`, usada pelo `runClient` na pasta `minecraft`. O ambiente de QA continua separado.

## Checklist de entrega

1. Implemente a funcionalidade e execute **todos os testes e verificações aplicáveis** antes de responder — nunca considere uma alteração de código concluída apenas com `compileJava`. Se algum teste falhar, investigue a causa raiz e corrija antes de encerrar.
   - Bateria headless obrigatória (na pasta `minecraft/`): `.\scripts\test-combat.ps1`, `.\scripts\test-roll.ps1`, `.\scripts\test-horizontal.ps1`, `.\scripts\test-actions.ps1`, `.\scripts\test-locomotion.ps1`, `.\scripts\test-notices.ps1`, `.\scripts\test-consume.ps1`, `.\scripts\test-ranged.ps1`, `.\scripts\test-equipment.ps1` e `.\scripts\test-durability.ps1`, além de `.\scripts\gradle.ps1 compileJava --offline` (ou `test --offline`).
   - Quando a mudança envolver uma frente com suíte de integração/simulação em cliente (ex.: `-PtoeD009Qa`, `-PtoeD010Qa`, `-PtoeD011Qa`, `-PtoeClassSelectionQa`, `test-a1..a3.ps1`), execute também ou documente claramente se foi necessário omitir por exigir janela gráfica longa.
2. Corrija problemas críticos antes da instalação e use mundos descartáveis para validar geração, migração e persistência.
3. Disponibilize a funcionalidade na instância jogável quando ela estiver apta para teste manual. Recursos experimentais podem ser opcionais e precisam ter um meio de acesso documentado.
4. Confirme no cliente habitual que os arquivos, dependências e recursos atualizados são carregados. Preserve os saves do desenvolvedor e as preferências existentes.
5. Informe o caminho da instância, como ativar, testar e reverter a alteração, os resultados medidos e as limitações. Se houver bloqueio crítico, informe que a funcionalidade ainda está indisponível na instância jogável e identifique o motivo.
6. Aguarde a aprovação manual do desenvolvedor antes de considerar a funcionalidade concluída.

Este fluxo vale para mods, dependências, shaders, terreno, conteúdo, animações, gameplay, interfaces, gráficos e configurações experimentais. Faça benchmarks em modo janela, com resolução real do framebuffer registrada. Fullscreen é opcional.

## Geração principal

As funcionalidades principais devem estar integradas e ativas por padrão no `runClient` habitual. Criar um mundo normalmente deve oferecer a geração consolidada. Presets de QA e legados são controles de desenvolvimento e reabertura. Antes de uma entrega de worldgen, valide a criação padrão pela interface real, registre os recursos efetivamente carregados e preserve os saves anteriores.

## Interface, cartografia e equipamento

Use referências oficiais como base para comparar capturas reais da instância jogável. Em mudanças de capacidade ou equipamento, registre os índices persistidos, valide um save anterior em cópia e teste concessões iniciais com um personagem novo. Para cartografia, registre a resolução interna e o consumo do cache em disco junto com os benchmarks em janela.

Apresente atributos do personagem como inteiros na interface. Preserve a precisão dos valores usados pelo gameplay e mostre pelo menos um ponto de vida enquanto ela for positiva. Use textos arcanos sem sombra.

### Política obrigatória de tipografia e interfaces

Use a fonte padrão nativa do Minecraft (`minecraft:default`) em toda a UI personalizada do Tower of Entropy para consistência visual com as tooltips. Reuse `ArcaneFont` em HUDs, telas, widgets e indicadores novos (mantendo os arquivos de fonte antigos preservados caso seja necessário reverter).

Exceção aprovada: em títulos e indicadores exibidos diretamente sobre o mundo/HUD sem painel de fundo (como títulos de região), é permitido usar um contorno escuro fino de 4 direções (com `dropShadow = false`, apenas contorno e sem sombra) via `ArcaneFont.drawOutlined(...)` para garantir legibilidade sobre céu claro ou neve. Textos dentro de painéis escuros (inventário, botões e telas) permanecem limpos, sem contorno nem sombra.

Use os algarismos arábicos de 0 a 9 para níveis RPG. Reserve algarismos romanos para usos aprovados explicitamente.

Priorize a legibilidade. Preserve as fontes aprovadas e evite adicionar divisórias, molduras, ornamentos, sombras ou outros elementos decorativos sem solicitação.

## Regra obrigatória de itens com durabilidade

**Nenhum item com durabilidade usado pelo jogador** (vanilla ou do mod — armas, arcos, grimórios, ferramentas, armaduras, `shield`, `quiver`, `mage_scroll` e qualquer item futuro) **pode quebrar ou sumir ao zerar a durabilidade.**

- Ao atingir o limite mínimo (`damageValue = maxDamage - 1`, estado **"Gasto"**), o item permanece no inventário/slot com todo o seu NBT intacto (`TowerGear`, encantamentos, `CustomName`, afixos `Locked`), sofre redução de efetividade centralizada em `DurabilityRules` / `ItemDurability` (`45%` de efetividade quando gasto) e continua elegível para reparo.
- Todo código novo do mod que aplicar desgaste em itens **deve** chamar `ItemDurability.damageItem(stack, amount, player)` em vez de `ItemStack.hurtAndBreak(...)` diretamente.

## Tela inicial e loading do cliente (`runClient`)

Para eliminar o fundo vermelho inicial da janela precoce do Forge (`fmlearlywindow`) e o fundo vermelho da Mojang:
- Em `minecraft/run/options.txt`, manter `darkMojangStudiosBackground:true`.
- Em `minecraft/run/config/fml.toml`, usar `earlyWindowControl = false` (reverter apenas essa linha para `true` se algum driver gráfico exigir a early window do Forge).
- Para atualizar os quadros do vídeo do menu inicial (`assets/ui/menu/*.mp4`), execute `.\minecraft\scripts\extract-menu-video.ps1`.


