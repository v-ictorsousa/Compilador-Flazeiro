package semantica;

import ast.*;
import java.util.ArrayList;
import java.util.List;
import semantica.Symbol.Kind;
import visitor.Visitor;

/**
 * Passada de identificação: abre e fecha escopos, declara os nomes e decora a AST
 * (o campo decl de Id, Atrib e Chamada passa a apontar para o Symbol da declaração).
 * Só deve rodar sobre uma AST válida (parse() != null).
 */
public class Identificacao implements Visitor<Void> {
    private final SymbolTable table = new StackSymbolTable();
    private final List<String> erros = new ArrayList<>();
    private final List<String> usos = new ArrayList<>();   // "linha 7: x -> x@5", para conferir

    public static Identificacao executar(Programa programa) {
        Identificacao passada = new Identificacao();
        programa.accept(passada);
        return passada;
    }

    public List<String> getErros() { return erros; }
    public List<String> getUsos()  { return usos; }

    /** Usos resolvidos e erros, no formato dos arquivos de test/esperado/. */
    public String relatorio() {
        StringBuilder sb = new StringBuilder("usos:\n");
        if (usos.isEmpty()) sb.append("nenhum\n");
        for (String u : usos) sb.append(u).append("\n");
        sb.append("erros:\n");
        if (erros.isEmpty()) sb.append("nenhum\n");
        for (String e : erros) sb.append(e).append("\n");
        return sb.toString();
    }

    // Declaração: monta o Symbol no nível atual. Se já existe neste escopo, reporta e fica a primeira.
    private void declarar(String nome, Kind kind, Type tipo, Node decl) {
        Symbol s = new Symbol(nome, kind, decl, table.level());
        s.type = tipo;                           // CP5: o Checker lê o tipo daqui
        if (!table.declare(s)) {
            Symbol anterior = table.lookupLocal(nome);
            erros.add("linha " + decl.linha + ": '" + nome + "' já declarado neste escopo (linha " + anterior.decl.linha + ")");
        }
    }

    // Uso: busca do escopo mais interno ao mais externo. Devolve null se não achou.
    private Symbol resolver(String nome, int linha) {
        Symbol s = table.lookup(nome);
        if (s == null) {
            erros.add("linha " + linha + ": '" + nome + "' não declarado");
        } else {
            usos.add("linha " + linha + ": " + nome + " -> " + s);
        }
        return s;
    }

    // ---------- escopos e declarações ----------

    public Void visitPrograma(Programa n) {
        table.openScope();                       // escopo global (nível 0)
        for (Node d : n.decls) d.accept(this);
        table.closeScope();
        return null;
    }

    public Void visitDeclVar(DeclVar n) {
        if (n.init != null) n.init.accept(this); // primeiro o inicializador: a variável ainda não existe nele
        declarar(n.nome, Kind.VAR, Type.of(n.tipo), n);
        return null;
    }

    public Void visitDeclFunc(DeclFunc n) {
        Kind kind = n.tipoRetorno.equals("void") ? Kind.PROC : Kind.FUNC;
        List<Type> params = new ArrayList<>();
        for (Param p : n.params) params.add(Type.of(p.tipo));
        FuncType assinatura = new FuncType(params, Type.of(n.tipoRetorno));
        declarar(n.nome, kind, assinatura, n);   // no escopo externo, antes do openScope: a recursão funciona
        table.openScope();
        for (Param p : n.params) p.accept(this);
        for (Cmd c : n.corpo.cmds) c.accept(this); // corpo no mesmo escopo dos parâmetros (decisão 4)
        table.closeScope();
        return null;
    }

    public Void visitParam(Param n) {
        declarar(n.nome, Kind.PARAM, Type.of(n.tipo), n);
        return null;
    }

    public Void visitBloco(Bloco n) {
        table.openScope();
        for (Cmd c : n.cmds) c.accept(this);
        table.closeScope();
        return null;
    }

    // ---------- usos ----------

    public Void visitId(Id n) {
        n.decl = resolver(n.nome, n.linha);
        return null;
    }

    public Void visitAtrib(Atrib n) {
        n.decl = resolver(n.nome, n.linha);
        n.valor.accept(this);
        return null;
    }

    public Void visitChamada(Chamada n) {
        n.decl = resolver(n.nome, n.linha);
        for (Expr a : n.args) a.accept(this);
        return null;
    }

    // ---------- nós que só descem ----------

    public Void visitIf(If n) {
        n.cond.accept(this);
        n.entao.accept(this);
        if (n.senao != null) n.senao.accept(this);
        return null;
    }

    public Void visitWhile(While n) {
        n.cond.accept(this);
        n.corpo.accept(this);
        return null;
    }

    public Void visitCmdChamada(CmdChamada n) {
        n.chamada.accept(this);
        return null;
    }

    public Void visitRetorno(Retorno n) {
        if (n.valor != null) n.valor.accept(this);
        return null;
    }

    public Void visitBin(Bin n) {
        n.esq.accept(this);
        n.dir.accept(this);
        return null;
    }

    public Void visitUnario(Unario n) {
        n.expr.accept(this);
        return null;
    }

    public Void visitLiteral(Literal n) {
        return null;
    }
}
