# Desenvolvimento do Tower of Entropy

A instância jogável de desenvolvimento é `minecraft/run`, usada pelo `runClient` na pasta `minecraft`. O ambiente de QA continua separado.

## Checklist de entrega

1. Implemente a funcionalidade e execute os testes técnicos pertinentes.
2. Corrija problemas críticos antes da instalação e use mundos descartáveis para validar geração, migração e persistência.
3. Disponibilize a funcionalidade na instância jogável quando ela estiver apta para teste manual. Recursos experimentais podem ser opcionais e precisam ter um meio de acesso documentado.
4. Confirme no cliente habitual que os arquivos, dependências e recursos atualizados são carregados. Preserve os saves do desenvolvedor e as preferências existentes.
5. Informe o caminho da instância, como ativar, testar e reverter a alteração, os resultados medidos e as limitações. Se houver bloqueio crítico, informe que a funcionalidade ainda está indisponível na instância jogável e identifique o motivo.
6. Aguarde a aprovação manual do desenvolvedor antes de considerar a funcionalidade concluída.

Este fluxo vale para mods, dependências, shaders, terreno, conteúdo, animações, gameplay, interfaces, gráficos e configurações experimentais. Faça benchmarks em modo janela, com resolução real do framebuffer registrada. Fullscreen é opcional.

## Geração principal

As funcionalidades principais devem estar integradas e ativas por padrão no `runClient` habitual. Criar um mundo normalmente deve oferecer a geração consolidada. Presets de QA e legados são controles de desenvolvimento e reabertura. Antes de uma entrega de worldgen, valide a criação padrão pela interface real, registre os recursos efetivamente carregados e preserve os saves anteriores.
