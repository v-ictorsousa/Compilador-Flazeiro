import ast.Programa;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import semantica.Checker;
import semantica.Identificacao;
import visitor.ImpressoraArvore;
import visitor.Reimpressora;

/**
 * Uso:
 *   java -cp bin Main programa.flz      -> analisa o arquivo
 *   java -cp bin Main                   -> analisa um programa de demonstração
 *
 * Se o programa for aceito, mostra a AST (impressora da árvore), o código reimpresso
 * o resultado da passada de identificação (usos resolvidos e erros de escopo)
 * e o resultado da verificação de tipos (CP5).
 */
public class Main {
    public static void main(String[] args) throws Exception {
        String source;
        if (args.length > 0) {
            source = new String(Files.readAllBytes(Paths.get(args[0])), "UTF-8");
        } else {
            source =
                "int soma(int a, int b) {\n" +
                "    return a + b;\n" +
                "}\n" +
                "void main() {\n" +
                "    int x = soma(1, 2);\n" +
                "    if (x >= 3) {\n" +
                "        x = x - 1;\n" +
                "    } else {\n" +
                "        x = 0;\n" +
                "    }\n" +
                "}\n";
        }

        Parser parser = new Parser(new Scanner(source));
        Programa arvore = parser.parse();

        System.out.println();
        if (arvore != null) {
            System.out.println("Programa ACEITO (nenhum erro).");
            System.out.println();
            System.out.println("=== AST ===");
            System.out.print(ImpressoraArvore.imprimir(arvore));
            System.out.println();
            System.out.println("=== Código reimpresso ===");
            System.out.print(Reimpressora.imprimir(arvore));
            System.out.println();
            System.out.println("=== Identificação (tabela de símbolos) ===");
            System.out.print(Identificacao.executar(arvore).relatorio());
            System.out.println();
            System.out.println("=== Verificação de tipos ===");
            List<String> mensagens = Checker.analisar(arvore);
            System.out.print(Checker.relatorio(mensagens));
            if (Checker.temErros(mensagens)) {
                System.out.println("Com erro: o compilador não segue para a geração de código.");
            }
        } else {
            System.out.println("Programa REJEITADO: " + parser.getErrors().size() + " erro(s) sintático(s), "
                    + parser.getLexicalErrors() + " erro(s) léxico(s). Nenhuma árvore gerada.");
        }
    }
}
