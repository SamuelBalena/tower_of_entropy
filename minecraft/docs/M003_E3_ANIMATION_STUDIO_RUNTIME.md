# M003.E3 — Tower Animation Studio no jogo

Abra um projeto com **F8** e registre as poses na timeline. Em **Editar → Jogo → Exportar para o jogo**, informe um identificador. **Testar no mundo** valida e exporta a pose atual, fecha a tela e coloca o personagem local em terceira pessoa. **F8** retorna à sessão do editor.

| Comando cliente | Ação |
| --- | --- |
| `/toe_studio_play identificador` | Inicia a prévia de um recurso preparado |
| `/toe_studio_pause` | Pausa ou retoma a prévia |
| `/toe_studio_stop` | Encerra a prévia e restaura a câmera anterior |
| `/toe_studio_restart` | Volta ao início |
| `/toe_studio_loop` | Alterna a repetição da prévia |
| `/toe_studio_speed 0.25–3` | Ajusta a velocidade da prévia local |
| `/toe_studio_reload` | Invalida o cache de recursos e associações |

Em **Editar → Jogo → Animações do jogo**, escolha a ação e use **Associar e ativar** com o identificador exportado. **Testar associação** abre uma prévia independente. **Desativar** preserva o identificador cadastrado e volta ao clipe oficial. **Restaurar original** remove a associação da ação. **Restaurar todas as originais** limpa a configuração local.

## Formato e renderização

Dentro de `config/towerofentropy/animation_studio/`, `projects/` continua guardando os projetos editáveis. `runtime/<identificador>.json` usa o schema 1, incluindo modelo, assinatura do esqueleto, pose de referência, duração, FPS, loop e curvas. `bindings/actions.properties` guarda as associações locais. Os arquivos são substituídos atomicamente quando o sistema de arquivos oferece suporte. A exportação valida o modelo e a assinatura, as chaves, as curvas, os limites de translação da raiz e a normalização dos quaternions. Classic e Slim exigem exportações para seus próprios modelos.

O reprodutor usa a avaliação do Studio, com pistas indexadas por osso, busca binária, SLERP e composição hierárquica na referência neutra ou Idle. Ele envia as matrizes ao renderizador R3, à armadura compatível e aos attachments. A posição das luzes equipadas usa as mesmas matrizes. A translação da raiz é visual e usa o limite do schema 1 de duas unidades por eixo. O cache mantém até 16 recursos e é invalidado na reexportação ou no comando de recarga.

As associações são locais e inicialmente vazias. Idle usa o relógio do jogador. Walk, Jog e Sprint acompanham a fase visual da locomoção. Os ataques leves A, B e C e o pesado usam o tempo e a duração recebidos do servidor. A janela autorizada ocupa toda a animação exportada. Roll acompanha seus 14 ticks físicos de avanço. A troca de poses interpola as transformações locais por até 100 ms. A prévia avulsa usa o próprio relógio. Vida, dano, colisões e o intervalo de proteção continuam sob responsabilidade das regras do jogo.

| Ação | Duração autoritativa de referência | Impacto |
| --- | ---: | ---: |
| Light Attack A | 9 ticks | 4 |
| Light Attack B | 11 ticks | 5 |
| Light Attack C | 26 ticks | 14 |
| Heavy Attack | 25 ticks | 12 |
| Roll | 14 ticks de movimento e 14 de recuperação | — |

Durante um ataque, o runtime usa `quadro = duração_em_quadros × tempo_autorizado / duração_autorizada`. O fim ou cancelamento do estado volta à prioridade visual normal. Um arquivo ausente, inválido ou incompatível desativa a associação correspondente e registra o diagnóstico. O arquivo do projeto editável fica disponível para ajuste e nova exportação.

O caminho cobre o corpo R3 do jogador local em terceira pessoa. Os caminhos vanilla/CPM, os braços em primeira pessoa e outros jogadores mantêm seus fluxos existentes. Armaduras e itens dependem da compatibilidade do renderizador R3. A M003.E3 usa os clipes oficiais como fallback e mantém a iluminação no shaderpack existente.

## Projetos de exemplo

