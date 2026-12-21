package ast;

import semantica.Symbol;
import visitor.Visitor;

/** Uso de um identificador numa expressão. */
public class Id extends Expr {
    public final String nome;
    public Symbol decl;   // CP4: símbolo da declaração deste uso (preenchido pela passada de identificação; null se não declarado)

    public Id(String nome, int linha, int coluna) {
        super(linha, coluna);
        this.nome = nome;
    }

    public <T> T accept(Visitor<T> v) { return v.visitId(this); }
}
