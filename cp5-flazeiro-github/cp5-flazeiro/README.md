# Verificador de tipos - Flazeiro (CP5)

## Como rodar

Compilar: javac -encoding UTF-8 -d bin src\*.java src\ast\*.java src\visitor\*.java src\semantica\*.java test\*.java  
Testes do CP5: java -cp bin VerificadorTest  
Um programa: java -cp bin Main test\programas\varios_erros.txt  
Regressão: java -cp bin IdentificacaoTest, java -cp bin AstTest e java -cp bin ParserTest

## Como os tipos estão representados

Classe Type (src/semantica/Type.java): uma constante para cada tipo, INT, DOUBLE, BOOL, CHAR, STRING, VOID (comandos e procedimentos) e ERROR (expressão que já teve erro). Os tipos são comparados com ==. Type.of converte o nome escrito no programa ("int") para a constante.

Classe FuncType (src/semantica/FuncType.java): a assinatura de uma função, com os tipos dos parâmetros e o tipo de retorno. Procedimento é retorno VOID.

Onde o tipo fica guardado: no Symbol (campo type), que a passada de identificação preenche ao declarar (o tipo da variável ou do parâmetro, ou o FuncType da função), e em cada expressão da AST (campo type de Expr), que o Checker preenche. Esse campo foi a única mudança na hierarquia de nós.

## Onde ficam as regras

src/semantica/Types.java tem a tabela de operadores (binary e unary) e a compatibilidade (assignable, em que a única conversão é int para double e ERROR é aceito dos dois lados).

src/semantica/Checker.java é o verificador, um Visitor<Type> que roda depois da identificação. Cada regra fica num método:

LIT-INT, LIT-DOUBLE, LIT-BOOL, LIT-CHAR, LIT-STRING: visitLiteral  
ID, ID-ERRO e o uso de função sem parênteses: visitId  
ARIT-INT, ARIT-DOUBLE, CONCAT, REL-NUM, REL-CHAR, IGUAL, IGUAL-NUM, E-OU: visitBin, que usa Types.binary  
NAO, NEG: visitUnario, que usa Types.unary  
ATRIB: visitAtrib  
DECL (declaração com inicializador): visitDeclVar  
IF, WHILE: visitIf, visitWhile e condicao  
RETURN: visitRetorno, que usa o contexto guardado em visitDeclFunc  
CHAMADA: visitChamada (em expressão) e visitCmdChamada (como comando), as duas usando checarChamada

Onde está cada decisão:

1, 3 e 8 (int para double, bool fora da aritmética, coerção nos argumentos): Types.assignable e Types.binary  
2, 4 e 5 (char com int, strings, == entre tipos): Types.binary  
6 (função como comando): visitCmdChamada, que descarta o valor  
7 (recursão mútua): não existe código novo, porque a identificação do CP4 já reporta o nome não declarado  
9 (return): o campo viuReturn, marcado em visitRetorno e conferido no fim de visitDeclFunc  
10 (mesmo nome): a redeclaração da identificação do CP4  
11 (nome de função sem parênteses): visitId  

Variáveis sem valor: o conjunto semValor no Checker. Uma declaração sem inicializador entra no conjunto e sai quando a variável recebe valor. No if vale a união dos dois ramos, e o corpo do while não conta. Usar uma variável do conjunto gera um aviso, uma vez por variável.

## Mensagens

São acumuladas e ordenadas por linha. Na mesma linha, as da identificação vêm primeiro. A saída termina com "N erro(s), M aviso(s)". Os formatos são estes:

linha L: tipos incompatíveis em 'op': T1 e T2  
linha L: operando incompatível em 'op': T  
linha L: tipos incompatíveis na atribuição a 'x': T1 recebe T2  
linha L: tipos incompatíveis na inicialização de 'x': T1 recebe T2  
linha L: condição de 'if' deve ser bool, mas é T  
linha L: 'f' devolve T1, mas 'return' dá T2  
linha L: 'return' sem valor em 'f', que devolve T  
linha L: procedimento 'p' não devolve valor  
linha L: função 'f' não tem 'return'  
linha L: 'f' espera N argumento(s), recebeu M  
linha L: argumento K de 'f': esperado T1, veio T2  
linha L: 'n' não é função (é variável int)  
linha L: 'p' é procedimento e não devolve valor  
linha L: 'f' é função e só pode ser usada com parênteses  
linha L: 'f' é função e não pode receber valor  
linha L: aviso: 'x' pode estar sem valor

Se houver algum erro (não aviso), o Main avisa que o compilador não segue para a geração de código.

## O que o Flazeiro não tem

A linguagem não tem print, read, break nem funções aninhadas, então essas regras não foram implementadas, e a gramática não foi mudada. O teste nivel_acima.txt mostra uma função usando variáveis do nível acima, que no Flazeiro é o global.

## Representação na TAM (registrada, não implementada)

int, bool e char ocupam uma palavra. double vai ocupar duas palavras, com operações feitas por rotinas próprias. string vai ser o endereço (uma palavra) de uma sequência de caracteres. A conversão de int para double vai ser emitida pelo gerador quando o nó for double e o filho for int.
