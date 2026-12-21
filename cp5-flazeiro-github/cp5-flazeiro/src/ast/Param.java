package ast;

import visitor.Visitor;

/** Parâmetro formal de uma função: tipo nome. */
public class Param extends Node {
    public final String tipo;
    public final String nome;

    public Param(String tipo, String nome, int linha, int coluna) {
        super(linha, coluna);
        this.tipo = tipo;
        this.nome = nome;
    }

    public <T> T accept(Visitor<T> v) { return v.visitParam(this); }
}
