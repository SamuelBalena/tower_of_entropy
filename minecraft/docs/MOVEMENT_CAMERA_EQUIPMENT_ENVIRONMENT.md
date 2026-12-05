# Movimento, câmera, equipamento e ambiente

## Voo e câmera

A planagem usa a borda de pressionamento do keybinding de pulo. O salto seguido de um novo toque no ar, ou dois toques durante uma queda livre, solicita a Elytra. Uma solicitação no trecho ascendente dura até 12 ticks e aguarda a descida. O servidor conserva a física, o desgaste e a verificação do equipamento vanilla. O evento de ataque cancela o tipo específico `minecraft:fly_into_wall`. O wall slide recebe o voo somente quando encontra colisão horizontal e contato válido pelas regras existentes.

O R3 reutiliza as matrizes locais do rig para estender as pernas e orientar a cabeça separadamente do tronco. A inclinação da raiz passa a seguir o sinal da pose de voo em coordenadas Y-up. O mesmo renderer desenha a armadura e a camada de asas. O jogador entra em terceira pessoa traseira e pode alternar normalmente. A câmera de ombro usa diretamente yaw e pitch da câmera nativa. No mantle, uma âncora conserva o ponto de acompanhamento e sua contribuição é amortecida ao sair da subida. As rotinas nativas de bobbing e impacto ficam suspensas durante esse estado.

## Equipamento real

A mão principal resolve a arma do índice dedicado 5 durante o estado armado. As leituras e escritas do equipamento apontam para o mesmo slot. Tab reutiliza a máquina de estados de combate e move visualmente a arma entre o torso e a mão. A postura preserva a mão secundária. Em voo, a hotbar continua disponível para foguetes. Os dois lados precisam do protocolo de ações 16.

`ActiveTools` usa as tags vanilla de ferramenta adequada e as pilhas reais dos slots dedicados para velocidade, colheita e desgaste. O clique direito em terra compatível usa a enxada dedicada quando a mão rápida está vazia. A máquina de mineração continua sendo a do jogo. O sistema reutiliza `chop` do Polymesh para machado e picareta. Pá e enxada usam o movimento nativo quando aplicável. A auditoria encontrou nomes de candidatos no inventário de assets, mas nenhum arquivo exportado e integrado com aqueles identificadores.

## Ambiente

`VineFoundation` usa a folha que suporta a vinha no decorador da árvore para escolher uma de doze variantes com IDs próprios. Cada variante usa a física nativa da vinha e mantém sua cor como bloco e item. Vinhas antigas continuam no save e recebem a cor da folha de suporte quando ela é encontrada. As paletas de gramado dos sete biomas exclusivos seguem suas folhagens predominantes, com variação espacial determinística e mistura nativa de biomas. A cartografia usa a mesma variação cromática.

No ZIP do Fantasy Foundation, apenas `shaders/block.properties` mudou. As variantes de vinha entram na classe de vento existente. A auditoria W004 encontrou decorações geológicas de classes diferentes, incluindo seixos, pedras, cristais e afloramentos. A geração dos GOs depende da identificação exata do grupo referido pelo desenvolvedor.

## Teste manual e reversão

Em `minecraft`, execute `.\scripts\gradle.ps1 runClient`. Teste em Sobrevivência com Elytra e equipamentos dedicados. Use dois toques independentes na tecla de pulo para a planagem, o controle de perspectiva para alternar a câmera e Tab para sacar ou guardar a arma. Quebre blocos com ferramentas dedicadas e confira o desgaste no inventário. Use clique direito com a mão rápida vazia para testar a enxada.

Antes de voltar a uma revisão sem `VineFoundation`, mantenha um backup do save. Mundos salvos com as novas variantes dependem de seus IDs. O ZIP anterior do shader está arquivado em `.logs/movement-refinement/Fantasy Foundation-before.zip`.

## Validação na instância jogável

Os testes usaram a cópia descartável `Movement QA` no `runClient` habitual, em janela com framebuffer de 1280 × 720 confirmado pelas capturas F2. O cliente carregou o Fantasy Foundation e o modelo Steve R3. O Gradle compila a entrega, com `test NO-SOURCE` neste projeto.

| Cenário | Resultado observado |
| --- | --- |
| Planagem | Segurar Espaço manteve a queda. Dois toques ativaram `FallFlying`. A captura `verified-r3-flight.png` mostra a pose R3 com as pernas estendidas e as asas acima do corpo. |
| Dano | O servidor recusou `fly_into_wall` e aceitou 5 pontos de dano genérico. |
| Colisão com parede | A aproximação com foguete resultou em contato com a parede e saída do voo com 20 pontos de vida. A queda após soltar a parede ainda causou dano. |
| Câmera | Terceira pessoa traseira ao entrar e alternância manual pelo F5. |
| Picareta | Pedra quebrada, um ponto de desgaste na picareta dedicada e 16 pedregulhos preservados no slot rápido. |
| Enxada | Terra preparada pelo clique direito com a hotbar vazia e um ponto de desgaste no slot dedicado. |
| Espada | Tab sacou a espada dedicada. Um ataque registrou uma aceitação, um impacto e um acerto. O desgaste foi de 7 para 8 e a pilha de 16 pedregulhos da hotbar permaneceu intacta. |
| Vinhas | Variantes azul e rosa carregadas juntas. A coleta com tesoura devolveu o item azul com o ID da variante. |
| Árvore decorada | O servidor executou `/place feature towerofentropy:w006_enchanted_lakes_tree_0` na plataforma de QA. |

O mundo descartável foi arquivado fora de `run/saves`. Os hashes SHA-256 de `New World/level.dat`, `options.txt` e `oculus.properties` coincidiram com os registrados antes do teste. O shader instalado tem o mesmo hash do ZIP atualizado no projeto.

Os logs e o pacote `TOE_Movement_Capturas.zip` estão em `.logs/movement-refinement`. A matriz comparativa de desempenho e a validação de wall jump, mantle, machado e pá, crescimento das vinhas, biomas recém-gerados e interações cruzadas com morte e fast travel continuam pendentes. A retirada dos GOs depende da identificação do conjunto rejeitado. A aprovação visual e funcional é manual.
