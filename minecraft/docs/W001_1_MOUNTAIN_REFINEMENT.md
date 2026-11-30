# W001.1 — Mountain Refinement

## Seleção e reversão

Crie um mundo novo com **Tower of Entropy — Expansão do Mundo (W001.1)**. O ID do preset é `towerofentropy:world_expansion_refined`. O menu mantém **Normal** e **Tower of Entropy — Expansão do Mundo**, que são os controles vanilla e W001.

A W001 mantém seus nove registros originais, verificados byte a byte. A cópia anterior à alteração está em `.logs/mountain-refinement/w001-original`. A referência W001.1 anterior à etapa W002 fica em `.logs/mountain-refinement/w001-1`. Chunks existentes conservam o terreno gravado. Se um mundo for migrado manualmente para outro gerador, a fronteira com chunks novos pode ficar visível. Para comparar ou voltar à W001, use um mundo novo ou a cópia do save anterior à migração.

## Curva de relevo

A W001 usa `terrain/relief_offset` para combinar o relevo regional e o detalhe de crista com a profundidade e o relevo tridimensional vanilla. A W001.1 usa a soma entre esse deslocamento e o `overworld/offset` para estimar a elevação de cada coluna em relação a uma base regional. A continentalidade ajusta essa base, que corresponde aproximadamente a Y 82–96.

A compressão cresce acima da base. Na faixa de relevo mais alto, a curva reduz em torno de um quarto do excedente de profundidade antes da composição final do terreno. Uma curva separada reduz a compressão nos valores mais altos do ruído regional para deixar espaço a picos ocasionais. Essa curva é uma escolha de geração experimental, cuja frequência real depende da seed.

As máscaras litorâneas e fluviais da W001 limitam a atuação. A implementação mantém a escala horizontal dos ruídos, o nível do mar, a janela vertical, os parâmetros climáticos e o bioma de cada região. Os ajustes de profundidade entram tanto na estimativa da superfície quanto na forma sólida usada antes da composição de cavernas. Nether, End, regras de superfície e configuração de minérios conservam os dados anteriores.

## QA

A galeria de `validation/world-expansion` aceita `-PtoeWorldRefined=true`. Rode os índices 7, 9 e 11 em uma instância vazia, com as mesmas configurações e planos `viewpoints-<seed>.csv` da galeria W001. Consulte a configuração completa e a linha de comando no [relatório W001](W001_WORLD_EXPANSION.md). Use `-PtoeWorldCaptureTicks=220` para as vistas comparativas. Os pontos de câmera ficam nos mesmos lugares entre os presets quando os planos são compartilhados.

Para as três seeds originais, as comparações do relevo usam os mesmos pontos amostrados nos chunks completos dos saves de QA. O relevo local é P95 menos P20 no piso do terreno. A inclinação é a diferença de altura por bloco horizontal em arestas de quatro blocos. A medida inclui a geometria do mundo gerado e precisa ser complementada por exploração a pé.

| Seed | Relevo local em blocos, Normal / W001 / W001.1 | Redução vs. W001 | Arestas acima de 1 bloco vertical por bloco horizontal, W001 → W001.1 |
| --- | ---: | ---: | ---: |
| 42 | 35 / 30 / 22 | 26,7% | 26,38% → 22,03% |
| 123456789 | 29 / 27 / 24 | 11,1% | 35,46% → 35,20% |
| −8675309 | 64 / 68 / 53 | 22,1% | 40,00% → 35,88% |

A mediana de altura nas margens amostradas foi a mesma entre W001 e W001.1 nas três seeds. Normal e W001 usam os saves separados da rodada original. W001.1 usa três novos saves, a mesma resolução e o mesmo shader. Os CSVs, mapas e capturas estão em `.logs/mountain-refinement`. Nas três rotas de 400 blocos, o chunk central ficou disponível nos 120 ticks medidos. A sondagem ampla de alturas da W001.1 durou 25,9–30,3 s, ante 18,3–19,1 s na rodada W001. Isso mede consultas à altura, com custo distinto de gerar um chunk completo. Para uso em gameplay, a adequação das vilas, a navegabilidade das encostas e a frequência real dos picos preservados dependem de revisão manual.

Na comparação da seed 42, a chegada dos cinco chunks de referência após o teleporte para a montanha levou 3,00 / 4,15 / 5,16 s em Normal, W001 e W001.1. No vale, levou 1,50 / 2,05 / 2,35 s. Essas medições de ponta a ponta incluem geração, envio e disponibilidade no cliente, com uma execução por combinação.

A auditoria do terreno salvo encontrou cavernas, minérios e estruturas como minas abandonadas, cidade ancestral, ruína oceânica e portal em ruínas nos chunks completos da W001.1. Encontrou também registros iniciais de vilas de taiga, planície, deserto e savana em chunks intermediários. As rotas W001.1 gravaram mais chunks, por isso a comparação quantitativa descarta pontos fora da área comum. O arquivo `audit.log` registra as contagens e `relief.csv` inclui P20, P95 e P90 da inclinação. A galeria `.logs/mountain-refinement/compare.html` reúne os três panoramas equivalentes da seed 42 e os mapas do relevo das três seeds.
