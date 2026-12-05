# W007, W008 e M012.5

## Uso

Na pasta `minecraft`, execute `.\scripts\gradle.ps1 runClient --offline`. Mundos novos criados pelo tipo padrão Tower of Entropy usam `towerofentropy:macro_overworld`. Selecione **QA / Legado W006** em outro mundo para comparar. O gerador guardado em cada save anterior continua apontando para a revisão gravada nele.

Na planagem, solte Espaço depois de abrir as asas. Pressione Espaço novamente junto a uma parede para passar ao Wall Cling. Outro pressionamento usa o salto ou a escalada que já existia. Sem contato válido, o servidor mantém o voo. A transição usa a sondagem lateral e o orçamento de escalada existentes. Ela valida a parede carregada e só então fecha as asas e inicia a descida controlada, na posição atual. A tecla de pulo remapeada continua valendo. O cliente e o servidor precisam da versão 20 do protocolo `visual_actions`.

## Superfície

W006 sorteava manchas em células de 54 quarts, ou 216 blocos, aplicadas dentro de biomas vanilla elegíveis. Esse número dimensionava a célula, e não a extensão efetiva da mancha. W007 usa centros com deslocamento determinístico, fronteiras deformadas e seleção de clima no centro por temperatura e umidade. A escala inicial é `surface_biome_target_extent = 2000`, no tipo de mundo. Rios, oceanos, praias, picos e sub-regiões nativas continuam aparecendo conforme o clima local. A ocorrência de estruturas dependentes de bioma pode variar nos mundos novos.

O perfil primário do bioma passa a reger a copa inteira, inclusive as folhas anexadas pelo decorador. A regra usa a origem da árvore e preserva espécie, raízes, tronco, forma e densidade configurada. A redução já existente continua usando o mesmo grupo de biomas e a mesma chance de 65% por tentativa elegível. A geração de flores permanece no perfil ambiental e as vinhas seguem a folhagem de suporte.

| Bioma | Família primária |
| --- | --- |
| Floresta de Prata | Pérola |
| Vale Cristalino | Azul |
| Floresta Primordial | Esmeralda |
| Bosque de Ametista | Ametista |
| Lagos Encantados | Turquesa |
| Floresta de Âmbar | Dourado |
| Vale dos Fungos Gigantes | Tinta |

## Subterrâneo

O Overworld usa um campo tridimensional contínuo em coordenadas de mundo. A malha de centros candidatos tem espaçamento de 1.160 blocos, com desvio horizontal e escolha de identidade influenciada pelo ruído de temperatura da seed. A fonte de biomas e a função de densidade usam a mesma consulta. Nas áreas candidatas, a densidade combina câmaras, ligações laterais, pilares e detalhe. As regras de superfície, a altura do mar, o clima básico, Nether e End ficam nos parâmetros existentes. O recorte novo fica entre Y −55 e 32. A geração vanilla de cavernas e minérios continua registrada.

| Bioma | Formação e materiais |
| --- | --- |
| Floresta subterrânea | Câmara mais larga com piso irregular, terra com raízes, musgo, árvores verdes e pontos de luz de flora |
| Bosque fúngico | Salões arredondados com bolsões, micélio, terra com raízes e variantes de cogumelos |
| Abismos esquecidos | Poços mais verticais, pilares, ledges naturais, tufo e ardósia |
| Cavernas glaciais | Salões com fenda estreita, gelo compacto, gelo azul e colunas |
| Cavernas vulcânicas | Fissura baixa, basalto, pedra-negra e magma, com lava em depressões contidas |
| Grutas afogadas | Câmara baixa com bacias, argila, musgo, água e pontos localizados de luz |

Os aquíferos continuam resolvendo os fluidos. A máscara reduz a pressão nas câmaras secas e eleva a pressão nas partes baixas das grutas afogadas. As decorações de fluido exigem leito e contorno sólidos antes de escrever, sem atravessar a borda do chunk. As paredes mantêm textura e luz do Fantasy Foundation. Os biomas usam a progressão territorial e por profundidade já existente. As novas identidades podem ser consultadas em `/toe_world_info` ou localizadas com o comando vanilla `/locate biome` por quem já tem acesso a comandos.

As dimensões, profundidades, pilares e conexão ficam centralizados em `CaveRegions.java`. À configuração do novo preset pertencem as listas de biomas e os dois pontos de extensão do NoiseRouter. Ajustes de geração exigem um mundo novo para uma comparação limpa. O save registra o preset e os chunks já escritos permanecem gravados.

## Referências

