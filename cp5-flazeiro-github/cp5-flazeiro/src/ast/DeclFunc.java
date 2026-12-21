package ast;

import java.util.List;
import visitor.Visitor;

/** Declaração de função: tipoRetorno nome ( params ) corpo.  Procedimento = função com tipoRetorno "void". */
public class DeclFunc extends Node {
    public final String tipoRetorno;
    public final String nome;
    public final List<Param> params;
    public final Bloco corpo;

    public DeclFunc(String tipoRetorno, String nome, List<Param> params, Bloco corpo, int linha, int coluna) {
        super(linha, coluna);
        this.tipoRetorno = tipoRetorno;
        this.nome = nome;
        this.params = params;
        this.corpo = corpo;
    }

    public <T> T accept(Visitor<T> v) { return v.visitDeclFunc(this); }
}
