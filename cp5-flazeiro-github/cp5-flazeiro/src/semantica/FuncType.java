package semantica;

import java.util.List;

/** Assinatura de uma função: tipos dos parâmetros, em ordem, e tipo de retorno (VOID = procedimento). */
public class FuncType extends Type {
    public final List<Type> params;
    public final Type ret;

    public FuncType(List<Type> params, Type ret) {
        super("funcao");
        this.params = params;
        this.ret = ret;
    }

    /** Ex.: (int, int) -> int */
    public String toString() {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(params.get(i));
        }
        return sb.append(") -> ").append(ret).toString();
    }
}
