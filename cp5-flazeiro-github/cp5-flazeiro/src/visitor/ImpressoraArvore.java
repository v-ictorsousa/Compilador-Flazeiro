package visitor;

import ast.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Impressora da árvore: um nó por linha, recuo de 2 espaços por nível de profundidade,
 * atributos entre parênteses ao lado do nome do nó. Ex.: para a - b - c * d
 *
 *   Bin(-)
 *     Bin(-)
 *       Id(a)
 *       Id(b)
 *     Bin(*)
 *       Id(c)
 *       Id(d)
 */
public class ImpressoraArvore implements Visitor<String> {
    private int nivel = 0;

    public static String imprimir(Node raiz) {
        return raiz.accept(new ImpressoraArvore());
    }

    /** Escreve a linha do nó e, abaixo dela, os filhos um nível mais fundo. Filhos null (partes opcionais) são pulados. */
    private String no(String texto, List<? extends Node> filhos) {
        StringBuilder sb = new StringBuilder();
        sb.append("  ".repeat(nivel)).append(texto).append("\n");
        nivel++;
        for (Node f : filhos) {
            if (f != null) sb.append(f.accept(this));
        }
        nivel--;
        return sb.toString();
    }

    private String no(String texto, Node... filhos) {
        return no(texto, Arrays.asList(filhos));
    }

    public String visitPrograma(Programa n) { return no("Programa", n.decls); }
    public String visitDeclVar(DeclVar n)   { return no("DeclVar(" + n.tipo + " " + n.nome + ")", n.init); }
    public String visitParam(Param n)       { return no("Param(" + n.tipo + " " + n.nome + ")"); }

    public String visitDeclFunc(DeclFunc n) {
        List<Node> filhos = new ArrayList<>(n.params);
        filhos.add(n.corpo);
        return no("DeclFunc(" + n.tipoRetorno + " " + n.nome + ")", filhos);
    }

    public String visitBloco(Bloco n)           { return no("Bloco", n.cmds); }
    public String visitAtrib(Atrib n)           { return no("Atrib(" + n.nome + ")", n.valor); }
    public String visitIf(If n)                 { return no("If", n.cond, n.entao, n.senao); }
    public String visitWhile(While n)           { return no("While", n.cond, n.corpo); }
    public String visitCmdChamada(CmdChamada n) { return no("CmdChamada", n.chamada); }
    public String visitRetorno(Retorno n)       { return no("Retorno", n.valor); }

    public String visitLiteral(Literal n) { return no("Literal(" + n.tipo + " " + literal(n) + ")"); }
    public String visitId(Id n)           { return no("Id(" + n.nome + ")"); }
    public String visitBin(Bin n)         { return no("Bin(" + n.op + ")", n.esq, n.dir); }
    public String visitUnario(Unario n)   { return no("Unario(" + n.op + ")", n.expr); }
    public String visitChamada(Chamada n) { return no("Chamada(" + n.nome + ")", n.args); }

    /** Strings e chars voltam com as aspas, para não confundir "1" (string) com 1 (int). */
    static String literal(Literal n) {
        if (n.tipo.equals("string")) return "\"" + n.texto + "\"";
        if (n.tipo.equals("char")) return "'" + n.texto + "'";
        return n.texto;
    }
}
