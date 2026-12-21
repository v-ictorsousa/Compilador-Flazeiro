package semantica;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Tabela de símbolos como pilha de mapas: cada escopo aberto é um Map nome -> Symbol.
 * O topo da pilha é o escopo mais interno.
 * Sem escopo aberto: lookup/lookupLocal devolvem null, level() devolve -1,
 * e closeScope/declare lançam IllegalStateException (é erro de quem usa a tabela).
 */
public class StackSymbolTable implements SymbolTable {
    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();

    public void openScope() {
        scopes.push(new HashMap<>());
    }

    public void closeScope() {
        if (scopes.isEmpty()) throw new IllegalStateException("closeScope sem escopo aberto");
        scopes.pop();
    }

    public int level() {
        return scopes.size() - 1;
    }

    public boolean declare(Symbol s) {
        if (scopes.isEmpty()) throw new IllegalStateException("declare sem escopo aberto");
        return scopes.peek().putIfAbsent(s.name, s) == null;   // não substitui o que já existe
    }

    public Symbol lookupLocal(String name) {
        if (scopes.isEmpty()) return null;
        return scopes.peek().get(name);
    }

    public Symbol lookup(String name) {
        for (Map<String, Symbol> escopo : scopes) {   // o ArrayDeque itera do topo para a base
            Symbol s = escopo.get(name);
            if (s != null) return s;
        }
        return null;
    }
}
