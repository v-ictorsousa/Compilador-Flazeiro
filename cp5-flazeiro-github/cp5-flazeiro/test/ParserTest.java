import ast.Programa;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import visitor.ImpressoraArvore;
import visitor.Reimpressora;

/**
 * Suíte de testes do parser (CP2), mantida no CP3 como regressão. Rode com:  java -cp bin ParserTest
 *
 * CP3: parse() agora devolve a AST (null = rejeitado). Além dos mesmos veredictos do CP2,
 * todo teste falha se alguma exceção escapar do parser ou das duas impressoras.
 *
 * Cobre: programas válidos, programas inválidos (um erro cada), programas com
 * múltiplos erros (recuperação em modo pânico) e um teste de robustez
 * (entradas aleatórias: o parser nunca pode travar).
 */
public class ParserTest {
    static int passed = 0;
    static int total = 0;

    static class Result {
        boolean accepted;
        boolean timeout;
        String exception;   // != null se alguma exceção escapou (ex.: NullPointerException)
        List<String> errors = new ArrayList<>();
        List<Integer> lines = new ArrayList<>();
    }

    static String join(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (String l : lines) sb.append(l).append("\n");
        return sb.toString();
    }

    /** Roda o parser numa thread com limite de tempo: se ficar em loop infinito, o teste falha em vez de travar. */
    static Result run(String src) {
        final Result r = new Result();
        Thread t = new Thread(() -> {
            try {
                Parser p = new Parser(new Scanner(src));
                Programa arvore = p.parse();
                r.accepted = (arvore != null);
                r.errors = p.getErrors();
                r.lines = p.getErrorLines();
                if (arvore != null) {               // a árvore aceita também precisa imprimir sem exceção
                    ImpressoraArvore.imprimir(arvore);
                    Reimpressora.imprimir(arvore);
                }
            } catch (Throwable e) {
                r.exception = e.toString();
            }
        });
        PrintStream oldErr = System.err;
        System.setErr(new PrintStream(new ByteArrayOutputStream())); // erros também ficam em getErrors()
        t.setDaemon(true);
        t.start();
        try { t.join(3000); } catch (InterruptedException e) { /* ignora */ }
        System.setErr(oldErr);
        r.timeout = t.isAlive();
        return r;
    }

    static void report(String name, boolean ok, String detail, Result r) {
        total++;
        if (ok) passed++;
        System.out.println((ok ? "PASSOU: " : "FALHOU: ") + name + (detail.isEmpty() ? "" : " -> " + detail));
        if (r != null) for (String e : r.errors) System.out.println("          " + e);
    }

    static void expectValid(String name, String src) {
        Result r = run(src);
        boolean ok = !r.timeout && r.exception == null && r.accepted && r.errors.isEmpty();
        report(name, ok, r.timeout ? "TRAVOU (timeout)" : r.exception != null ? "EXCEÇÃO: " + r.exception
                : (r.accepted ? "aceito" : "rejeitado (esperava aceitar)"), r);
    }

    static void expectInvalid(String name, String src, int minErrors) {
        Result r = run(src);
        boolean ok = !r.timeout && r.exception == null && !r.accepted && r.errors.size() >= minErrors;
        report(name, ok, r.timeout ? "TRAVOU (timeout)" : r.exception != null ? "EXCEÇÃO: " + r.exception
                : "rejeitado com " + r.errors.size() + " erro(s) (mínimo esperado: " + minErrors + ")", r);
    }

    static void expectErrorLines(String name, String src, Integer... lines) {
        Result r = run(src);
        boolean ok = !r.timeout && r.exception == null && !r.accepted && r.lines.equals(Arrays.asList(lines));
        report(name, ok, r.timeout ? "TRAVOU (timeout)" : r.exception != null ? "EXCEÇÃO: " + r.exception
                : "linhas com erro " + r.lines + " (esperado " + Arrays.asList(lines) + ")", r);
    }

