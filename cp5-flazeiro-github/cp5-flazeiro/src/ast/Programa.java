package ast;

import java.util.List;
import visitor.Visitor;

/** programa -> lista_decl EOF. Cada item é um DeclVar (variável global) ou um DeclFunc. */
public class Programa extends Node {
    public final List<Node> decls;

    public Programa(List<Node> decls, int linha, int coluna) {
        super(linha, coluna);
        this.decls = decls;
    }

    public <T> T accept(Visitor<T> v) { return v.visitPrograma(this); }
}
