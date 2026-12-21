package ast;

import java.util.List;
import visitor.Visitor;

/** Bloco: { cmds }. */
public class Bloco extends Cmd {
    public final List<Cmd> cmds;

    public Bloco(List<Cmd> cmds, int linha, int coluna) {
        super(linha, coluna);
        this.cmds = cmds;
    }

    public <T> T accept(Visitor<T> v) { return v.visitBloco(this); }
}
