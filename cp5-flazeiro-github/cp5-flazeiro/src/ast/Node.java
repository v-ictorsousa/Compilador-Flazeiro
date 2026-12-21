package ast;

import visitor.Visitor;

/**
 * Raiz da hierarquia de nós da AST.
 * Todo nó guarda a posição (linha e coluna) do primeiro token que o originou,
 * para a análise semântica poder reportar erros com essa posição.
 */
public abstract class Node {
    public final int linha;
    public final int coluna;

    protected Node(int linha, int coluna) {
        this.linha = linha;
        this.coluna = coluna;
    }

    /** Double dispatch: cada nó concreto chama o método do visitor que tem o seu nome. */
    public abstract <T> T accept(Visitor<T> v);
}
