package ast;

import visitor.Visitor;

/** Operação unária: op expr.   op é "!" ou "-". */
public class Unario extends Expr {
    public final String op;
    public final Expr expr;

    public Unario(String op, Expr expr, int linha, int coluna) {
        super(linha, coluna);
        this.op = op;
        this.expr = expr;
    }

    public <T> T accept(Visitor<T> v) { return v.visitUnario(this); }
}
