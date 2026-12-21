# Gramática do Flazeiro — Checkpoint 2

**Construção de Compiladores · Checkpoint 2 — análise sintática (parser recursivo descendente)**

Este documento reúne: a gramática final (BNF), as correções feitas (antes/depois), a tabela FIRST/FOLLOW de todo não-terminal e a verificação da condição LL(1), não-terminal por não-terminal. O parser (`src/Parser.java`) implementa exatamente esta gramática. As tabelas (FIRST, FOLLOW, verificação LL(1)) foram calculadas por ponto fixo e podem ser reproduzidas com `python3 tools/ll1.py`.

## 0. Convenções

- **Terminais** são os `TokenType` produzidos pelo scanner do CP1 (sem alteração). Correspondência com os lexemas:

```
ID  NUM  STRING_LIT  CHAR_LIT           identificador, número, "string", 'c'
INT DOUBLE BOOL CHAR STRING_TYPE VOID   int double bool char string void
IF ELSE WHILE RETURN TRUE FALSE         if else while return True False
ASSIGN EQ NEQ LT LE GT GE NOT           =  ==  !=  <  <=  >  >=  !
PLUS MINUS STAR SLASH AND OR            +  -  *  /  &&  ||
LPAREN RPAREN LBRACE RBRACE SEMI COMMA  (  )  {  }  ;  ,
EOF                                     fim do arquivo
```

- **Não-terminais** estão em minúsculas. `ε` é a produção vazia. `$` marca o fim da entrada no cálculo de FOLLOW.
- Tokens `ERROR` do scanner (erros léxicos) já são reportados pelo próprio scanner; o parser os descarta e só enxerga tokens válidos.

## 1. Gramática final (sem recursão à esquerda, fatorada, LL(1))

```
programa           → lista_decl EOF
lista_decl         → decl lista_decl
                   | ε
decl               → tipo ID decl_resto
                   | VOID ID func_resto
decl_resto         → func_resto
                   | var_resto
func_resto         → LPAREN params RPAREN bloco
var_resto          → init_opt SEMI
init_opt           → ASSIGN expr
                   | ε
tipo               → INT
                   | DOUBLE
                   | BOOL
                   | CHAR
                   | STRING_TYPE
params             → lista_params
                   | ε
lista_params       → param lista_params_cauda
lista_params_cauda → COMMA param lista_params_cauda
                   | ε
param              → tipo ID
bloco              → LBRACE lista_cmd RBRACE
lista_cmd          → cmd lista_cmd
                   | ε
cmd                → decl_local
                   | if_cmd
                   | while_cmd
                   | return_cmd
                   | bloco
                   | ID cmd_id SEMI
cmd_id             → ASSIGN expr
                   | LPAREN args RPAREN
decl_local         → tipo ID var_resto
if_cmd             → IF LPAREN expr RPAREN bloco else_opt
else_opt           → ELSE else_corpo
                   | ε
else_corpo         → bloco
                   | if_cmd
while_cmd          → WHILE LPAREN expr RPAREN bloco
return_cmd         → RETURN ret_valor SEMI
ret_valor          → expr
                   | ε
args               → lista_args
                   | ε
lista_args         → expr lista_args_cauda
lista_args_cauda   → COMMA expr lista_args_cauda
                   | ε
expr               → or_expr
or_expr            → and_expr or_cauda
or_cauda           → OR and_expr or_cauda
                   | ε
and_expr           → eq_expr and_cauda
and_cauda          → AND eq_expr and_cauda
                   | ε
eq_expr            → rel_expr eq_cauda
eq_cauda           → EQ rel_expr eq_cauda
                   | NEQ rel_expr eq_cauda
                   | ε
rel_expr           → add_expr rel_cauda
rel_cauda          → LT add_expr rel_cauda
                   | LE add_expr rel_cauda
                   | GT add_expr rel_cauda
                   | GE add_expr rel_cauda
                   | ε
add_expr           → mul_expr add_cauda
add_cauda          → PLUS mul_expr add_cauda
                   | MINUS mul_expr add_cauda
                   | ε
mul_expr           → unario mul_cauda
mul_cauda          → STAR unario mul_cauda
                   | SLASH unario mul_cauda
                   | ε
unario             → NOT unario
                   | MINUS unario
                   | primario
primario           → NUM
                   | STRING_LIT
                   | CHAR_LIT
                   | TRUE
                   | FALSE
                   | LPAREN expr RPAREN
                   | ID primario_id
primario_id        → LPAREN args RPAREN
                   | ε
```

