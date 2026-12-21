package semantica;

import ast.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import semantica.Symbol.Kind;
import visitor.Visitor;

/**
 * Verificador de tipos (CP5): roda depois da passada de identificação, sobre a AST decorada.
 * Cada visitX aplica a regra de tipagem do seu nó, grava o tipo em cada expressão (e.type)
 * e devolve esse tipo. Comandos devolvem Type.VOID.
 * Não abre escopos nem declara nada: lê os tipos no Symbol que a identificação deixou em decl.
 */
public class Checker implements Visitor<Type> {
    private final List<String> mensagens = new ArrayList<>();   // erros e avisos, na ordem do texto

    // contexto
    private DeclFunc funcAtual;          // função em que estamos (para o return)
    private Type retornoAtual;           // tipo de retorno dela
    private boolean viuReturn;           // a função atual tem algum return? (decisão 9)
    private Set<Node> semValor = new HashSet<>();   // declarações que podem estar sem valor

    /**
     * Roda a identificação e o Checker e devolve todas as mensagens ordenadas por linha
     * (na mesma linha, as da identificação vêm primeiro).
     */
    public static List<String> analisar(Programa programa) {
        List<String> todas = new ArrayList<>(Identificacao.executar(programa).getErros());
        Checker checker = new Checker();
        programa.accept(checker);
        todas.addAll(checker.mensagens);
        todas.sort(Comparator.comparingInt(m -> Integer.parseInt(m.substring(6, m.indexOf(':')))));
        return todas;
    }

    /** As mensagens, uma por linha, e a contagem no final. Formato dos arquivos de test/esperado/. */
    public static String relatorio(List<String> mensagens) {
        StringBuilder sb = new StringBuilder();
        int avisos = 0;
        for (String m : mensagens) {
            sb.append(m).append("\n");
            if (m.contains(": aviso: ")) avisos++;
        }
        sb.append(mensagens.size() - avisos).append(" erro(s), ").append(avisos).append(" aviso(s)\n");
        return sb.toString();
    }

    public static boolean temErros(List<String> mensagens) {
        for (String m : mensagens) if (!m.contains(": aviso: ")) return true;
        return false;
    }

    private void erro(Node n, String texto) {
        mensagens.add("linha " + n.linha + ": " + texto);
    }

    private void aviso(Node n, String texto) {
        mensagens.add("linha " + n.linha + ": aviso: " + texto);
    }

    private static String categoria(Kind k) {
        return k == Kind.PARAM ? "parâmetro" : "variável";
    }

    // ---------- declarações ----------

    public Type visitPrograma(Programa n) {
        for (Node d : n.decls) d.accept(this);
        return Type.VOID;
    }

    // Inicializador conferido antes de o nome valer. [ATRIB] na inicialização.
    public Type visitDeclVar(DeclVar n) {
        Type declarado = Type.of(n.tipo);
        if (n.init != null) {
            Type t = n.init.accept(this);
            if (!Types.assignable(declarado, t))
                erro(n, "tipos incompatíveis na inicialização de '" + n.nome + "': " + declarado + " recebe " + t);
        } else {
            semValor.add(n);                     // declarada sem valor
        }
        return Type.VOID;
    }

    // Guarda o contexto, confere o corpo contra o tipo de retorno, restaura.
    public Type visitDeclFunc(DeclFunc n) {
        DeclFunc funcFora = funcAtual;
        Type retornoFora = retornoAtual;
        boolean viuFora = viuReturn;
        Set<Node> semValorFora = semValor;

        funcAtual = n;
        retornoAtual = Type.of(n.tipoRetorno);
        viuReturn = false;
        semValor = new HashSet<>();              // a análise de "sem valor" vale dentro da função

        n.corpo.accept(this);
        if (retornoAtual != Type.VOID && !viuReturn)
            erro(n, "função '" + n.nome + "' não tem 'return'");

        funcAtual = funcFora;
        retornoAtual = retornoFora;
        viuReturn = viuFora;
        semValor = semValorFora;
        return Type.VOID;
    }

    public Type visitParam(Param n) {
        return Type.VOID;                        // a gramática não deixa um parâmetro ser void
    }

    // ---------- comandos ----------

    public Type visitBloco(Bloco n) {
        for (Cmd c : n.cmds) c.accept(this);
        return Type.VOID;
    }

    // [ATRIB]: o alvo aceita valor? o valor cabe nele?
    public Type visitAtrib(Atrib n) {
        Symbol s = n.decl;
        Type alvo;
        if (s == null) {
            alvo = Type.ERROR;                   // não declarado: a identificação já reportou
        } else if (s.kind == Kind.FUNC || s.kind == Kind.PROC) {
            erro(n, "'" + n.nome + "' é função e não pode receber valor");
            alvo = Type.ERROR;
        } else {
            alvo = s.type;
        }
        Type valor = n.valor.accept(this);
        if (!Types.assignable(alvo, valor))
            erro(n, "tipos incompatíveis na atribuição a '" + n.nome + "': " + alvo + " recebe " + valor);
        if (s != null) semValor.remove(s.decl);  // agora tem valor
        return Type.VOID;
    }

