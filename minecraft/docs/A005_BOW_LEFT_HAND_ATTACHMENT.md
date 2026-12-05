# A005.5 · Empunhadura visual do arco

No mundo, equipe o arco no slot dedicado e use **Tab** para sacar. Teste em primeira pessoa e alterne **F5** para a terceira. Caminhe, corra, pule e prepare um disparo com o botão direito. O escudo, quando equipado, continua no slot de offhand e volta a aparecer ao guardar ou trocar o arco.

O R3 reconhecia a mão esquerda pelo prefixo do clipe `bow_`. Caminhada, sprint, salto e outras ações escolhem clipes de locomoção, que antes voltavam à mão padrão. `BowVisual` resolve o arco pela pilha equipada ou pela mão que o está usando. A decisão vale no encaixe Polymesh R3 e na apresentação vanilla de primeira e terceira pessoa. A máscara visual evita desenhar escudo ou outro arco na empunhadura e libera a mão direita durante a puxada.

O encaixe usa o antebraço esquerdo do rig e o cabo central do modelo bidimensional do arco. Em repouso, a rotação local parte de −72° no eixo Y e −20° no eixo Z da peça. O ângulo aparente depende da pose do antebraço e da câmera. Em movimento, o cabo acompanha o antebraço animado. Na puxada, a orientação interpola por seis ticks em direção ao plano da mira. A recuperação retorna à orientação de transporte. As pernas continuam usando a pose de locomoção quando o personagem mira em movimento.

O slot principal, a lógica do Arqueiro, o disparo e a trajetória continuam nos fluxos preexistentes. O servidor conserva a pilha real e o escudo. A animação de armazenamento permanece no encaixe existente.

Em uma cópia de QA, o cliente registrou arco sacado com armadura e escudo, repouso, caminhada, puxada em primeira e terceira pessoa e recuperação. A primeira pessoa mantém a apresentação nativa da puxada, com o arco à esquerda. A gravação usa quadros reais do cliente. A validação visual formal de sprint, salto, queda, rolamento e todas as variantes de equipamento fica para a avaliação manual. [Repouso frontal](../.logs/bow-radar-bench/screenshots/bow-idle-front.png) · [Caminhada](../.logs/bow-radar-bench/screenshots/bow-walk.png) · [Puxada](../.logs/bow-radar-bench/screenshots/bow-draw-third-person.png) · [Gravação](../.logs/bow-radar-bench/bow-transitions.gif)

Para reverter, remova o delta do arco em `PlayerRendererR3.java`, `VisualContext.java` e `META-INF/coremods.json`, e retire os novos `BowVisual.java` e `coremods/bow_visual.js`. Preserve as alterações locais anteriores nos arquivos compartilhados.
