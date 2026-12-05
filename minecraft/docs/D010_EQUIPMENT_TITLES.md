# D010 — Equipamento, títulos e waypoints

Execute `scripts/gradle.ps1 runClient --offline` a partir de `minecraft` para usar a instância habitual `minecraft/run`. O D010 é carregado por padrão. A aprovação em jogo continua pendente.

## Teste manual

1. Equipe um conjunto vanilla compatível com a classe e observe capacete, peitoral, calças e botas em terceira pessoa durante caminhada, corrida e esquiva. A camada vanilla acompanha o corpo animado R3. As malhas de armadura de classe permanecem no projeto.
2. Pressione **M**, crie um waypoint e abra **Waypoints**. Confira a busca, a ordenação e os controles independentes de rótulo e feixe. Selecione um destino descoberto na dimensão atual para confirmar a viagem. Compare com um destino de outra dimensão, que deve continuar visível na lista com a viagem desativada.
3. Fabrique uma espada, obtenha equipamento de um baú e examine nome, raridade, qualidade e afixos. Use um item anterior ao D010 e confirme que sua durabilidade atual e seus encantamentos foram preservados. Reabra o mundo e compare os valores.
4. Abra o inventário e selecione **Títulos**. Equipe um título desbloqueado, substitua-o por outro da mesma cadeia e tente equipar um sexto título. Reabra o mundo para verificar as seleções persistidas.

O QA automatizado roda em `run-placement-qa` com `-PtoePlacementTest -PtoeD010Qa`. Prefira um mundo descartável para aceitação. O número e os afixos do equipamento ficam gravados em `TowerGear` e os títulos nos dados RPG do personagem. Para reverter o teste, encerre o cliente, use a versão anterior do código e, se precisar recuperar o estado anterior do NBT, use uma cópia do mundo anterior ao teste.

## Probabilidades e fórmulas

| Origem | Comum | Incomum | Raro | Épico | Lendário |
| --- | ---: | ---: | ---: | ---: | ---: |
| Fabricação | 58% | 25% | 12% | 4% | 1% |
| Criatura comum | 55% | 25% | 14% | 5% | 1% |
| Criatura incomum | 47% | 26% | 18% | 7% | 2% |
| Elite | 35% | 28% | 22% | 11% | 4% |
| Minichefe | 26% | 26% | 25% | 16% | 7% |
| Guardião | 19% | 27% | 26% | 19% | 9% |
| Baú de masmorra fácil | 52% | 26% | 15% | 6% | 1% |
| Baú de masmorra média | 42% | 27% | 19% | 9% | 3% |
| Baú de masmorra difícil | 30% | 27% | 24% | 14% | 5% |

O multiplicador de base é o multiplicador da raridade vezes `1 + (qualidade - 50) × 0,004`. Em ordem de raridade, os multiplicadores são 1,00, 1,10, 1,25, 1,45 e 1,75. A migração atribui comum e qualidade 50 uma única vez. Os pares prefixos/sufixos são 1/0, 1/1, 2/2, 3/3 e 3/3. Os intervalos de tiers são 1, 1–2, 1–3, 1–4 e 4–5.

O combate incorpora dano direto físico, mágico e elemental ao cálculo de acerto já existente. Veneno e sangramento duram 100 ticks, causam dano a cada 20 ticks e conservam a intensidade maior quando reaplicados. A velocidade de ataque à distância reduz a duração da preparação e da animação proporcionalmente, com limite de 30%. Os tetos de cada efeito são aplicados no servidor.

### Comandos de QA

Com permissão de administrador, use `/toe item give minecraft:diamond_sword rare` e `/toe item give minecraft:diamond_sword legendary` para obter amostras. Segure o item e use `/toe item inspect` para ler seus dados. A concessão direta não incrementa os contadores de fabricação.

## Evidências

- Mundo descartável, framebuffer em janela de 1280 × 720. Cinco gerações forçadas de espada passaram nas verificações de quantidade de afixos, qualidade, dano preservado e estabilidade quando o gerador roda novamente. O exemplar lendário recebeu encantamento.
- A abertura da lista de waypoints e da tela de títulos foi confirmada pelos cliques nos pontos de entrada, com capturas em `run-placement-qa/screenshots/d010-*.png`. O conjunto vanilla de diamante e o feixe aparecem na mesma captura. A cadeia Hunter/Exterminator e a tentativa de equipar Ascendant bloqueado passaram.
- A leitura do NBT após o encerramento confirmou dez itens com metadados, todas as cinco raridades e Exterminator equipado no personagem do QA.
- Os scripts de regressão passaram em 60 regras de geometria e linha do tempo do combate e 109 verificações de direção, distância e limites da esquiva. Não houve benchmark comparativo de desempenho.
- A instância habitual carregou o mod e os recursos e chegou ao menu em 29,509 segundos, segundo o ModernFix. O SHA-256 de `run/options.txt` permaneceu igual e nenhum save pessoal foi aberto.

## Escopo e limites

- Cinco raridades, qualidade de 0 a 100 e 31 tipos de afixo implementados. A meta de 38 atributos ainda está aberta. A cadência por afixo está integrada aos ataques à distância da classe. Falta conferir os caminhos de reparo, bigorna e ferraria em jogo.
- A lista de 40 títulos, os cinco espaços de seleção, as cadeias exclusivas e os contadores persistentes estão implementados. Alguns efeitos são aproximações, e as 40 condições e bônus ainda precisam de uma matriz completa de validação.
- A renderização de armadura usa a camada vanilla do R3. Capacetes, peitorais, calças e botas de todas as combinações de modelo, pose e skin ainda requerem inspeção visual.
- Ainda faltam as verificações de viagem entre destinos, reabertura de save anterior em cópia, cinco slots preenchidos, tooltips raro e lendário, painel final de atributos e benchmark comparativo.
