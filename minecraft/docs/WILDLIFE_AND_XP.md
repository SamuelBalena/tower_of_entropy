# Fauna, experiência e pontos de atributo

O Overworld repõe fauna terrestre durante a exploração. Uma célula de 4 × 4 chunks mede 64 × 64 blocos de superfície. A meta é de quatro animais por célula, o equivalente a um animal para cada 1.024 blocos de superfície. A reposição tenta preencher células próximas que estejam abaixo dessa meta, com um limite de 36 animais na vizinhança do jogador e até um nascimento extra por jogador por segundo.

O sistema busca posições entre 32 e 96 blocos do jogador em chunks que já simulam entidades. A fauna segue as listas dos biomas, o substrato, a luz, a borda e a regra `doMobSpawning`. Seis biomas próprios ganharam espécies terrestres adicionais. As configurações de spawn das dungeons continuam separadas. A meta por célula é um parâmetro de reposição, e o número encontrado varia conforme o terreno, a fauna que já existe e quanto tempo a área fica em simulação.

As recompensas de abate agora recebem um multiplicador padrão de **1,75×**, tanto no XP RPG quanto nas orbes dos mobs abatidos pelo jogador. O cálculo RPG continua considerando nível, raridade e a penalidade de diferença de nível. Os próximos níveis concedem **quatro pontos**, inclusive em mundos cujo arquivo ainda contém o valor padrão antigo de três. Pontos já distribuídos e níveis já alcançados são preservados.

Para testar, rode `scripts/gradle.ps1 runClient --offline` em `minecraft` e use um mundo descartável. Explore a superfície dos biomas com fauna, derrote um mob e suba um nível para conferir o saldo em **Atributos**. O QA roda separadamente com `-PtoePlacementTest -PtoeWildlifeQa`.

Para reverter toda a alteração, reinstale a revisão anterior com o cliente fechado. Para reverter apenas o multiplicador de XP, use `mobXpMultiplier = 1.0` em `serverconfig/towerofentropy-rpg-server.toml` no mundo.

O QA em janela com framebuffer de 1280 × 720 registrou 14 nascimentos do sistema de reposição em um mundo descartável com seed 42. Foram sete galinhas, quatro ovelhas, dois coelhos e uma vaca. A amostra confirma que a reposição funciona e cobre uma única região. O teste de progressão confirmou 17 XP RPG em um abate de referência, nove pontos em orbes para uma recompensa base de cinco e quatro pontos no nível seguinte. Os scripts de regressão passaram em 60 regras de combate e 109 verificações de esquiva.
