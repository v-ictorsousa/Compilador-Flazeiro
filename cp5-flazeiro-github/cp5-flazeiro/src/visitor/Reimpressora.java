package visitor;

import ast.*;
import java.util.List;

/**
 * Reimpressora: gera de volta o código-fonte Flazeiro em forma canônica.
 *  - recuo de 4 espaços por bloco;
 *  - toda expressão binária e unária entre parênteses: (a + (b * c)), (-x);
 *  - uma declaração/comando por linha.
 * O texto gerado pode ser lido de novo pelo parser (teste de ida e volta).
 */
public class Reimpressora implements Visitor<String> {
    private int nivel = 0;

    public static String imprimir(Node raiz) {
        return raiz.accept(new Reimpressora());
    }

    private String recuo() {
        return "    ".repeat(nivel);
    }

    /** Junta os itens com ", " (usado em parâmetros e argumentos). */
    private String lista(List<? extends Node> itens) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < itens.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(itens.get(i).accept(this));
        }
        return sb.toString();
    }

    public String visitPrograma(Programa n) {
        StringBuilder sb = new StringBuilder();
        for (Node d : n.decls) sb.append(d.accept(this)).append("\n");
        return sb.toString();
    }

    public String visitDeclVar(DeclVar n) {
        String init = (n.init == null) ? "" : " = " + n.init.accept(this);
        return n.tipo + " " + n.nome + init + ";";
    }

    public String visitDeclFunc(DeclFunc n) {
        return n.tipoRetorno + " " + n.nome + "(" + lista(n.params) + ") " + n.corpo.accept(this);
    }

    public String visitParam(Param n) {
        return n.tipo + " " + n.nome;
    }

    public String visitBloco(Bloco n) {
        StringBuilder sb = new StringBuilder("{\n");
        nivel++;
        for (Cmd c : n.cmds) sb.append(recuo()).append(c.accept(this)).append("\n");
        nivel--;
        sb.append(recuo()).append("}");
        return sb.toString();
    }

    public String visitAtrib(Atrib n) {
        return n.nome + " = " + n.valor.accept(this) + ";";
    }

    public String visitIf(If n) {
        String s = "if (" + n.cond.accept(this) + ") " + n.entao.accept(this);
        if (n.senao != null) s += " else " + n.senao.accept(this);
        return s;
    }

    public String visitWhile(While n) {
        return "while (" + n.cond.accept(this) + ") " + n.corpo.accept(this);
    }

    public String visitCmdChamada(CmdChamada n) {
        return n.chamada.accept(this) + ";";
    }

    public String visitRetorno(Retorno n) {
        return (n.valor == null) ? "return;" : "return " + n.valor.accept(this) + ";";
    }

    public String visitLiteral(Literal n) {
        return ImpressoraArvore.literal(n);
    }

    public String visitId(Id n) {
        return n.nome;
    }

    public String visitBin(Bin n) {
        return "(" + n.esq.accept(this) + " " + n.op + " " + n.dir.accept(this) + ")";
    }

    public String visitUnario(Unario n) {
        return "(" + n.op + n.expr.accept(this) + ")";
    }

    public String visitChamada(Chamada n) {
        return n.nome + "(" + lista(n.args) + ")";
    }
}