    public static void main(String[] args) {

        System.out.println("=== 1. Programas VÁLIDOS ===");

        expectValid("válido 1: funções, tipos básicos, retorno com e sem valor", join(
            "int soma(int a, int b) {",
            "    return a + b;",
            "}",
            "void saudar(string nome) {",
            "    string msg = \"ola\";",
            "    return;",
            "}",
            "double media(double x, double y) {",
            "    return (x + y) / 2;",
            "}",
            "bool ehLetra(char c) {",
            "    return c == 'a' || c == 'b';",
            "}"));

        expectValid("válido 2: while, if / else if / else, comparações", join(
            "void contar(int n) {",
            "    int i = 0;",
            "    while (i < n) {",
            "        if (i == 5) {",
            "            i = i + 2;",
            "        } else if (i >= 8 && n != 0) {",
            "            return;",
            "        } else {",
            "            i = i + 1;",
            "        }",
            "    }",
            "}"));

        expectValid("válido 3: globais, chamadas, unários, precedência, bloco aninhado", join(
            "int limite = 10;",
            "bool ativo;",
            "double pi = 3.14;",
            "bool testa(int a, int b) {",
            "    return !(a >= b) && (a != 0 || b < limite);",
            "}",
            "void main() {",
            "    int r = soma(1, 2 * 3);",
            "    ativo = True;",
            "    imprime(-r, \"fim\");",
            "    { int local = 1; }",
            "}"));

        expectValid("válido 4: programa vazio", "");
        expectValid("válido 5: só comentários", join("// nada aqui", "/* nem aqui */"));

        System.out.println();
        System.out.println("=== 2. Programas INVÁLIDOS (um erro sintático diferente em cada) ===");

        expectErrorLines("inválido 1: falta ';' depois de 'int x = 1'", join(
            "void f() {",
            "    int x = 1",
            "    int y = 2;",
            "}"), 3);

        expectErrorLines("inválido 2: falta ')' no if", join(
            "void f(int x) {",
            "    if (x > 1 {",
            "        return;",
            "    }",
            "}"), 2);

        expectErrorLines("inválido 3: expressão incompleta em 'return 1 + ;'", join(
            "int f() {",
            "    return 1 + ;",
            "}"), 2);

        expectInvalid("inválido 4: 'else' sem 'if'", join(
            "void f() {",
            "    else { }",
            "}"), 1);

        expectErrorLines("inválido 5: comando solto fora de função ('x = 3;')", join(
            "x = 3;",
            "void f() { }"), 1);

        expectInvalid("inválido 6: parâmetros malformados 'int f( { }'", "int f( { }", 1);

        System.out.println();
        System.out.println("=== 3. MÚLTIPLOS erros no mesmo programa (modo pânico) ===");

        expectErrorLines("múltiplos 1: três erros em três linhas, uma única rodada", join(
            "void f() {",
            "    int x = ;",
            "    y = 3 +;",
            "    while (x < ) {",
            "        x = 1;",
            "    }",
            "}"), 2, 3, 4);

        expectInvalid("múltiplos 2: erros em duas funções diferentes", join(
            "int g(int a b) {",
            "    return a;",
            "}",
            "void h() {",
            "    int z = 5 5;",
            "}"), 2);

        System.out.println();
        System.out.println("=== 4. Robustez: 3000 entradas aleatórias, o parser nunca pode travar ===");

        String[] vocab = {"int", "double", "bool", "char", "string", "void", "if", "else", "while", "return",
                "True", "False", "x", "y", "f", "10", "3.5", "\"s\"", "'c'", "=", "==", "!=", "<", "<=", ">", ">=",
                "!", "+", "-", "*", "/", "&&", "||", "(", ")", "{", "}", ";", ",", "@"};
        Random rnd = new Random(42);
        int rejected = 0, accepted = 0;
        boolean hang = false;
        String crash = null;
        for (int i = 0; i < 3000 && !hang && crash == null; i++) {
            StringBuilder sb = new StringBuilder();
            int n = 1 + rnd.nextInt(40);
            for (int k = 0; k < n; k++) sb.append(vocab[rnd.nextInt(vocab.length)]).append(' ');
            Result r = run(sb.toString());
            if (r.timeout) { hang = true; System.out.println("          travou com a entrada: " + sb); }
            else if (r.exception != null) { crash = r.exception; System.out.println("          exceção com a entrada: " + sb); }
            else if (r.accepted) accepted++; else rejected++;
        }
        report("robustez: nenhuma das 3000 entradas travou o parser nem lançou exceção", !hang && crash == null,
                "terminaram todas (" + rejected + " rejeitadas, " + accepted + " aceitas)", null);

        System.out.println();
        System.out.println(passed + " de " + total + " testes passaram.");
    }
}
