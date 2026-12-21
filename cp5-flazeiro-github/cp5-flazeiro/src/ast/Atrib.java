package ast;

import semantica.Symbol;
import visitor.Visitor;

/** Atribuição: nome = valor ; */
public class Atrib extends Cmd {
    public final String nome;
    public final Expr valor;
    public Symbol decl;   // CP4: símbolo da variável atribuída (preenchido pela passada de identificação; null se não declarado)

    public Atrib(String nome, Expr valor, int linha, int coluna) {
        super(linha, coluna);
        this.nome = nome;
        this.valor = valor;
    }

    public <T> T accept(Visitor<T> v) { return v.visitAtrib(this); }
}
