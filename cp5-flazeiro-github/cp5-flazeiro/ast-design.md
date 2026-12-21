# Projeto da AST — Flazeiro (Checkpoint 3)

## 1. Hierarquia de nós

```
Node (abstrata: linha, coluna, accept)
├── Programa
├── DeclFunc
├── Param
├── Cmd (abstrata)
│   ├── DeclVar
│   ├── Bloco
│   ├── Atrib
│   ├── If
│   ├── While
│   ├── CmdChamada
│   └── Retorno
└── Expr (abstrata)
    ├── Literal
    ├── Id
    ├── Bin
    ├── Unario
    └── Chamada
```

| Nó | Atributos | Produção que gera |
|---|---|---|
| `Programa` | `decls: List<Node>` | `programa → lista_decl EOF` |
| `DeclVar` | `tipo: String`, `nome: String`, `init: Expr` (null se não houver) | `decl → tipo ID var_resto` (global), `decl_local → tipo ID var_resto` (local) |
| `DeclFunc` | `tipoRetorno: String`, `nome: String`, `params: List<Param>`, `corpo: Bloco` | `decl → tipo ID func_resto` (função), `decl → VOID ID func_resto` (procedimento) |
| `Param` | `tipo: String`, `nome: String` | `param → tipo ID` |
| `Bloco` | `cmds: List<Cmd>` | `bloco → { lista_cmd }` |
| `Atrib` | `nome: String`, `valor: Expr` | `cmd → ID = expr ;` |
| `If` | `cond: Expr`, `entao: Bloco`, `senao: Cmd` (null, Bloco ou If) | `if_cmd → if ( expr ) bloco else_opt` |
| `While` | `cond: Expr`, `corpo: Bloco` | `while_cmd → while ( expr ) bloco` |
| `CmdChamada` | `chamada: Chamada` | `cmd → ID ( args ) ;` |
| `Retorno` | `valor: Expr` (null em `return;`) | `return_cmd → return ret_valor ;` |
| `Literal` | `tipo: String`, `texto: String` | `primario → NUM \| STRING_LIT \| CHAR_LIT \| TRUE \| FALSE` |
| `Id` | `nome: String` | `primario → ID` |
| `Bin` | `op: String`, `esq: Expr`, `dir: Expr` | operadores de `or_cauda`, `and_cauda`, `eq_cauda`, `rel_cauda`, `add_cauda`, `mul_cauda` |
| `Unario` | `op: String`, `expr: Expr` | `unario → ! unario \| - unario` |
| `Chamada` | `nome: String`, `args: List<Expr>` | `primario → ID ( args )` |

Procedimento é um `DeclFunc` com tipo `void`. Tipo é atributo `String`, não nó. Futuramente, `Expr` ganha um campo `tipo` (análise semântica) e os nós com `nome` ganham um campo `simbolo` (tabela de símbolos), sem mudar a forma da árvore.

## 2. Mapeamento da gramática para a árvore

| Não-terminal | Vira |
|---|---|
| `programa`, `param`, `bloco`, `if_cmd`, `while_cmd`, `return_cmd`, `decl_local` | o nó de mesmo papel (tabela acima) |
| `decl` | `DeclVar` ou `DeclFunc` |
| `cmd` | o nó do comando escolhido |
| `unario`, `primario` | `Unario`, `Literal`, `Id` ou `Chamada` |
| `lista_decl`, `lista_cmd`, `params`, `lista_params`, `args`, `lista_args` | atributo lista (`decls`, `cmds`, `params`, `args`) |
| `tipo` | atributo `tipo` |
| `func_resto` | atributos `params` e `corpo` de `DeclFunc` |
| `var_resto`, `init_opt` | atributo `DeclVar.init` |
| `else_opt`, `else_corpo` | atributo `If.senao` |
| `ret_valor` | atributo `Retorno.valor` |
| `expr`, `or_expr`, `and_expr`, `eq_expr`, `rel_expr`, `add_expr`, `mul_expr` | nada — **(a) precedência** |
| `or_cauda`, `and_cauda`, `eq_cauda`, `rel_cauda`, `add_cauda`, `mul_cauda`, `lista_params_cauda`, `lista_args_cauda` | nada — **(b) recursão à esquerda** |
| `decl_resto`, `cmd_id`, `primario_id` | nada — **(c) fatoração** |

- **(a) Precedência:** a precedência já fica na forma da árvore (quem fica embaixo de quem), então esses níveis não precisam de nó.
- **(b) Recursão à esquerda:** as caudas recebem o operando esquerdo já construído e devolvem o `Bin` montado (ou adicionam à lista). Assim `a - b - c` vira `(a - b) - c`.
- **(c) Fatoração:** só adiam a escolha entre duas alternativas com o mesmo começo; recebem o que já foi lido e montam o nó certo.
- `(`, `)`, `{`, `}`, `,`, `;` e `EOF` não viram nó. Em `( expr )` o parser devolve só a expressão de dentro.

## 3. Posição

Todo nó guarda `linha` e `coluna` do primeiro token que o originou, herdadas de `Node`. Exemplos: `If` guarda a posição do `if`; `DeclVar` a do tipo; `Atrib` e `Id` a do identificador; `Bin` a do primeiro token do operando esquerdo.

## 4. Árvore desenhada à mão

```
int fatorial(int n) {
    int r = 1;
    while (n > 1) {
        r = r * n;
        n = n - 1;
    }
    if (r < 0) {
        return 0;
    }
    return r;
}
```

```
Programa
└── DeclFunc(int fatorial)
    ├── Param(int n)
    └── Bloco
        ├── DeclVar(int r)
        │   └── Literal(int 1)
        ├── While
        │   ├── Bin(>)
        │   │   ├── Id(n)
        │   │   └── Literal(int 1)
        │   └── Bloco
        │       ├── Atrib(r)
        │       │   └── Bin(*)
        │       │       ├── Id(r)
        │       │       └── Id(n)
        │       └── Atrib(n)
        │           └── Bin(-)
        │               ├── Id(n)
        │               └── Literal(int 1)
        ├── If
        │   ├── Bin(<)
        │   │   ├── Id(r)
        │   │   └── Literal(int 0)
        │   └── Bloco
        │       └── Retorno
        │           └── Literal(int 0)
        └── Retorno
            └── Id(r)
```

28 nós. Pedaços da árvore de derivação que a AST descartou:

1. Em `return r;`, o `r` passa por `expr → or_expr → and_expr → eq_expr → rel_expr → add_expr → mul_expr → unario → primario → ID`, com todas as caudas derivando ε. Na AST virou só `Id(r)`.
2. Em `r = r * n;`, a derivação tem `cmd → ID cmd_id ;` e `cmd_id → = expr`. Na AST virou só `Atrib(r)`; `cmd_id`, `=` e `;` sumiram.
3. No `if`, a derivação tem `else_opt → ε`. Na AST isso é só `senao = null`.
