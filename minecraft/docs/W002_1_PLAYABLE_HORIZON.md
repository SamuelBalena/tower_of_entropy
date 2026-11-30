# W002.1 — Horizon na instância jogável

**Histórico.** O teste manual reprovou a adoção do DH. O perfil jogável voltou ao Fantasy Foundation sem LOD. Consulte o [registro de retirada](W002_RETIREMENT.md).

O cliente habitual do VS Code usa o terminal PowerShell na pasta `minecraft` e o comando `.\scripts\gradle.ps1 runClient --console=plain`. O ForgeGradle define `minecraft/run` como diretório de execução. O launch padrão usa Minecraft 1.20.1, Forge 47.4.28, Java 17, Embeddium 0.3.31, Oculus 1.8.0, CPM Forge 1.20v0.6.26a e Polymesh Forge 1.0.0.

## Acesso e reversão

Com o JAR local verificado em `.downloads/horizon/distanthorizons-3.3.2.jar`, o comando habitual carrega o Distant Horizons 3.3.2 pelo ForgeGradle. No menu principal, abra **Mods** e procure **Distant Horizons**. Em **Opções**, use o botão do DH ao lado do controle de campo de visão. Ajuste o raio LOD pela interface do mod. Em **Opções de vídeo → Shader Packs**, escolha **Tower of Entropy - Fantasy Foundation - Horizon.zip** para ativar o overlay.

O ZIP original do Fantasy Foundation continua disponível no mesmo menu. Para iniciar uma sessão sem DH, use `.\scripts\gradle.ps1 runClient -PtoeNoHorizon --console=plain` e selecione o ZIP original para voltar ao perfil gráfico anterior.

O launcher prepara os dois ZIPs pela mesma fonte aprovada e aplica os passes LOD à cópia Horizon. O instalador copia as opções do shader original para a nova variante quando ela ainda não tem preferências. Nesta instância, a variante Horizon foi selecionada e a configuração anterior do Oculus foi copiada para `run/config/oculus.properties.pre-horizon`. Para restaurar o JAR local, execute `.\scripts\install-run-client-horizon.ps1`. Use `-SelectShader` para trocar a seleção do Fantasy Foundation original pela variante Horizon. O instalador verifica o SHA-256 da release oficial. [Distant Horizons 3.3.2 para Forge](https://modrinth.com/mod/distanthorizons/version/YftyOfg5)

As preferências iniciais habilitam renderização, botão no menu, geração de superfície, raio de 32 chunks e o perfil de threads `MINIMAL_IMPACT`. O DH renderiza no Overworld. O launcher cria `run/config/DistantHorizons.toml` na primeira execução e as alterações feitas no menu persistem. Os presets W001 e W001.1 são escolhidos ao criar um mundo. Para a primeira avaliação, use um mundo descartável e reabra o mesmo save para verificar o cache.

## Fluxo de entrega

O checklist permanente do projeto fica em `AGENTS.md` na raiz. Funcionalidades aptas ao teste manual precisam estar acessíveis pelo cliente habitual antes de pedir aprovação. O QA continua separado e os benchmarks continuam em janela, com fullscreen opcional.

## Validação

- O teste iniciado com o `runClient` em `minecraft/run` confirmou o DH 3.3.2, Forge, Tower of Entropy, Polymesh, CPM, Embeddium e Oculus na lista interna de mods. Com o ZIP Horizon selecionado, o teste clicou no botão de Opções, abriu `DhConfigScreen_forge` e encerrou com sucesso. Nenhum save da instância foi aberto pelo teste. [Log do cliente jogável](../.logs/horizon-lod/w002-1-playable-horizon.log)
- A variante Horizon contém as 70 entradas do ZIP aprovado byte a byte e acrescenta seis arquivos dos passes LOD. O Oculus carregou a variante no ensaio isolado com Polymesh.
- O laboratório legado R3 compilou com a tabela de poses correspondente às malhas do laboratório. No save W001.1 descartável, carregou e desenhou a malha ponderada, reproduziu o clipe incorporado, confirmou a primeira pessoa e o fallback de armadura, offhand e capa. O teste fechou e reabriu o save, com o cache DH no mesmo diretório.
- O roteiro legado terminou com 11 de 30 verificações. Nos casos de pose com arma, houve chamadas de desenho da malha e zero erros OpenGL, mas o contador esperado de itens ficou em zero. A verificação de limpeza do estado ao reconectar também falhou. [Log do laboratório R3](../.logs/horizon-lod/w002-1-r3-retest/FullR3.log)
- O roteiro do renderizador padrão Classic passou com Polymesh, Oculus e o ZIP Horizon em uma cópia de mundo. Exercitou desenho em terceira pessoa, associações de animação, caminhada, corrida, ataques leve e pesado, Roll e o caminho de equipamento. O framebuffer do ensaio de compatibilidade foi 854×480 em janela. [Log da regressão de gameplay](../.logs/horizon-lod/w002-1-gameplay.log)
- Um mundo novo W001 concluiu a rota de voo com o shader Horizon e geração de superfície a 32 chunks, em janela de 1280×720. O `level.dat` desse mundo contém `towerofentropy:world_expansion` e o da cópia R3 contém `towerofentropy:world_expansion_refined`. Após a reconexão da W001.1, o cache SQLite passou em `PRAGMA quick_check`. [Log de geração W001](../.logs/horizon-lod/w002-1-w001/Fantasy.log)
- A emenda da água distante permanece visível em alguns ângulos. O DH 3.3.2 anuncia suporte parcial ao Oculus. A recomendação inicial é conservar 32 chunks e avaliar o tempo de geração e a transição perto da água antes de aumentar o raio.

## Arquivos da entrega

- `gradle/run-client-shaders.gradle`, `gradle/run-client-horizon.gradle` e `gradle/distant-horizons-defaults.toml` integram a dependência e preparam shader e preferências no cliente.
- `scripts/install-run-client-horizon.ps1` verifica a release e permite selecionar a variante.
- `validation/horizon-lod/playable.init.gradle` e `validation/horizon-lod/playable/` verificam o menu da instância real. `validation/horizon-lod/smoke.ps1` e `validation/s001/forge.init.gradle` isolam os roteiros R3 e de terreno.
- `AGENTS.md`, `README.md`, este relatório e o relatório W002 documentam a instalação e o checklist.
- Os artefatos locais ficam em `.downloads/horizon/`, `run/shaderpacks/`, `run/config/` e `.logs/horizon-lod/`.
