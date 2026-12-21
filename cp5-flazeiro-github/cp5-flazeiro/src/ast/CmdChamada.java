package ast;

import visitor.Visitor;

/** Chamada usada como comando: f(args) ;   reaproveita o nó de expressão Chamada. */
public class CmdChamada extends Cmd {
    public final Chamada chamada;

    public CmdChamada(Chamada chamada, int linha, int coluna) {
        super(linha, coluna);
        this.chamada = chamada;
    }

    public <T> T accept(Visitor<T> v) { return v.visitCmdChamada(this); }
}
