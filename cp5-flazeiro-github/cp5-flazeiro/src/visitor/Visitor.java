package visitor;

import ast.*;

/** Um método por tipo concreto de nó. T é o tipo do resultado da operação (ex.: String nas impressoras). */
public interface Visitor<T> {
    T visitPrograma(Programa n);
    T visitDeclVar(DeclVar n);
    T visitDeclFunc(DeclFunc n);
    T visitParam(Param n);

    T visitBloco(Bloco n);
    T visitAtrib(Atrib n);
    T visitIf(If n);
    T visitWhile(While n);
    T visitCmdChamada(CmdChamada n);
    T visitRetorno(Retorno n);

    T visitLiteral(Literal n);
    T visitId(Id n);
    T visitBin(Bin n);
    T visitUnario(Unario n);
    T visitChamada(Chamada n);
}