### Decisões de projeto da sintaxe

- **Nível superior**: uma lista de declarações, cada uma é uma *função* (`tipo ID ( params ) bloco` ou `void ID ( params ) bloco`) ou uma *variável global* (`tipo ID [= expr] ;`). Funções e variáveis começam igual (`tipo ID`), por isso a decisão é adiada com `decl_resto` (fatoração).
- **Corpo de `if`, `else` e `while` é sempre um `bloco` `{ ... }`**. Isso elimina a ambiguidade do *else* pendente (ver Seção 2.3) e mantém a gramática LL(1).
- **`else if`** é permitido via `else_corpo → bloco | if_cmd`.
- **Atribuição e chamada são comandos**, não expressões: `x = expr ;` e `f(args) ;`. Os dois começam com `ID`, então são fatorados em `ID cmd_id ;`. Chamadas dentro de expressões (`soma(1, 2)`) usam `primario_id`.
- **Precedência de operadores** (do menor para o maior): `||`, `&&`, `== !=`, `< <= > >=`, `+ -`, `* /`, unários `! -`, primários. Todos os binários são associativos à esquerda (a cauda `X_cauda` repete o padrão).
- `return` aceita valor opcional (`ret_valor → expr | ε`): retorno **com e sem valor** pertence à sintaxe; checar se bate com o tipo da função é tarefa da análise semântica, não do parser.
- Fora do escopo desta etapa (não pedidos): `for`, arrays, atribuição como expressão, operador `%`.

## 2. Correções aplicadas: versão "antes" e "depois"

A primeira versão "natural" da gramática (a que escreveríamos de cabeça, como na especificação léxica) tinha três problemas. Rodamos o verificador de LL(1) nela e ele apontou exatamente estas violações:

### 2.1 Recursão à esquerda (expressões e listas)

**Antes** (recursiva à esquerda, direta):

```
add_expr → add_expr PLUS mul_expr
         | add_expr MINUS mul_expr
         | mul_expr
lista_args → lista_args COMMA expr
           | expr
```

Problema: as alternativas `add_expr PLUS mul_expr` e `mul_expr` começam pelo mesmo conjunto de tokens, então o parser não consegue escolher olhando 1 token — e, se traduzido ao pé da letra, `parseAddExpr()` chamaria a si mesmo antes de consumir qualquer token (loop infinito).

Violação (a) encontrada pelo verificador em: `expr`, `and_expr`, `eq_expr`, `rel_expr`, `add_expr`, `mul_expr`, `lista_args`, `lista_params`. Exemplo: FIRST(`add_expr PLUS mul_expr`) ∩ FIRST(`mul_expr`) = { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE }.

**Depois** (transformação padrão `A → A α | β` ⟹ `A → β A'`, `A' → α A' | ε`):

```
add_expr → mul_expr add_cauda
add_cauda → PLUS mul_expr add_cauda
          | MINUS mul_expr add_cauda
          | ε
lista_args → expr lista_args_cauda
lista_args_cauda → COMMA expr lista_args_cauda
                 | ε
```

O mesmo padrão foi aplicado aos 6 níveis de expressão (`or`, `and`, `eq`, `rel`, `add`, `mul`) e às listas de parâmetros e de argumentos.

### 2.2 Fatoração à esquerda (prefixos comuns)

**Antes:**

```
decl → tipo ID LPAREN params RPAREN bloco
     | tipo ID init_opt SEMI
     | VOID ID LPAREN params RPAREN bloco
primario → NUM
         | STRING_LIT
         | CHAR_LIT
         | TRUE
         | FALSE
         | LPAREN expr RPAREN
         | ID
         | ID LPAREN args RPAREN
cmd → ... | ID ASSIGN expr SEMI | ID LPAREN args RPAREN SEMI | ...
```

Problemas encontrados:

- `decl`: as duas primeiras alternativas (função e variável) começam com `tipo ID`; FIRST em comum = { BOOL, CHAR, DOUBLE, INT, STRING_TYPE }.
- `cmd`: atribuição e chamada começam com `ID`; FIRST em comum = { ID }.
- `primario`: `ID` e `ID ( args )` começam com `ID`; FIRST em comum = { ID }.

**Depois** (extrai-se o prefixo comum e adia-se a decisão para o que vem depois):

```
decl → tipo ID decl_resto
     | VOID ID func_resto
decl_resto → func_resto
           | var_resto
cmd_id → ASSIGN expr
       | LPAREN args RPAREN
primario_id → LPAREN args RPAREN
            | ε
```

