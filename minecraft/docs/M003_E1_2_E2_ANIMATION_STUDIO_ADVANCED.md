# M003.E1.2 + M003.E2 — Tower Animation Studio

Abra o Studio com **F8** ou **`/toe_animstudio`**. Selecione um osso na árvore ou no modelo.

## Anéis de rotação

Uma projeção ortográfica pode reduzir a elipse de perfil a uma linha. Quando duas projeções ficavam próximas, a distância ao segmento bastava para trocar o eixo selecionado. Em poses extremas também havia um segundo problema. O eixo longitudinal seguia o membro, enquanto os eixos de frente e abertura ficavam fixos na referência. Eles podiam se alinhar fisicamente depois de uma rotação grande.

O Studio conserva três direções independentes no modo anatômico. O eixo vermelho acompanha o comprimento do membro. Os eixos azul e verde são transportados pelo giro que leva o comprimento neutro até a direção atual do membro, preservando os sinais de frente e abertura na pose neutra e a separação durante a edição. Os eixos locais continuam acompanhando o osso. O arraste fixa a projeção e a pose inicial para manter o gesto estável.

Os anéis têm raios distintos. O cursor procura o arco visível mais próximo dentro de 3,5 pixels da interface. Em cruzamentos, a orientação do plano e a profundidade do segmento resolvem candidatos próximos. O mesmo cálculo governa hover e clique. O anel em foco recebe traço mais espesso e seu nome e ângulo aparecem acima do modelo.

Se a área projetada for inferior a 24% da área de referência, o Studio usa um **arco tracejado de tela**. O gesto circular continua aplicando a rotação no eixo indicado. No arco de tela, arrastar no sentido horário dá um ângulo positivo. Clique no rótulo colorido do Inspector para isolar o eixo. Um novo clique ou a seleção de outro osso volta a mostrar todos os eixos disponíveis. Em **Câmera → Vista do eixo**, a câmera passa a olhar ao longo do eixo isolado. As vistas frente, costas, laterais, superior e livre continuam disponíveis.

## Poses, chaves e bases editáveis

| Em **Editar** | Ação |
| --- | --- |
| Copiar pose, Colar pose | Copia os ossos e registra a pose inteira no quadro atual em uma ação de histórico. |
| Colar espelhada, Espelhar pose atual | Reflete a pose no plano sagital e troca os pares de braços, cotovelos, pernas e joelhos. |
| Copiar chave, Colar chave | Leva a pose e a curva da chave para o osso de origem no tempo atual. |
| Duplicar chave, Mover chave | Solicita o número exato do quadro e rejeita destinos ocupados no mesmo osso. |
| Curva constante, linear ou suave | Ajusta a interpolação de saída da chave. A timeline identifica a curva selecionada. |
| Grade | Alterna entre 1, 5 e 10 quadros para cliques e arrastes na timeline. |
| Mostrar extremos | Sobrepõe o esqueleto da primeira chave em azul e o da última em violeta enquanto a reprodução está pausada. |
| Duplicar projeto | Grava a variante com outro nome, preservando o arquivo original. |
| Clipes do R3 | Abre uma cópia editável de um clipe disponível no Polymesh Classic ou Slim. |

O espelho converte as rotações pelo referencial neutro dos ossos antes de refletir. A ação inclui a translação da raiz. O clipboard permanece disponível enquanto a tela do Studio está aberta e exige modelo, assinatura e referência de pose compatíveis. `[|<]` e `[>|]` levam à primeira e à última chave. A faixa verde acima das tracks indica o loop ativo.

A importação de clipes usa outro controlador Polymesh para amostrar as transformações a 30 FPS, incluindo os dois extremos. O projeto editável guarda rotação dos ossos e translação da raiz. Escala, morphs e translações de outros ossos ficam fora do schema 1. A biblioteca mantém a importação de JSON e mostra variante, duração, FPS e, ao selecionar, data e origem. A busca filtra por nome e a ordenação alterna por nome ou data. Projetos anteriores sem o campo opcional `origin` continuam abrindo como schema 1. O editor usa uma chave selecionada por vez.

