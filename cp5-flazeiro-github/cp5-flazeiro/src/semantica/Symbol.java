package semantica;

import ast.Node;

/** Um nome declarado: o que as fases seguintes vão perguntar sobre ele. */
public class Symbol {
    public enum Kind { VAR, PARAM, FUNC, PROC }   // PROC = função void

    public final String name;
    public final Kind kind;
    public final Node decl;    // nó da declaração: DeclVar, Param ou DeclFunc
    public final int level;    // nível do escopo onde foi declarado (0 = global)

    public Type type;          // CP5: tipo declarado; para função, a assinatura (FuncType)
    public int offset;         // reservado: preenchido na geração de código

    public Symbol(String name, Kind kind, Node decl, int level) {
        this.name = name;
        this.kind = kind;
        this.decl = decl;
        this.level = level;
    }

    /** Formato x@5: o x declarado na linha 5. */
    public String toString() {
        return name + "@" + decl.linha;
    }
}