### 2.3 Else pendente (violação da cláusula (c))

**Antes:**

```
if_cmd → IF LPAREN expr RPAREN cmd else_opt
else_opt → ELSE cmd
         | ε
```

Problema: `else_opt` é anulável e `ELSE` ∈ FOLLOW(`else_opt`) (um `if` sem else pode estar dentro de outro `if` que tem else). Então, ao ver `ELSE`, as duas escolhas — consumir o `else` ou derivar ε — são possíveis: é o clássico *else* pendente. O verificador reportou: FIRST(`ELSE cmd`) ∩ FOLLOW(`else_opt`) = { ELSE } ≠ ∅.

**Depois:** o corpo do `if` passa a ser obrigatoriamente um `bloco` (que termina em `}`), então um `else` só pode se ligar ao `if` imediatamente anterior:

```
if_cmd → IF LPAREN expr RPAREN bloco else_opt
else_opt → ELSE else_corpo
         | ε
else_corpo → bloco
           | if_cmd
```

Agora ELSE ∉ FOLLOW(`else_opt`) (ver tabela da Seção 3) e a cláusula (c) é satisfeita.

## 3. Tabela FIRST / FOLLOW

Calculada por ponto fixo (anuláveis → FIRST → FOLLOW). A coluna *Anulável* indica se o não-terminal deriva ε.

| Não-terminal | Anulável | FIRST | FOLLOW |
|---|---|---|---|
| `programa` | não | { BOOL, CHAR, DOUBLE, EOF, INT, STRING_TYPE, VOID } | { $ } |
| `lista_decl` | sim | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE, VOID } | { EOF } |
| `decl` | não | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE, VOID } | { BOOL, CHAR, DOUBLE, EOF, INT, STRING_TYPE, VOID } |
| `decl_resto` | não | { ASSIGN, LPAREN, SEMI } | { BOOL, CHAR, DOUBLE, EOF, INT, STRING_TYPE, VOID } |
| `func_resto` | não | { LPAREN } | { BOOL, CHAR, DOUBLE, EOF, INT, STRING_TYPE, VOID } |
| `var_resto` | não | { ASSIGN, SEMI } | { BOOL, CHAR, DOUBLE, EOF, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, VOID, WHILE } |
| `init_opt` | sim | { ASSIGN } | { SEMI } |
| `tipo` | não | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } | { ID } |
| `params` | sim | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } | { RPAREN } |
| `lista_params` | não | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } | { RPAREN } |
| `lista_params_cauda` | sim | { COMMA } | { RPAREN } |
| `param` | não | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } | { COMMA, RPAREN } |
| `bloco` | não | { LBRACE } | { BOOL, CHAR, DOUBLE, ELSE, EOF, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, VOID, WHILE } |
| `lista_cmd` | sim | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RETURN, STRING_TYPE, WHILE } | { RBRACE } |
| `cmd` | não | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RETURN, STRING_TYPE, WHILE } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `cmd_id` | não | { ASSIGN, LPAREN } | { SEMI } |
| `decl_local` | não | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `if_cmd` | não | { IF } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `else_opt` | sim | { ELSE } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `else_corpo` | não | { IF, LBRACE } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `while_cmd` | não | { WHILE } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `return_cmd` | não | { RETURN } | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RBRACE, RETURN, STRING_TYPE, WHILE } |
| `ret_valor` | sim | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { SEMI } |
| `args` | sim | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { RPAREN } |
| `lista_args` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { RPAREN } |
| `lista_args_cauda` | sim | { COMMA } | { RPAREN } |
| `expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { COMMA, RPAREN, SEMI } |
| `or_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { COMMA, RPAREN, SEMI } |
| `or_cauda` | sim | { OR } | { COMMA, RPAREN, SEMI } |
| `and_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { COMMA, OR, RPAREN, SEMI } |
| `and_cauda` | sim | { AND } | { COMMA, OR, RPAREN, SEMI } |
| `eq_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { AND, COMMA, OR, RPAREN, SEMI } |
| `eq_cauda` | sim | { EQ, NEQ } | { AND, COMMA, OR, RPAREN, SEMI } |
| `rel_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { AND, COMMA, EQ, NEQ, OR, RPAREN, SEMI } |
| `rel_cauda` | sim | { GE, GT, LE, LT } | { AND, COMMA, EQ, NEQ, OR, RPAREN, SEMI } |
| `add_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { AND, COMMA, EQ, GE, GT, LE, LT, NEQ, OR, RPAREN, SEMI } |
| `add_cauda` | sim | { MINUS, PLUS } | { AND, COMMA, EQ, GE, GT, LE, LT, NEQ, OR, RPAREN, SEMI } |
| `mul_expr` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { AND, COMMA, EQ, GE, GT, LE, LT, MINUS, NEQ, OR, PLUS, RPAREN, SEMI } |
| `mul_cauda` | sim | { SLASH, STAR } | { AND, COMMA, EQ, GE, GT, LE, LT, MINUS, NEQ, OR, PLUS, RPAREN, SEMI } |
| `unario` | não | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } | { AND, COMMA, EQ, GE, GT, LE, LT, MINUS, NEQ, OR, PLUS, RPAREN, SEMI, SLASH, STAR } |
| `primario` | não | { CHAR_LIT, FALSE, ID, LPAREN, NUM, STRING_LIT, TRUE } | { AND, COMMA, EQ, GE, GT, LE, LT, MINUS, NEQ, OR, PLUS, RPAREN, SEMI, SLASH, STAR } |
| `primario_id` | sim | { LPAREN } | { AND, COMMA, EQ, GE, GT, LE, LT, MINUS, NEQ, OR, PLUS, RPAREN, SEMI, SLASH, STAR } |