Importe o JSON pela biblioteca do Studio. Os exemplos usam a variante Classic.

- [`studio_aceno_runtime`](../validation/m003e1/examples/studio_aceno_runtime.json)
- [`studio_ataque_teste`](../validation/m003e1/examples/studio_ataque_teste.json)
- [`studio_idle_teste`](../validation/m003e1/examples/studio_idle_teste.json)

## QA no Forge

Execute em `minecraft/` com a fixture que contém o mundo `Global Survival one`.

```powershell
.\gradlew.bat --offline build
.\validation\m003e1\verify-studio.ps1 -Template '.logs/s002-verified/854x480-F' -RunRoot '.logs/m003e3-qa'
```

O roteiro completo passou no Classic com Oculus e no Slim com `-PtoeNoOculus`. Ele criou um projeto no editor, comparou matrizes dos ossos da prévia com as matrizes do personagem real, confirmou a espada e a armadura, alterou o braço e reexportou. Executou associações de Idle, Walk, Sprint, ataque leve A, ataque pesado e Roll. No ataque A e no pesado, o teste conferiu o clipe e a duração recebidos do servidor. No Roll, conferiu a fase visual durante o avanço autorizado. Após limpar as associações, confirmou a volta ao clipe original. Com tocha e lanterna nas mãos e um emissor cadastrado nas costas, comparou as posições de captura em dois quadros.

O build offline e os casos JVM do Studio passaram. A suíte de expansão registrou 30 verificações aprovadas de parkour e combate. Câmera, armaduras e Polymesh passaram nas 95 verificações de cada variante. A suíte de iluminação comparou parede, vidro, inventário e lanterna nas costas. A diferença RGB máxima atrás da parede opaca e nas regiões amostradas do inventário foi zero. No vidro, a diferença média na região frontal foi 14,62.

A rodada adicional com `-RuntimeOnly` passou nas duas variantes. Durante a pausa da prévia a 2×, o tempo do mundo avançou e o quadro da animação permaneceu fixo. Ao recarregar um recurso deliberadamente corrompido, o runtime desativou o binding e o R3 continuou renderizando.

Nas primeiras execuções, a fixture podia abrir o editor com um modelo diferente da skin efetiva do jogador. O teste passou a fixar e verificar a variante da skin antes de abrir o Studio. O equipamento da espada também passou a aguardar a transição de prontidão do servidor.

| Captura do Minecraft | Classic com Oculus | Slim sem Oculus |
| --- | --- | --- |
| Prévia com espada e armadura | [Classic](assets/m003_e3/classic-espada.png) | [Slim](assets/m003_e3/slim-espada.png) |
| Pose após reexportação | [Classic](assets/m003_e3/classic-reexportado.png) | [Slim](assets/m003_e3/slim-reexportado.png) |
| Ataque leve A associado | [Classic](assets/m003_e3/classic-ataque-a.png) | [Slim](assets/m003_e3/slim-ataque-a.png) |
| Roll associado | [Classic](assets/m003_e3/classic-roll.png) | [Slim](assets/m003_e3/slim-roll.png) |
| Animações originais restauradas | [Classic](assets/m003_e3/classic-original.png) | [Slim](assets/m003_e3/slim-original.png) |
| Equipamento de luz nas duas mãos | [Classic](assets/m003_e3/classic-luzes.png) | [Slim](assets/m003_e3/slim-luzes.png) |

## Desempenho

Medições na GTX 1050 Ti durante a rodada Forge. O Classic usou o shaderpack Fantasy Foundation. Os números de FPS e heap são amostras do cliente inteiro. Os tempos de skinning medem a chamada de renderização da malha do corpo.

| Variante | Amostragem média | Skinning original / personalizado | FPS original / personalizado | Heap original / personalizado |
| --- | ---: | ---: | ---: | ---: |
| Classic com Oculus | 0,020 ms | 0,642 / 0,734 ms | 82 / 82 | 1.480 / 1.114 MiB |
| Slim sem Oculus | 0,025 ms | 0,466 / 0,312 ms | 281 / 319 | 886 / 1.296 MiB |

A aprovação visual e de usabilidade fica com o usuário no Minecraft.
