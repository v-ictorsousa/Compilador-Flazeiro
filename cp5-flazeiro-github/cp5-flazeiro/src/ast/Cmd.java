package ast;

/** Categoria "comando": tudo que pode aparecer dentro de um bloco { ... }. */
public abstract class Cmd extends Node {
    protected Cmd(int linha, int coluna) {
        super(linha, coluna);
    }
}