## 4. Verificação da condição LL(1), não-terminal por não-terminal

Para cada não-terminal com mais de uma alternativa verificamos: **(a)** FIRST das alternativas disjuntos entre si; **(b)** no máximo uma alternativa anulável; **(c)** se há alternativa anulável, o FIRST das demais é disjunto de FOLLOW do não-terminal. Não-terminais com uma única alternativa e sem ε satisfazem as três trivialmente.

### 4.1 FIRST de cada alternativa (evidência da cláusula (a))

| Não-terminal | Alternativa | FIRST(alternativa) |
|---|---|---|
| `lista_decl` | `decl lista_decl` | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE, VOID } |
| `lista_decl` | `ε` | ∅{ ε } |
| `decl` | `tipo ID decl_resto` | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } |
| `decl` | `VOID ID func_resto` | { VOID } |
| `decl_resto` | `func_resto` | { LPAREN } |
| `decl_resto` | `var_resto` | { ASSIGN, SEMI } |
| `init_opt` | `ASSIGN expr` | { ASSIGN } |
| `init_opt` | `ε` | ∅{ ε } |
| `tipo` | `INT` | { INT } |
| `tipo` | `DOUBLE` | { DOUBLE } |
| `tipo` | `BOOL` | { BOOL } |
| `tipo` | `CHAR` | { CHAR } |
| `tipo` | `STRING_TYPE` | { STRING_TYPE } |
| `params` | `lista_params` | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } |
| `params` | `ε` | ∅{ ε } |
| `lista_params_cauda` | `COMMA param lista_params_cauda` | { COMMA } |
| `lista_params_cauda` | `ε` | ∅{ ε } |
| `lista_cmd` | `cmd lista_cmd` | { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RETURN, STRING_TYPE, WHILE } |
| `lista_cmd` | `ε` | ∅{ ε } |
| `cmd` | `decl_local` | { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } |
| `cmd` | `if_cmd` | { IF } |
| `cmd` | `while_cmd` | { WHILE } |
| `cmd` | `return_cmd` | { RETURN } |
| `cmd` | `bloco` | { LBRACE } |
| `cmd` | `ID cmd_id SEMI` | { ID } |
| `cmd_id` | `ASSIGN expr` | { ASSIGN } |
| `cmd_id` | `LPAREN args RPAREN` | { LPAREN } |
| `else_opt` | `ELSE else_corpo` | { ELSE } |
| `else_opt` | `ε` | ∅{ ε } |
| `else_corpo` | `bloco` | { LBRACE } |
| `else_corpo` | `if_cmd` | { IF } |
| `ret_valor` | `expr` | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } |
| `ret_valor` | `ε` | ∅{ ε } |
| `args` | `lista_args` | { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } |
| `args` | `ε` | ∅{ ε } |
| `lista_args_cauda` | `COMMA expr lista_args_cauda` | { COMMA } |
| `lista_args_cauda` | `ε` | ∅{ ε } |
| `or_cauda` | `OR and_expr or_cauda` | { OR } |
| `or_cauda` | `ε` | ∅{ ε } |
| `and_cauda` | `AND eq_expr and_cauda` | { AND } |
| `and_cauda` | `ε` | ∅{ ε } |
| `eq_cauda` | `EQ rel_expr eq_cauda` | { EQ } |
| `eq_cauda` | `NEQ rel_expr eq_cauda` | { NEQ } |
| `eq_cauda` | `ε` | ∅{ ε } |
| `rel_cauda` | `LT add_expr rel_cauda` | { LT } |
| `rel_cauda` | `LE add_expr rel_cauda` | { LE } |
| `rel_cauda` | `GT add_expr rel_cauda` | { GT } |
| `rel_cauda` | `GE add_expr rel_cauda` | { GE } |
| `rel_cauda` | `ε` | ∅{ ε } |
| `add_cauda` | `PLUS mul_expr add_cauda` | { PLUS } |
| `add_cauda` | `MINUS mul_expr add_cauda` | { MINUS } |
| `add_cauda` | `ε` | ∅{ ε } |
| `mul_cauda` | `STAR unario mul_cauda` | { STAR } |
| `mul_cauda` | `SLASH unario mul_cauda` | { SLASH } |
| `mul_cauda` | `ε` | ∅{ ε } |
| `unario` | `NOT unario` | { NOT } |
| `unario` | `MINUS unario` | { MINUS } |
| `unario` | `primario` | { CHAR_LIT, FALSE, ID, LPAREN, NUM, STRING_LIT, TRUE } |
| `primario` | `NUM` | { NUM } |
| `primario` | `STRING_LIT` | { STRING_LIT } |
| `primario` | `CHAR_LIT` | { CHAR_LIT } |
| `primario` | `TRUE` | { TRUE } |
| `primario` | `FALSE` | { FALSE } |
| `primario` | `LPAREN expr RPAREN` | { LPAREN } |
| `primario` | `ID primario_id` | { ID } |
| `primario_id` | `LPAREN args RPAREN` | { LPAREN } |
| `primario_id` | `ε` | ∅{ ε } |

