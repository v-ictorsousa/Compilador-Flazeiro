import ast.DeclVar;
import ast.Programa;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import semantica.Checker;
import semantica.Type;
import semantica.Types;

/**
 * Suíte de testes do verificador de tipos (CP5). Rode com:  java -cp bin VerificadorTest
 *
 *  1. a tabela de operadores isolada (sem parser): cada linha, aceita e recusada
 *  2. todos os programas test/programas/*.txt comparados com test/esperado/*.txt
 *  3. o tipo fica gravado na AST, e nenhum programa do CP3/CP4 causa exceção
 *
 * A regressão do CP3 e do CP4 continua em AstTest, ParserTest e IdentificacaoTest.
 */
public class VerificadorTest {
    static int passed = 0;
    static int total = 0;

    static void check(String nome, boolean ok, String detalhe) {
        total++;
        if (ok) passed++;
        System.out.println((ok ? "PASSOU: " : "FALHOU: ") + nome);
        if (!ok && !detalhe.isEmpty()) System.out.println(detalhe);
    }

    /** Confere Types.binary para todos os operadores de uma linha da tabela. */
    static void bin(String ops, Type l, Type r, Type esperado) {
        for (String op : ops.split(" ")) {
            Type t = Types.binary(op, l, r);
            check(l + " " + op + " " + r + " -> " + esperado, t == esperado, "  obtido: " + t);
        }
    }

    static void un(String op, Type e, Type esperado) {
        Type t = Types.unary(op, e);
        check(op + e + " -> " + esperado, t == esperado, "  obtido: " + t);
    }

    static Programa parse(String src) {
        return new Parser(new Scanner(src)).parse();
    }

    public static void main(String[] args) throws IOException {
        Type I = Type.INT, D = Type.DOUBLE, B = Type.BOOL, C = Type.CHAR, S = Type.STRING, E = Type.ERROR;

        System.out.println("=== 1. Tabela de operadores, isolada ===");
        // + - * /
        bin("+ - * /", I, I, I);
        bin("+ - * /", I, D, D);
        bin("+ - * /", D, I, D);
        bin("+ - * /", D, D, D);
        bin("+ - * /", B, I, E);
        bin("+ - * /", C, I, E);
        bin("- * /", S, S, E);
        // + de strings
        bin("+", S, S, S);
        bin("+", S, I, E);
        // < <= > >=
        bin("< <= > >=", I, D, B);
        bin("< <= > >=", C, C, B);
        bin("< <= > >=", S, S, E);
        bin("< <= > >=", B, B, E);
        bin("< <= > >=", C, I, E);
        // == !=
        bin("== !=", I, I, B);
        bin("== !=", I, D, B);
        bin("== !=", B, B, B);
        bin("== !=", C, C, B);
        bin("== !=", S, S, B);
        bin("== !=", C, I, E);
        bin("== !=", B, I, E);
        // && ||
        bin("&& ||", B, B, B);
        bin("&& ||", I, B, E);
        // unários
        un("!", B, B);
        un("!", I, E);
        un("-", I, I);
        un("-", D, D);
        un("-", C, E);
        un("-", S, E);
        // sem cascata: ERROR com qualquer coisa dá ERROR, sem regra violada
        bin("+ == &&", E, I, E);
        un("-", E, E);
        // compatibilidade (atribuição, argumento, return)
        check("assignable(double, int) = true (promoção)", Types.assignable(D, I), "");
        check("assignable(int, double) = false", !Types.assignable(I, D), "");
        check("assignable(bool, int) = false", !Types.assignable(B, I), "");
        check("assignable com erro = true (sem cascata)", Types.assignable(I, E) && Types.assignable(E, S), "");

        System.out.println();
        System.out.println("=== 2. Programas (test/programas/*.txt x test/esperado/*.txt) ===");
        AstTest.ler("test/programas/valido1.flz");          // só para achar a pasta do projeto
        File pasta = AstTest.raiz.resolve("test/programas").toFile();
        String[] nomes = pasta.list((dir, nome) -> nome.endsWith(".txt"));
        Arrays.sort(nomes);
        for (String nome : nomes) {
            Programa p = parse(AstTest.ler("test/programas/" + nome));
            String obtido = (p == null) ? "(erro sintático)\n" : Checker.relatorio(Checker.analisar(p));
            String esperado = AstTest.ler("test/esperado/" + nome);
            check(nome, obtido.equals(esperado), "  --- esperado ---\n" + esperado + "  --- obtido ---\n" + obtido);
        }

        System.out.println();
        System.out.println("=== 3. AST com tipos e robustez ===");
        Programa p = parse("double x = 1 + 2.5;");
        Checker.analisar(p);
        DeclVar d = (DeclVar) p.decls.get(0);
        check("o tipo fica gravado no nó: 1 + 2.5 é double", d.init.type == Type.DOUBLE, "");

        boolean semExcecao = true;
        for (String nome : new String[] {"valido1", "valido2", "valido3", "fatorial",
                                         "sombreamento", "redeclaracao", "nao_declarado"}) {
            try {
                Checker.analisar(parse(AstTest.ler("test/programas/" + nome + ".flz")));
            } catch (RuntimeException ex) {
                semExcecao = false;
                System.out.println("  exceção em " + nome + ": " + ex);
            }
        }
        check("o verificador roda nos programas do CP3 e do CP4 sem exceção", semExcecao, "");

        System.out.println();
        System.out.println(passed + " de " + total + " testes passaram.");
    }
}
