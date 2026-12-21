package ast;

import visitor.Visitor;

/** Declaração de variável (global ou local): tipo nome [= init] ;   init é null se não houver. */
public class DeclVar extends Cmd {
    public final String tipo;
    public final String nome;
    public final Expr init;

    public DeclVar(String tipo, String nome, Expr init, int linha, int coluna) {
        super(linha, coluna);
        this.tipo = tipo;
        this.nome = nome;
        this.init = init;
    }

    public <T> T accept(Visitor<T> v) { return v.visitDeclVar(this); }
}