### 4.2 Resultado por não-terminal

| Não-terminal | (a) FIRST disjuntos | (b) ≤ 1 anulável | (c) FIRST das não anuláveis ∩ FOLLOW |
|---|---|---|---|
| `programa` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `lista_decl` | ✓ disjuntos | ✓ (uma: ε) | ✓ { BOOL, CHAR, DOUBLE, INT, STRING_TYPE, VOID } ∩ FOLLOW = ∅ |
| `decl` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `decl_resto` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `func_resto` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `var_resto` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `init_opt` | ✓ disjuntos | ✓ (uma: ε) | ✓ { ASSIGN } ∩ FOLLOW = ∅ |
| `tipo` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `params` | ✓ disjuntos | ✓ (uma: ε) | ✓ { BOOL, CHAR, DOUBLE, INT, STRING_TYPE } ∩ FOLLOW = ∅ |
| `lista_params` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `lista_params_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { COMMA } ∩ FOLLOW = ∅ |
| `param` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `bloco` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `lista_cmd` | ✓ disjuntos | ✓ (uma: ε) | ✓ { BOOL, CHAR, DOUBLE, ID, IF, INT, LBRACE, RETURN, STRING_TYPE, WHILE } ∩ FOLLOW = ∅ |
| `cmd` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `cmd_id` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `decl_local` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `if_cmd` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `else_opt` | ✓ disjuntos | ✓ (uma: ε) | ✓ { ELSE } ∩ FOLLOW = ∅ |
| `else_corpo` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `while_cmd` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `return_cmd` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `ret_valor` | ✓ disjuntos | ✓ (uma: ε) | ✓ { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } ∩ FOLLOW = ∅ |
| `args` | ✓ disjuntos | ✓ (uma: ε) | ✓ { CHAR_LIT, FALSE, ID, LPAREN, MINUS, NOT, NUM, STRING_LIT, TRUE } ∩ FOLLOW = ∅ |
| `lista_args` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `lista_args_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { COMMA } ∩ FOLLOW = ∅ |
| `expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `or_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `or_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { OR } ∩ FOLLOW = ∅ |
| `and_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `and_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { AND } ∩ FOLLOW = ∅ |
| `eq_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `eq_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { EQ, NEQ } ∩ FOLLOW = ∅ |
| `rel_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `rel_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { GE, GT, LE, LT } ∩ FOLLOW = ∅ |
| `add_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `add_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { MINUS, PLUS } ∩ FOLLOW = ∅ |
| `mul_expr` | — (1 alternativa) | ✓ (nenhuma) | — (sem ε) |
| `mul_cauda` | ✓ disjuntos | ✓ (uma: ε) | ✓ { SLASH, STAR } ∩ FOLLOW = ∅ |
| `unario` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `primario` | ✓ disjuntos | ✓ (nenhuma) | — (sem ε) |
| `primario_id` | ✓ disjuntos | ✓ (uma: ε) | ✓ { LPAREN } ∩ FOLLOW = ∅ |

**Resultado:** nenhuma violação — a gramática é LL(1) de ponta a ponta.

## 5. Da gramática ao código (como cada decisão do parser se justifica)

| Situação no parser | Regra aplicada | Onde está no código |
|---|---|---|
| Escolher a alternativa de um não-terminal | olhar 1 token (`current`) e comparar com o FIRST de cada alternativa | `if (FIRST_X.contains(current.type))` em cada `parseX()` |
| Alternativa vazia (ε) | só aceita se `current` ∈ FOLLOW do não-terminal (versão robusta) | `else if (FOLLOW_X.contains(current.type)) { /* ε */ }` |
| Token que não está em FIRST nem em FOLLOW | erro sintático + modo pânico | `errorSync(msg, FOLLOW_X)` |
| Terminal esperado ausente | reporta e **não consome** (finge que o token foi inserido) | `match(t)` |
| Sincronização | descarta tokens até FOLLOW(X) ∪ âncoras `;` `}` `{` ou EOF | `sync(follow)` |
| Evitar cascata de erros | no máximo 1 erro por token | `lastErrorIndex` em `error()` |
| Evitar loop infinito | todo laço só repete se consumiu token ou sai; `parseListaDecl` descarta ≥ 1 token por erro | `parseListaDecl()`, `parseListaCmd()` |

Os conjuntos `FIRST_*` e `FOLLOW_*` no topo de `Parser.java` foram gerados a partir da tabela da Seção 3 (são os mesmos valores).

## 6. Roteiro de perguntas e respostas (para a demonstração)

**Por que `if` e `while` exigem bloco `{ }`?**  
Sem isso, `else_opt` seria anulável com `ELSE` ∈ FOLLOW(`else_opt`), violando a cláusula (c) (else pendente). Com bloco obrigatório, `ELSE` deixa de estar em FOLLOW(`else_opt`) e a escolha fica determinística com 1 token.

**Por que existe `add_cauda` e não `add_expr → add_expr + mul_expr`?**  
Recursão à esquerda faria `parseAddExpr()` chamar a si mesmo sem consumir token (loop infinito) e deixaria os FIRST das alternativas iguais. A forma `mul_expr add_cauda` consome um operando antes de recursar, e o laço `+ mul_expr` vira a cauda.

**Por que a versão ingênua de ε ("não faz nada") é errada?**  
Ela aceitaria qualquer token inesperado como se a alternativa vazia fosse válida, escondendo o erro e deixando-o estourar mais adiante em outro lugar. Na versão robusta, ε só vale quando o token atual pode legitimamente vir depois do não-terminal (está em FOLLOW).

**O que acontece em `int x = 1 int y = 2;` (falta `;`)?**  
Depois de `1`, o parser está em `mul_cauda` com `int`: não é `*`/`/` e `int` ∉ FOLLOW(`mul_cauda`) → erro na linha do segundo `int`. O modo pânico descarta tokens até a âncora `;`, `match(SEMI)` a consome e a análise segue. Um único erro é reportado.

**Como o parser garante que nunca entra em loop infinito?**  
Toda recursão só acontece depois de consumir um token (operador, `(`, `{`, `if`…), e os dois laços (`lista_decl`, `lista_cmd`) ou consomem token a cada volta ou retornam. Além disso, `match` não insiste: se falhar, apenas reporta. A suíte inclui 3000 entradas aleatórias com limite de tempo.

**Por que `ID cmd_id ;` em vez de duas alternativas?**  
Atribuição (`x = 1;`) e chamada (`f(1);`) começam por `ID`; com as duas alternativas FIRST seria igual (violação (a)). Fatorando, decide-se depois do `ID`: `=` → atribuição, `(` → chamada.

**Por que o parser descarta tokens `ERROR` do scanner?**  
O scanner já reportou o erro léxico (com linha/coluna). Reportar de novo no parser duplicaria a mensagem; descartar o token deixa o parser analisar o restante do programa.

**FIRST(`programa`) contém EOF — por quê?**  
`lista_decl` é anulável e `programa → lista_decl EOF`; logo um programa vazio começa (e termina) com EOF. Por isso "programa vazio" é aceito.

