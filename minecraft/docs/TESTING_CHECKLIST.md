# QA de dimensões temporárias

Use mundos descartáveis. A suíte de integração é executada na pasta `minecraft` com `.\scripts\gradle.ps1 runClient --offline -PtoePlacementTest -PtoeTemporaryDimensionQa -PtoeExternalStage=5 -PtoeCuriosBelt -PtoePlacementElytra`. A suíte coloca o bloco de entrada, aciona sua interação, verifica duas instâncias simultâneas, compara alturas do solo e testa o descarte. A execução em `run-placement-qa` fica separada da pasta de jogo habitual.

## Resultados observados

O `runClient --offline` habitual abriu em `minecraft/run` com Infiniverse 1.0.0.5, Polymesh R3 e Fantasy Foundation. O ModernFix registrou 33,3 s de inicialização. A verificação do cliente habitual parou no menu principal e o SHA-256 de `run/options.txt` continuou igual. [Log de inicialização](../.logs/temporary-dimension-normal-client.log)

Duas execuções do ciclo completo passaram em cliente integrado. A última verificou 14 condições, incluindo borda isolada de 1.000 blocos, duas instâncias simultâneas, seed distinta, rejeição de zumbi e aceitação de magma cube, chegada do nível ao cliente, abertura da saída pelo Guardião, retorno, preservação da arma equipada e da XP e remoção dos dois diretórios. Na última passagem, as alturas do solo na coluna (31, 31) foram 64 e 72. A captura de 1280 × 720 mostra a plataforma carregada. A criação levou aproximadamente um segundo por instância nessa passagem. O log também registrou atraso na thread do servidor durante o ciclo. [Log de execução](../.logs/temporary-dimension-capture-qa.log) · [Captura](../run-placement-qa/screenshots/temporary-volcanic-qa.png)

Na reabertura de uma cópia de QA, as duas dimensões voltaram ao registro com seed e borda próprias. O personagem voltou à dimensão onde estava quando o cliente fechou e pôde retornar ao Overworld. As quatro verificações desse roteiro passaram. [Log de reabertura](../.logs/temporary-dimension-recovery-retest.log)

Faltam ensaios prolongados de spawn e desempenho, multiplayer com dois clientes, servidor dedicado, perda de conexão durante uma partida, reinício com Guardião derrotado e recuperação após crash.
