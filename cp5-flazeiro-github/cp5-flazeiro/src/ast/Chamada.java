package ast;

import java.util.List;
import semantica.Symbol;
import visitor.Visitor;

/** Chamada de função dentro de uma expressão: nome(args). */
public class Chamada extends Expr {
    public final String nome;
    public final List<Expr> args;
    public Symbol decl;   // CP4: símbolo da função chamada (preenchido pela passada de identificação; null se não declarado)

    public Chamada(String nome, List<Expr> args, int linha, int coluna) {
        super(linha, coluna);
        this.nome = nome;
        this.args = args;
    }

    public <T> T accept(Visitor<T> v) { return v.visitChamada(this); }
}
