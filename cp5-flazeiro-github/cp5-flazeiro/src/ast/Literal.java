package ast;

import visitor.Visitor;

/**
 * Literal de um dos cinco tipos básicos.
 * tipo:  "int", "double", "bool", "char" ou "string"
 * texto: o lexema como o scanner devolveu (ex.: 10, 3.14, True, a, ola) — sem as aspas.
 */
public class Literal extends Expr {
    public final String tipo;
    public final String texto;

    public Literal(String tipo, String texto, int linha, int coluna) {
        super(linha, coluna);
        this.tipo = tipo;
        this.texto = texto;
    }

    public <T> T accept(Visitor<T> v) { return v.visitLiteral(this); }
}