A referência técnica do Alex’s Caves usa distribuição rara com seleção espacial, filtros de profundidade, continentalidade e condições específicas por bioma. A implementação deste projeto usa código e assets próprios. [Configuração oficial](https://github.com/AlexModGuy/AlexsCaves/blob/main/src/main/java/com/github/alexmodguy/alexscaves/server/config/BiomeGenerationConfig.java) · [Descrição e galeria oficial](https://modrinth.com/mod/alexs-caves) · [CurseForge oficial](https://www.curseforge.com/minecraft/mc-mods/alexs-caves)

As seis imagens C01–C06 especificadas estavam ausentes do repositório e do anexo. A direção escrita orientou o protótipo. A avaliação artística continua pendente.

## Resultados de QA

O mundo novo foi criado pelo botão da tela real de criação, com o tipo padrão e seed 42. O servidor registrou `towerofentropy:macro_overworld`. Uma cópia de save criado antes da mudança, com seed 5481, reabriu com `towerofentropy:exclusive_overworld`. O comparativo dos JSONs confirmou que as únicas mudanças nos parâmetros de ruído foram a densidade final e a pressão de fluidos nas máscaras novas.

Nove transectos de 16.000 blocos, em passos de 16, usaram a superfície preliminar calculada com o mesmo ruído do terreno. Nas corridas contíguas de biomas do Tower, a média passou de 79 para 208 blocos, a mediana de 64 para 144 e o máximo de 448 para 992. As transições no recorte passaram de 1.336 para 1.020. Em uma segunda amostra, com grade de 96 blocos e conexão por quatro vizinhos, o maior componente foi a Floresta de Âmbar, com envelope de 2.592 × 2.688 blocos, em 354 células. O envelope inclui reentrâncias e interrupções internas. A escala configurada é 2.000 blocos e a extensão linear medida ficou abaixo da faixa de 1.500–2.500.

| Bioma confirmado no chunk | X, Y, Z na seed 42 | Blocos de ar na coluna amostrada |
| --- | --- | ---: |
| Floresta subterrânea | −1884, −8, 1788 | 37 |
| Bosque fúngico | 508, 0, 1716 | 18 |
| Abismos esquecidos | −676, −40, −556 | 34 |
| Cavernas glaciais | −676, −8, 1836 | 28 |
| Cavernas vulcânicas | 484, −48, 628 | 43 |
| Grutas afogadas | 1668, −24, 1788 | 25 |

O total de ar na coluna inclui quaisquer segmentos de caverna presentes entre Y −53 e 32. Os números não medem a largura ou o volume de cada câmara. A consulta do ruído climático foi alinhada a quarts, a mesma grade usada pelo cache do gerador, após uma divergência observada em um chunk vulcânico. Nos seis chunks da repetição, as 2.112 amostras de bioma coincidiram com a fonte de biomas. O chunk da Gruta Afogada tinha 2.517 blocos de água nesse recorte. A inspeção do NBT salvo encontrou 217 blocos de lava dentro do bioma vulcânico, em nove chunks da vizinhança, incluindo 415, −36, 638. O chunk central usado na tabela ainda tinha água. Os pedidos de geração síncrona levaram de 0,97 a 2,87 s com as dependências vizinhas na execução de comparação. Esse método não isola custo por chunk ou tempo de frame. Ficam pendentes a comparação controlada de FPS e memória, o determinismo entre ordens de geração, a amostragem em outras seeds, as conexões naturais e a contagem de árvores e fluidos em regiões completas.

Passaram 207 casos técnicos de movimento e combate e 44 verificações no cliente isolado, em janela de 1280 × 720. O voo continuou após Espaço longe da parede. Junto à parede, uma nova pressão fechou as asas e iniciou a aderência. A pressão seguinte executou o salto de escalada. O teste também confirmou que o contato aéreo comum continuou sem agarramento automático. [Captura da transição](../run-placement-qa/screenshots/m012-elytra-wall.png) · [Clipe em jogo](../run-placement-qa/screenshots/m012-elytra-wall.gif)

Os logs estão em `.logs/w007-quart-final.log`, `.logs/w007-flight-capture.log` e `.logs/w007-legacy-reopen.log`. Para repetir a auditoria de geração, use `-PtoePlacementTest -PtoePlacementShaders -PtoeExternalStage=5 -PtoeCuriosBelt -PtoeMacroWorldQa` no cliente de QA. A inicialização habitual offline carregou o Fantasy Foundation e a Elytra de dragão. O hash de `run/options.txt` foi conferido e os saves originais ficaram fechados.

### Galeria de QA

A galeria usou o cliente com Fantasy Foundation em janela de 1280 × 720. As imagens com sufixo `-geometry` usam visão noturna de QA para inspeção. Trechos distantes dos panoramas exibem o limite de renderização. As imagens servem para revisão técnica. Ainda faltam vistas equivalentes ao nível do jogador, registros de conexão por bioma e uma série aérea das copas sem cortes do alcance de renderização. Log em `.logs/w007-rendered-gallery.log`.

- [Floresta subterrânea](../run-placement-qa/screenshots/w008-underground_forest.png)
- [Bosque fúngico](../run-placement-qa/screenshots/w008-fungal_grove.png)
- [Abismos esquecidos](../run-placement-qa/screenshots/w008-forgotten_abyss.png)
- [Cavernas glaciais](../run-placement-qa/screenshots/w008-glacial_caverns.png)
- [Cavernas vulcânicas](../run-placement-qa/screenshots/w008-volcanic_caverns.png)
- [Grutas afogadas](../run-placement-qa/screenshots/w008-drowned_grotto.png)
- [Amostra aérea de uma borda da região](../run-placement-qa/screenshots/w007-aerial.png)
- [Clipe de exploração subterrânea](../run-placement-qa/screenshots/w008-cave-exploration.gif)

As mudanças de produção estão em `ExclusiveOverworld`, `CaveRegions`, `CaveDensity`, `CaveDecoration`, `ReforgedBiomes`, `ForestPalette`, `TreeFoundation`, `GlideInput`, `WallSlide`, `ActionNetwork` e nos registros de datapack e idiomas. Os cenários ficam em `validation/placement`. O script de W006 gera o preset legado e conserva o arquivo de preset padrão de W007.

## Reversão

Para novos mundos, selecione **QA / Legado W006**. Para desfazer a escolha de W007 em um mundo de teste, restaure uma cópia anterior ou crie outro mundo com o preset legado. Trocar a versão dos arquivos durante a exploração pode criar fronteiras entre chunks de revisões diferentes. Para desfazer a entrada da parede durante voo, restaure a revisão anterior de `GlideInput`, `WallSlide` e `ActionNetwork` no cliente e no servidor.
