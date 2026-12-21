import ast.Atrib;
import ast.DeclFunc;
import ast.DeclVar;
import ast.Param;
import ast.Programa;
import java.io.IOException;
import semantica.Identificacao;
import semantica.StackSymbolTable;
import semantica.Symbol;
import semantica.Symbol.Kind;
import semantica.SymbolTable;

/**
 * Suíte de testes da tabela de símbolos e da passada de identificação (CP4).
 * Rode com:  java -cp bin IdentificacaoTest
 *
 *  1. a tabela isolada
 *  2. os três programas obrigatórios, comparados com test/esperado/ (escritos à mão)
 *  3. um programa por decisão de projeto (escopo-design.md, Seção 4)
 *  4. três erros numa rodada, procedimento recursivo, uso depois do fechamento do bloco
 *  5. a AST fica decorada e a passada roda nos programas do CP3 sem exceção
 *
 * A regressão do CP3 continua em AstTest e ParserTest.
 */
public class IdentificacaoTest {
    static int passed = 0;
    static int total = 0;

    static void check(String nome, boolean ok, String detalhe) {
        total++;
        if (ok) passed++;
        System.out.println((ok ? "PASSOU: " : "FALHOU: ") + nome);
        if (!ok && !detalhe.isEmpty()) System.out.println(detalhe);
    }

    static void comparar(String nome, String obtido, String esperado) {
        check(nome, obtido.equals(esperado), "  --- esperado ---\n" + esperado + "  --- obtido ---\n" + obtido);
    }

    static String join(String... linhas) {
        StringBuilder sb = new StringBuilder();
        for (String l : linhas) sb.append(l).append("\n");
        return sb.toString();
    }

    static Programa parse(String src) {
        return new Parser(new Scanner(src)).parse();
    }

    /** Analisa e roda a passada; devolve o relatório (usos e erros). */
    static String passada(String src) {
        Programa p = parse(src);
        if (p == null) return "(erro sintático: a passada não roda)\n";
        return Identificacao.executar(p).relatorio();
    }

    /** Symbol de teste: o nó da declaração é um Param só para ter a linha. */
    static Symbol sym(String nome, int linha, SymbolTable t) {
        return new Symbol(nome, Kind.VAR, new Param("int", nome, linha, 1), t.level());
    }

