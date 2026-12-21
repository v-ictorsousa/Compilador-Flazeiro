# Escopo e tabela de símbolos - Flazeiro (CP4)

## 1. Ambiente em cada ponto do programa

Programa usado (test/programas/sombreamento.flz):

1  int x = 1;  
2  int soma(int a, int b) {  
3      return a + b;  
4  }  
5  void calcula(int n) {  
6      int y = x;  
7      {  
8          int x = n;  
9          {  
10             int y = x + 1;  
11             x = soma(y, n);  
12         }  
13         y = x;  
14     }  
15     x = y;  
16 }

Ambiente depois de cada declaração e de cada fechamento de bloco (escopo interno à esquerda, G é o global):

Linha 1: G = { x@1 }  
Linha 2: { a@2, b@2 } :: G = { x@1, soma@2 }  
Linha 4: G = { x@1, soma@2 }  
Linha 5: { n@5 } :: G = { x@1, soma@2, calcula@5 }  
Linha 6: { n@5, y@6 } :: G  
Linha 8: { x@8 } :: { n@5, y@6 } :: G  
Linha 10: { y@10 } :: { x@8 } :: { n@5, y@6 } :: G  
Linha 12: { x@8 } :: { n@5, y@6 } :: G  
Linha 14: { n@5, y@6 } :: G  
Linha 16: G = { x@1, soma@2, calcula@5 }

Resolução dos usos:

Linha 3: a@2, b@2  
Linha 6: x@1  
Linha 8: n@5  
Linha 10: x@8  
Linha 11: x@8, soma@2, y@10, n@5  
Linha 13: y@6, x@8 (o y@10 já saiu de escopo)  
Linha 15: x@1, y@6 (o x@8 já saiu de escopo)

## 2. O que o Symbol guarda

name: o nome, usado na busca e nas mensagens de erro.  
kind: VAR, PARAM, FUNC ou PROC (função void). Vai ser usado na checagem de tipos, por exemplo para não deixar chamar uma variável.  
decl: o nó da declaração (DeclVar, Param ou DeclFunc). A identificação usa a linha dele na mensagem de redeclaração, e a checagem de tipos vai ler o tipo e os parâmetros nesse nó.  
level: o nível do escopo (0 é o global). Vai ser usado na geração de código para separar variável global de local.  
type e offset: já existem na classe, mas ficam vazios até a checagem de tipos e a geração de código.

O Flazeiro não tem const nem passagem por referência, então não foi preciso acrescentar nada. Na AST, o campo decl foi colocado em Id, Atrib e Chamada, porque são os três nós onde um nome é usado.

## 3. Implementação da tabela

Escolhemos a pilha de mapas (StackSymbolTable). É a mais simples de escrever e entender, e como os programas têm poucos níveis de bloco, percorrer a pilha no lookup é barato. Também não precisamos guardar os escopos depois de fechados, porque a informação fica na AST.

declare usa putIfAbsent, então não substitui uma declaração existente. lookup e lookupLocal devolvem null quando não acham o nome ou quando não há escopo aberto. closeScope e declare sem escopo aberto lançam IllegalStateException com mensagem, porque isso seria erro no visitor e não no programa analisado.

As mensagens de erro seguem a ordem do texto, nos formatos "linha L: 'nome' já declarado neste escopo (linha P)" e "linha L: 'nome' não declarado".

## 4. Decisões de projeto

Sombreamento: um bloco interno pode esconder um nome externo, mas redeclarar no mesmo escopo é erro. A alternativa era proibir o sombreamento, como o Java faz. Mantivemos o comportamento do C. Teste: int x = 1; void f() { int x = 2; { int x = 3; x = 4; } x = 5; } resolve x = 4 para o x@5 e x = 5 para o x@3, sem erros.

Declarar antes de usar: o uso precisa vir depois da declaração, com uma passada só. A alternativa era deixar o nome visível no bloco inteiro com uma passada prévia, mas isso complica sem necessidade. Uma variável também não existe dentro do próprio inicializador. Teste: void f() { y = 1; int y = 2; y = 3; int z = z; } dá erro em y na linha 2 e em z na linha 5.

Funções mutuamente recursivas: não são permitidas. A recursão direta funciona porque o nome da função é declarado antes de abrir o escopo dela. A alternativa era uma passada prévia declarando todas as funções, mas a gramática não tem protótipo e isso iria contra a decisão anterior. Teste: void par(int n) { impar(n - 1); } void impar(int n) { par(n - 1); } dá 'impar' não declarado.

Parâmetros e corpo: ficam no mesmo escopo, então o bloco do corpo não abre um escopo novo (os blocos dentro dele abrem). A alternativa era o corpo ter escopo próprio, o que permitiria esconder um parâmetro, e isso normalmente é engano. Teste: void f(int a) { int a = 1; } dá 'a' já declarado neste escopo.

Espaços de nomes: variáveis e funções dividem um só, como em C. A alternativa eram dois espaços separados, mas com um só cada nome tem um único significado em cada ponto. Teste: int f = 0; void f() { } dá 'f' já declarado neste escopo. Uma variável local f dentro de outra função é permitida, porque fica em outro escopo.