    // [IF]: condição bool; "sem valor" depois do if = união dos dois ramos.
    public Type visitIf(If n) {
        condicao(n.cond, "if");
        Set<Node> antes = new HashSet<>(semValor);
        n.entao.accept(this);
        Set<Node> depoisEntao = semValor;
        semValor = new HashSet<>(antes);
        if (n.senao != null) n.senao.accept(this);
        semValor.addAll(depoisEntao);
        return Type.VOID;
    }

    // [WHILE]: condição bool; o corpo pode não executar, então não conta para "sem valor".
    public Type visitWhile(While n) {
        condicao(n.cond, "while");
        Set<Node> antes = new HashSet<>(semValor);
        n.corpo.accept(this);
        semValor = antes;
        return Type.VOID;
    }

    private void condicao(Expr cond, String comando) {
        Type t = cond.accept(this);
        if (t != Type.BOOL && t != Type.ERROR)
            erro(cond, "condição de '" + comando + "' deve ser bool, mas é " + t);
    }

    // Função usada como comando: o valor é descartado (decisão 6).
    public Type visitCmdChamada(CmdChamada n) {
        n.chamada.type = checarChamada(n.chamada);
        return Type.VOID;
    }

    // [RETURN]: confere com o tipo de retorno da função atual.
    public Type visitRetorno(Retorno n) {
        Type t = (n.valor == null) ? Type.VOID : n.valor.accept(this);
        viuReturn = true;
        if (retornoAtual == Type.VOID) {
            if (n.valor != null)
                erro(n, "procedimento '" + funcAtual.nome + "' não devolve valor");
        } else if (n.valor == null) {
            erro(n, "'return' sem valor em '" + funcAtual.nome + "', que devolve " + retornoAtual);
        } else if (!Types.assignable(retornoAtual, t)) {
            erro(n, "'" + funcAtual.nome + "' devolve " + retornoAtual + ", mas 'return' dá " + t);
        }
        return Type.VOID;
    }

    // ---------- expressões ----------

    // [LIT-INT] [LIT-DOUBLE] [LIT-BOOL] [LIT-CHAR] [LIT-STRING]
    public Type visitLiteral(Literal n) {
        return n.type = Type.of(n.tipo);
    }

    // [ID] e [ID-ERRO]: o tipo vem do Symbol; sem declaração, ERROR sem nova mensagem.
    public Type visitId(Id n) {
        Symbol s = n.decl;
        if (s == null) return n.type = Type.ERROR;
        if (s.kind == Kind.FUNC || s.kind == Kind.PROC) {          // decisão 11
            erro(n, "'" + n.nome + "' é função e só pode ser usada com parênteses");
            return n.type = Type.ERROR;
        }
        if (semValor.remove(s.decl))                                // avisa uma vez por variável
            aviso(n, "'" + n.nome + "' pode estar sem valor");
        return n.type = s.type;
    }

    // [ARIT-*] [CONCAT] [REL-*] [IGUAL*] [E-OU]: a regra está em Types.binary.
    public Type visitBin(Bin n) {
        Type l = n.esq.accept(this);
        Type r = n.dir.accept(this);
        Type t = Types.binary(n.op, l, r);
        if (t == Type.ERROR && l != Type.ERROR && r != Type.ERROR)   // sem cascata
            erro(n, "tipos incompatíveis em '" + n.op + "': " + l + " e " + r);
        return n.type = t;
    }

    // [NAO] [NEG]: a regra está em Types.unary.
    public Type visitUnario(Unario n) {
        Type e = n.expr.accept(this);
        Type t = Types.unary(n.op, e);
        if (t == Type.ERROR && e != Type.ERROR)
            erro(n, "operando incompatível em '" + n.op + "': " + e);
        return n.type = t;
    }

    // [CHAMADA] em expressão: procedimento não tem valor.
    public Type visitChamada(Chamada n) {
        Type t = checarChamada(n);
        if (t == Type.VOID) {
            erro(n, "'" + n.nome + "' é procedimento e não devolve valor");
            t = Type.ERROR;
        }
        return n.type = t;
    }

    /** As quatro conferências da chamada: é função? aridade; cada argumento; tipo = retorno. */
    private Type checarChamada(Chamada c) {
        List<Type> args = new ArrayList<>();
        for (Expr a : c.args) args.add(a.accept(this));
        Symbol s = c.decl;
        if (s == null) return Type.ERROR;                           // já reportado
        if (s.kind != Kind.FUNC && s.kind != Kind.PROC) {
            erro(c, "'" + c.nome + "' não é função (é " + categoria(s.kind) + " " + s.type + ")");
            return Type.ERROR;
        }
        FuncType f = (FuncType) s.type;                             // FUNC/PROC sempre têm assinatura
        if (args.size() != f.params.size()) {
            erro(c, "'" + c.nome + "' espera " + f.params.size() + " argumento(s), recebeu " + args.size());
        } else {
            for (int k = 0; k < args.size(); k++) {
                if (!Types.assignable(f.params.get(k), args.get(k)))   // decisão 8: int -> double vale
                    erro(c, "argumento " + (k + 1) + " de '" + c.nome + "': esperado "
                            + f.params.get(k) + ", veio " + args.get(k));
            }
        }
        return f.ret;
    }
}
