package ast;

import visitor.Visitor;

/** Repetição: while ( cond ) corpo. */
public class While extends Cmd {
    public final Expr cond;
    public final Bloco corpo;

    public While(Expr cond, Bloco corpo, int linha, int coluna) {
        super(linha, coluna);
        this.cond = cond;
        this.corpo = corpo;
    }

    public <T> T accept(Visitor<T> v) { return v.visitWhile(this); }
}
