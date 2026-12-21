package ast;

import visitor.Visitor;

/** Retorno: return [valor] ;   valor é null no retorno sem valor. */
public class Retorno extends Cmd {
    public final Expr valor;

    public Retorno(Expr valor, int linha, int coluna) {
        super(linha, coluna);
        this.valor = valor;
    }

    public <T> T accept(Visitor<T> v) { return v.visitRetorno(this); }
}