    public static void main(String[] args) throws IOException {

        System.out.println("=== 1. A tabela de símbolos, isolada ===");
        SymbolTable t = new StackSymbolTable();
        check("sem escopo aberto: level() = -1 e lookup devolve null", t.level() == -1 && t.lookup("x") == null && t.lookupLocal("x") == null, "");
        t.openScope();
        check("depois de openScope: level() = 0 (global)", t.level() == 0, "");
        Symbol x1 = sym("x", 1, t);
        Symbol y2 = sym("y", 2, t);
        check("declarar e buscar", t.declare(x1) && t.declare(y2) && t.lookup("x") == x1 && t.lookup("y") == y2, "");
        check("lookup de nome inexistente devolve null", t.lookup("nada") == null, "");
        Symbol x9 = sym("x", 9, t);
        check("redeclaração: declare devolve false e o primeiro símbolo permanece", !t.declare(x9) && t.lookup("x") == x1, "");
        t.openScope();
        Symbol x5 = sym("x", 5, t);
        t.declare(x5);
        check("sombreamento: no bloco interno, x é o x@5 e level() = 1", t.lookup("x") == x5 && t.level() == 1, "");
        check("lookupLocal não enxerga o escopo externo (y)", t.lookupLocal("y") == null && t.lookup("y") == y2, "");
        t.closeScope();
        check("restauração: depois do closeScope, x volta a ser o x@1 e level() = 0", t.lookup("x") == x1 && t.level() == 0, "");
        t.closeScope();
        boolean lancou = false;
        try { t.closeScope(); } catch (IllegalStateException e) { lancou = true; }
        check("closeScope sem escopo aberto lança IllegalStateException (documentado)", lancou, "");

        System.out.println();
        System.out.println("=== 2. Programas obrigatórios (test/esperado/) ===");
        for (String nome : new String[] {"sombreamento", "redeclaracao", "nao_declarado"}) {
            comparar(nome + ".flz", passada(AstTest.ler("test/programas/" + nome + ".flz")),
                    AstTest.ler("test/esperado/" + nome + ".txt"));
        }

        System.out.println();
        System.out.println("=== 3. Uma decisão de projeto por teste ===");

        comparar("decisão 1: sombreamento permitido em bloco interno", passada(join(
            "int x = 1;",
            "void f() {",
            "    int x = 2;",
            "    {",
            "        int x = 3;",
            "        x = 4;",
            "    }",
            "    x = 5;",
            "}")), join(
            "usos:",
            "linha 6: x -> x@5",
            "linha 8: x -> x@3",
            "erros:",
            "nenhum"));

        comparar("decisão 2: declarar antes de usar", passada(join(
            "void f() {",
            "    y = 1;",
            "    int y = 2;",
            "    y = 3;",
            "    int z = z;",
            "}")), join(
            "usos:",
            "linha 4: y -> y@3",
            "erros:",
            "linha 2: 'y' não declarado",
            "linha 5: 'z' não declarado"));

        comparar("decisão 3: recursão mútua não é permitida", passada(join(
            "void par(int n) {",
            "    impar(n - 1);",
            "}",
            "void impar(int n) {",
            "    par(n - 1);",
            "}")), join(
            "usos:",
            "linha 2: n -> n@1",
            "linha 5: par -> par@1",
            "linha 5: n -> n@4",
            "erros:",
            "linha 2: 'impar' não declarado"));

        comparar("decisão 4: parâmetros e corpo no mesmo escopo", passada(join(
            "void f(int a) {",
            "    int a = 1;",
            "    {",
            "        int a = 2;",
            "    }",
            "}")), join(
            "usos:",
            "nenhum",
            "erros:",
            "linha 2: 'a' já declarado neste escopo (linha 1)"));

        comparar("decisão 5: um só espaço de nomes para variáveis e funções", passada(join(
            "int f = 0;",
            "void f() {",
            "}",
            "void g() {",
            "    int f = 1;",
            "    f = 2;",
            "}")), join(
            "usos:",
            "linha 6: f -> f@5",
            "erros:",
            "linha 2: 'f' já declarado neste escopo (linha 1)"));

        System.out.println();
        System.out.println("=== 4. Outros casos pedidos ===");

        comparar("três erros numa rodada, na ordem do texto (exemplo do slide 3)", passada(join(
            "int a;",
            "int a;",
            "void f() {",
            "    b = 1;",
            "    a = a + c;",
            "}")), join(
            "usos:",
            "linha 5: a -> a@1",
            "linha 5: a -> a@1",
            "erros:",
            "linha 2: 'a' já declarado neste escopo (linha 1)",
            "linha 4: 'b' não declarado",
            "linha 5: 'c' não declarado"));

        comparar("procedimento recursivo", passada(join(
            "void conta(int n) {",
            "    if (n > 0) {",
            "        conta(n - 1);",
            "    }",
            "}")), join(
            "usos:",
            "linha 2: n -> n@1",
            "linha 3: conta -> conta@1",
            "linha 3: n -> n@1",
            "erros:",
            "nenhum"));

        comparar("uso depois do fechamento do bloco", passada(join(
            "void f() {",
            "    {",
            "        int t = 1;",
            "    }",
            "    t = 2;",
            "}")), join(
            "usos:",
            "nenhum",
            "erros:",
            "linha 5: 't' não declarado"));

        System.out.println();
        System.out.println("=== 5. AST decorada e robustez ===");

        Programa p = parse(join("int x = 1;", "void f() {", "    x = x + 1;", "}"));
        Identificacao.executar(p);
        DeclVar declX = (DeclVar) p.decls.get(0);
        Atrib atrib = (Atrib) ((DeclFunc) p.decls.get(1)).corpo.cmds.get(0);
        check("o campo decl aponta para o símbolo, e o símbolo para o nó da declaração",
                atrib.decl != null && atrib.decl.decl == declX && atrib.decl.kind == Kind.VAR && atrib.decl.level == 0, "");

        boolean semExcecao = true;
        for (String nome : new String[] {"valido1", "valido2", "valido3", "fatorial"}) {
            try {
                Identificacao.executar(parse(AstTest.ler("test/programas/" + nome + ".flz")));
            } catch (RuntimeException e) {
                semExcecao = false;
                System.out.println("  exceção em " + nome + ": " + e);
            }
        }
        check("a passada roda nos programas do CP3 sem exceção", semExcecao, "");

        System.out.println();
        System.out.println(passed + " de " + total + " testes passaram.");
    }
}
