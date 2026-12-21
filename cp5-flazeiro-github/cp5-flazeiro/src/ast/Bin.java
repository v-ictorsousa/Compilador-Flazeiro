package ast;

import visitor.Visitor;

/** Operação binária: esq op dir.   op é o lexema do operador (+ - * / == != < <= > >= && ||). */
public class Bin extends Expr {
    public final String op;
    public final Expr esq;
    public final Expr dir;

    public Bin(String op, Expr esq, Expr dir, int linha, int coluna) {
        super(linha, coluna);
        this.op = op;
        this.esq = esq;
        this.dir = dir;
    }

    public <T> T accept(Visitor<T> v) { return v.visitBin(this); }
}
