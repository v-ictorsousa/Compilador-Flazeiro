package ast;

import visitor.Visitor;

/** Seleção: if ( cond ) entao [else senao].   senao é null, um Bloco, ou outro If ("else if"). */
public class If extends Cmd {
    public final Expr cond;
    public final Bloco entao;
    public final Cmd senao;

    public If(Expr cond, Bloco entao, Cmd senao, int linha, int coluna) {
        super(linha, coluna);
        this.cond = cond;
        this.entao = entao;
        this.senao = senao;
    }

    public <T> T accept(Visitor<T> v) { return v.visitIf(this); }
}
