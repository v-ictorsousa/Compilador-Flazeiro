package ast;

import semantica.Type;

/** Categoria "expressão". */
public abstract class Expr extends Node {
    public Type type;   // CP5: tipo da expressão, gravado pelo Checker

    protected Expr(int linha, int coluna) {
        super(linha, coluna);
    }
}
