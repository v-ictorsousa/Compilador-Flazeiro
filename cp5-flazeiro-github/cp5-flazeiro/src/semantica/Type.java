package semantica;

/** Um tipo da linguagem. Os primitivos são constantes: compara-se com ==. */
public class Type {
    public static final Type INT    = new Type("int");
    public static final Type DOUBLE = new Type("double");
    public static final Type BOOL   = new Type("bool");
    public static final Type CHAR   = new Type("char");
    public static final Type STRING = new Type("string");
    public static final Type VOID   = new Type("void");    // comandos e procedimentos
    public static final Type ERROR  = new Type("erro");    // expressão que já teve erro

    private final String name;

    public Type(String name) {
        this.name = name;
    }

    /** O tipo escrito no programa ("int", "double", ...), como a AST guarda. */
    public static Type of(String nome) {
        switch (nome) {
            case "int":    return INT;
            case "double": return DOUBLE;
            case "bool":   return BOOL;
            case "char":   return CHAR;
            case "string": return STRING;
            case "void":   return VOID;
            default:       return ERROR;
        }
    }

    public String toString() {
        return name;
    }
}
