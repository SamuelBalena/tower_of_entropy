# Limitações das dimensões temporárias

- A criação síncrona prepara a arena e pode causar um pico inicial no servidor. A liberação de espaço em disco ocorre de forma assíncrona após o fechamento nativo.
- As instâncias usam borda quadrada. A distância de visão pode gerar terreno além dela.
- O Guardião usa magma cube vanilla e ainda precisa de ajuste de dificuldade em gameplay. A entrada fica indisponível em Pacífico.
- Os comandos de debug cobrem criação, entrada, saída, listagem, inspeção e destruição. Comandos específicos de boss e limpeza não foram adicionados.
- Se o servidor for interrompido antes do primeiro registro persistente de uma instância, um diretório desconhecido poderá exigir recuperação manual.
