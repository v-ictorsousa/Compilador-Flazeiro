package semantica;

/**
 * A tabela de operadores e a regra de compatibilidade, em Java.
 * Devolvem Type.ERROR quando não existe regra; quem reporta o erro é o Checker.
 */
public class Types {

    public static boolean numeric(Type t) {
        return t == Type.INT || t == Type.DOUBLE;
    }

    /** [ATRIB] e afins: o valor 'from' pode ir para um lugar do tipo 'to'? Única conversão: int -> double. */
    public static boolean assignable(Type to, Type from) {
        return to == from
            || (to == Type.DOUBLE && from == Type.INT)
            || to == Type.ERROR || from == Type.ERROR;   // erro já reportado: não reclama de novo
    }

    /** Regras dos operadores binários. */
    public static Type binary(String op, Type l, Type r) {
        if (l == Type.ERROR || r == Type.ERROR) return Type.ERROR;
        boolean nums = numeric(l) && numeric(r);
        Type wide = !nums ? Type.ERROR : (l == Type.DOUBLE || r == Type.DOUBLE) ? Type.DOUBLE : Type.INT;
        switch (op) {
            case "+":                                                   // [ARIT-INT] [ARIT-DOUBLE] [CONCAT]
                if (l == Type.STRING && r == Type.STRING) return Type.STRING;
                return wide;
            case "-": case "*": case "/":                               // [ARIT-INT] [ARIT-DOUBLE]
                return wide;
            case "<": case "<=": case ">": case ">=":                   // [REL-NUM] [REL-CHAR]
                return (nums || (l == Type.CHAR && r == Type.CHAR)) ? Type.BOOL : Type.ERROR;
            case "==": case "!=":                                       // [IGUAL] [IGUAL-NUM]
                return (nums || (l == r && l != Type.VOID)) ? Type.BOOL : Type.ERROR;
            case "&&": case "||":                                       // [E-OU]
                return (l == Type.BOOL && r == Type.BOOL) ? Type.BOOL : Type.ERROR;
            default:
                return Type.ERROR;
        }
    }

    /** Regras dos operadores unários. */
    public static Type unary(String op, Type t) {
        if (t == Type.ERROR) return Type.ERROR;
        if (op.equals("!")) return t == Type.BOOL ? Type.BOOL : Type.ERROR;   // [NAO]
        if (op.equals("-")) return numeric(t) ? t : Type.ERROR;               // [NEG]
        return Type.ERROR;
    }
}
