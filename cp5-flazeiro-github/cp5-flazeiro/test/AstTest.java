import ast.DeclVar;
import ast.Programa;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import visitor.ImpressoraArvore;
import visitor.Reimpressora;

/**
 * Suíte de testes da AST (CP3). Rode com:  java -cp bin AstTest
 *
 *  1. árvores esperadas (test/esperado/, escritas à mão) dos programas de test/programas/
 *  2. precedência e associatividade
 *  3. parênteses redundantes não viram nó
 *  4. ida e volta (reimprimir -> ler de novo -> reimprimir) para todos os programas válidos
 *
 * A regressão do CP2 (inválidos, múltiplos erros, robustez) continua em ParserTest.
 */
public class AstTest {
    static int passed = 0;
    static int total = 0;

    static void check(String nome, boolean ok, String detalhe) {
        total++;
        if (ok) passed++;
        System.out.println((ok ? "PASSOU: " : "FALHOU: ") + nome);
        if (!ok && !detalhe.isEmpty()) System.out.println(detalhe);
    }

    static String join(String... linhas) {
        StringBuilder sb = new StringBuilder();
        for (String l : linhas) sb.append(l).append("\n");
        return sb.toString();
    }

    static Programa parse(String src) {
        return new Parser(new Scanner(src)).parse();
    }

    static Path raiz = null;   // pasta que contém test/ (a cp5-flazeiro)

    /** Lê um arquivo de test/. Procura a pasta test/programas a partir da pasta onde o programa está
     *  rodando (até 5 níveis abaixo), então funciona pelo terminal ou pelo IntelliJ, de qualquer pasta. */
    static String ler(String caminho) throws IOException {
        if (raiz == null) {
            Path alvo = Paths.get("test", "programas", "valido1.flz");
            try (Stream<Path> s = Files.walk(Paths.get("").toAbsolutePath(), 5)) {
                Path achado = s.filter(p -> p.endsWith(alvo)).findFirst()
                        .orElseThrow(() -> new IOException("pasta test/programas não encontrada a partir de "
                                + Paths.get("").toAbsolutePath() + " — rode de dentro da pasta cp5-flazeiro"));
                raiz = achado.getParent().getParent().getParent();
            } catch (java.io.UncheckedIOException e) {
                throw new IOException("pasta test/programas não encontrada — rode de dentro da pasta cp5-flazeiro");
            }
        }
        Path p = raiz.resolve(caminho);
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /** Árvore impressa de uma expressão sozinha: analisa "int x = <expr>;" e imprime só o init. */
    static String arvoreExpr(String expr) {
        Programa p = parse("int x = " + expr + ";");
        if (p == null) return "(rejeitado)\n";
        DeclVar d = (DeclVar) p.decls.get(0);
        return ImpressoraArvore.imprimir(d.init);
    }

    static void comparar(String nome, String obtido, String esperado) {
        check(nome, obtido.equals(esperado),
                "  --- esperado ---\n" + esperado + "  --- obtido ---\n" + obtido);
    }

    static void idaEVolta(String nome, String src) {
        Programa a1 = parse(src);
        if (a1 == null) { check(nome, false, "  o programa original foi rejeitado"); return; }
        String texto1 = Reimpressora.imprimir(a1);

        Programa a2 = parse(texto1);
        if (a2 == null) { check(nome, false, "  o texto reimpresso foi rejeitado:\n" + texto1); return; }
        String texto2 = Reimpressora.imprimir(a2);

        boolean mesmoTexto = texto1.equals(texto2);
        boolean mesmaArvore = ImpressoraArvore.imprimir(a1).equals(ImpressoraArvore.imprimir(a2));
        check(nome, mesmoTexto && mesmaArvore,
                "  mesmo texto: " + mesmoTexto + ", mesma árvore: " + mesmaArvore + "\n" + texto1 + "---\n" + texto2);
    }

    public static void main(String[] args) throws IOException {
        String[] programas = {"valido1", "valido2", "valido3"};

        System.out.println("=== 1. Árvores esperadas (test/esperado/) ===");
        for (String nome : programas) {
            Programa p = parse(ler("test/programas/" + nome + ".flz"));
            String obtido = (p == null) ? "(rejeitado)\n" : ImpressoraArvore.imprimir(p);
            comparar(nome + ".flz", obtido, ler("test/esperado/" + nome + ".txt"));
        }

        System.out.println();
        System.out.println("=== 2. Precedência e associatividade ===");

        comparar("a + b * c  ->  a + (b * c)  ('*' mais forte que '+')", arvoreExpr("a + b * c"), join(
            "Bin(+)",
            "  Id(a)",
            "  Bin(*)",
            "    Id(b)",
            "    Id(c)"));

        comparar("a - b - c  ->  (a - b) - c  (associatividade à esquerda)", arvoreExpr("a - b - c"), join(
            "Bin(-)",
            "  Bin(-)",
            "    Id(a)",
            "    Id(b)",
            "  Id(c)"));

        comparar("a - (b - c)  ->  parênteses mudam a árvore", arvoreExpr("a - (b - c)"), join(
            "Bin(-)",
            "  Id(a)",
            "  Bin(-)",
            "    Id(b)",
            "    Id(c)"));

        check("a - b - c e a - (b - c) dão árvores diferentes",
                !arvoreExpr("a - b - c").equals(arvoreExpr("a - (b - c)")), "");

        comparar("a - b - c * d  (exemplo do enunciado)", arvoreExpr("a - b - c * d"), join(
            "Bin(-)",
            "  Bin(-)",
            "    Id(a)",
            "    Id(b)",
            "  Bin(*)",
            "    Id(c)",
            "    Id(d)"));

        System.out.println();
        System.out.println("=== 3. A AST não é a árvore de derivação: parênteses redundantes somem ===");

        comparar("(((a))) vira só Id(a)", arvoreExpr("(((a)))"), join("Id(a)"));
        comparar("(((a))) tem a mesma árvore que a", arvoreExpr("(((a)))"), arvoreExpr("a"));
        comparar("((a + b)) tem a mesma árvore que a + b", arvoreExpr("((a + b))"), arvoreExpr("a + b"));

        System.out.println();
        System.out.println("=== 4. Ida e volta (reimprimir, ler de novo, reimprimir) ===");
        for (String nome : programas) {
            idaEVolta(nome + ".flz", ler("test/programas/" + nome + ".flz"));
        }
        idaEVolta("programa vazio", "");
        idaEVolta("só comentários", join("// nada aqui", "/* nem aqui */"));
        idaEVolta("expressões com unários e parênteses", join(
            "bool f(int a) {",
            "    bool b = !(a > 0) && -a < 10 || !True;",
            "    int c = -(-a) * (a + 1) / 2 - 3;",
            "    g(a, -1, (a));",
            "    return b;",
            "}"));

        System.out.println();
        System.out.println(passed + " de " + total + " testes passaram.");
    }
}