## Reproduzir o QA

Execute de `minecraft/`, com uma instância de QA que contenha `Global Survival one`.

```powershell
.\gradlew.bat --offline build
.\validation\m003e1\verify-studio.ps1 -Template '.logs/s002-verified/854x480-F' -RunRoot '.logs/m003e12-e2-qa'
```

O roteiro abre o Studio no mundo e envia movimentos e cliques pelo `MouseHandler` do Minecraft. Ele verifica hover, clique por canal, isolamento, cancelamento com Esc e eixos ortogonais com o braço a 90°. A matriz de cenários inclui os dois braços, tronco, cabeça, perna, cotovelo, joelho e vistas frontal, lateral, superior, traseira e oblíqua. O fluxo também valida Undo/Redo da pose inteira, curva preservada na duplicação, busca da biblioteca, reprodução de `UAL_idle` como cópia editável e reabertura do projeto salvo. Os casos JVM verificam ângulos, adaptação para o arco de tela e colagem em lote.

| Amostra na edição | Avaliação média por pose | Renderização média do modelo | Gesto de QA |
| --- | ---: | ---: | ---: |
| Classic com Oculus | 0,046 ms | 0,336 ms | 7,91 ms |
| Slim sem Oculus | 0,080 ms | 0,889 ms | 9,74 ms |

Os tempos são de uma rodada de edição por variante. O gesto inclui a execução dos eventos do roteiro entre o clique e a soltura. A comparação entre variantes também envolve configurações distintas de renderização. As prévias dos extremos guardam posições das juntas por versão do projeto e desenham somente o esqueleto. A conversão de clipes roda na fila de trabalho e respeita o limite de 6.000 chaves.

O exemplo de QA dura dois segundos a 30 FPS. Ele levanta o braço direito, passa a pose ao esquerdo por espelhamento e reaproveita a chave original na timeline. A captura da biblioteca mostra a variante resultante da duplicação. [Projeto Classic de aceno espelhado](../validation/m003e1/examples/teste_aceno_espelhado.json)

| Captura do Minecraft | Classic com Oculus | Slim sem Oculus |
| --- | --- | --- |
| Hover em torção isolada | [Classic](assets/m003_e1_2_e2/classic-eixo-isolado.png) | [Slim](assets/m003_e1_2_e2/slim-eixo-isolado.png) |
| Pose espelhada e arco de tela | [Classic](assets/m003_e1_2_e2/classic-pose-espelhada.png) | [Slim](assets/m003_e1_2_e2/slim-pose-espelhada.png) |
| Reprodução da cópia de `UAL_idle` | [Classic](assets/m003_e1_2_e2/classic-clipe-r3-editavel.png) | [Slim](assets/m003_e1_2_e2/slim-clipe-r3-editavel.png) |
| Busca e proveniência da variante | [Classic](assets/m003_e1_2_e2/classic-biblioteca-busca.png) | [Slim](assets/m003_e1_2_e2/slim-biblioteca-busca.png) |

## Regressões de gameplay

Parkour e combate passaram nas 30 verificações da suíte de expansão. Câmera, armaduras e Polymesh passaram nas 95 verificações por variante, incluindo movimento de nado e roll. As instâncias de câmera usaram VSync desativado e limite de 144 FPS, de modo que o roteiro registrou as oito direções de nado nas duas variantes.

A suíte de iluminação registrou parede, vidro, inventário e lanterna nas costas com o efeito ligado e desligado. A diferença RGB máxima atrás da parede opaca e nas regiões amostradas do inventário foi zero. O vidro transmitiu luz e a diferença média na região frontal foi 14,80.

A aprovação visual e de usabilidade fica com o usuário no Minecraft.
