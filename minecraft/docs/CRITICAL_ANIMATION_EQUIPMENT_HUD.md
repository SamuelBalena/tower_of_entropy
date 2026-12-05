# Animações de ferramentas, espada na cintura e HUD permanente

O caminho anterior normalizava o tempo dos golpes pela duração do arquivo e aplicava um peso que caía nas pontas do ciclo. Isso produzia uma cadência diferente da espada. O compositor copiava torso e braços, mas deixava a cabeça na pose-base. Entre blocos, a limpeza da ferramenta ativa podia deixar o render voltar ao swing vanilla.

O machado usa `UAL_sword` e a picareta `UAL_heavy`. O relógio independente amostra `CombatMove.visualTime`, a mesma função temporal do combate, com quatro ticks de transição no fim do ciclo. As janelas são 9 + 4 ticks no machado e 25 + 4 ticks na picareta. A cabeça acompanha o clipe, e a diferença de translação da pelve é compensada para manter a posição de exploração. Pá e enxada conservam os movimentos de escavação do próprio rig. As buscas locais por `AS_DigWithShovel` e `AS_FarmerUsingHoe` encontraram referências de catálogo.

A entrada resolve a ferramenta real contra o bloco sob a mira antes da seleção do swing. A primeira pessoa conserva a apresentação nativa. Em terceira pessoa, o R3 apresenta a pilha dedicada e impede o swing duplicado. O contexto visual tolera até três ticks sem alvo entre blocos. Mineração, dureza, drops, encantamentos e desgaste continuam na rota existente do servidor. Quebras instantâneas podem se concluir antes do impacto visual. A janela experimental de atraso ficou fora da versão padrão.

A espada guardada usa uma cópia da matriz da pelve, com rotação de 66° e distância adicional conforme a armadura. O saque interpola desse ponto ao antebraço. As matrizes do encaixe são locais ao desenho do item. O machado recebe a correção de orientação na matriz local da ferramenta.

A HUD renderiza vida, fome e hotbar continuamente no fluxo habitual. O comportamento imersivo anterior fica desligado mesmo com uma configuração antiga habilitada. O minimapa circular e seus controles continuam disponíveis. A bússola horizontal saiu da HUD. F1 continua sendo o controle manual de visibilidade.

O atlas arcano usa o arquivo Cormorant Garamond com peso OpenType 700. A preparação do atlas deixou de copiar pixels vizinhos para simular maior espessura. Os textos arcanos e as quantidades da hotbar usam os glifos desse atlas sem sombra.

## Uso e reversão

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient`. Equipe as ferramentas dedicadas, mine em Sobrevivência e compare o movimento com os ataques de espada. Use **Tab** para sacar e guardar a arma e **F1** para conferir a ocultação manual. Os índices de equipamento e as preferências de navegação continuam válidos. Para reverter, restaure os arquivos desta etapa, incluindo o atlas e seu script, e recompile.

## Validação

- A picareta e o machado quebraram pedra e madeira com desgaste nos slots dedicados. O teste contínuo quebrou três blocos de pedra com três pontos de desgaste. O status de combate registrou zero impactos durante os testes de ferramentas e registrou um impacto no teste do ataque leve da espada.
- A captura posterior mostra a espada visível sobre a região lombar e o quadril. O eixo local positivo em Z afastou o item da geometria. Foram feitas capturas traseiras oblíquas sem armadura e com peitoral de diamante e calças de ferro.
- Vida, fome, hotbar e minimapa permaneceram visíveis após dez segundos em repouso com `immersiveHud = true` e `compass = true` do arquivo anterior. A bússola deixou de aparecer. F1 ocultou a interface manualmente.
- A reprodução usa 160 quadros capturados da janela do jogo em sete sequências. O visor oferece velocidade normal e 25% para revisar espada leve e pesada, machado, picaretas comum e encantada, pá e enxada. As referências anatômicas ficam em um HTML à parte.
- A HUD foi conferida nos framebuffers de 1280 × 720 e 854 × 480. O número de itens permaneceu visível nos dois tamanhos. O teste usou janela e restaurou o tamanho original.
- Passaram 60 verificações de combate, 104 de rolamento e 43 de movimento. O cliente carregou o Fantasy Foundation e o Polymesh R3. O alvo Gradle `test` informa `NO-SOURCE`.

### Desempenho em repouso

GTX 1050 Ti, janela de 1280 × 720, R3 com armadura. Foram três medições com HUD arcana, cada uma com 2 s de aquecimento e 5 s de amostragem.

| Métrica | Resultado |
| --- | --- |
| FPS médio | 66,58–67,19 |
| 1% low | 51,41–55,31 FPS |
| Frametime médio | 14,882–15,020 ms |
| P95 | 16,597–17,080 ms |
| P99 | 17,445–18,900 ms |
| Heap Java no fim da amostra | 787–1.359 MiB |
| VRAM total do dispositivo durante a coleta | 1.327–1.363 MiB |
| Quadros de pelo menos 33,33 ms | 0 por passagem |

A matriz de benchmarks em movimento e a comparação de desempenho com a revisão anterior seguem pendentes. Também faltam a vista lateral ortogonal, a matriz completa de materiais, a revisão em todas as escalas de GUI e a aprovação da qualidade visual pelo desenvolvedor.

A cópia de QA foi arquivada. Os hashes de `New World/level.dat`, `options.txt` e `oculus.properties` coincidiram antes e depois. O pacote de evidências em `.logs/critical-animation` inclui o visor das sequências e as guias do encaixe.
