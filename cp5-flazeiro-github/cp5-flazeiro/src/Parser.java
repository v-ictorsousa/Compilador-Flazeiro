import ast.*;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parser recursivo descendente (reconhecedor) da linguagem Flazeiro.
 *
 * Implementa exatamente a gramática LL(1) de gramatica-first-follow.md:
 *  - um método parseX() por não-terminal;
 *  - terminal vira match(); não-terminal vira chamada recursiva;
 *  - o lookahead (current) escolhe a alternativa usando os conjuntos FIRST;
 *  - alternativa vazia (ε) só é aceita se o lookahead estiver em FOLLOW do não-terminal
 *    (versão "robusta"); caso contrário é erro sintático;
 *  - recuperação em modo pânico: após um erro, descarta tokens até um token de
 *    sincronização (FOLLOW do não-terminal em análise + âncoras ';' e '}').
 *
 * CP3: o parser agora constrói a AST (pacote ast). parse() devolve a raiz (Programa),
 * ou null se houve erro; os erros ficam em getErrors().
 * O Scanner/Token do CP1 são usados sem nenhuma alteração.
 */
public class Parser {

    // ------------------------------------------------------------------
    // Conjuntos FIRST / FOLLOW (gerados a partir da gramática; ver o .md)
    // ------------------------------------------------------------------
    // FIRST(cmd)
    private static final Set<TokenType> FIRST_CMD = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.ID, TokenType.IF, TokenType.INT, TokenType.LBRACE, TokenType.RETURN, TokenType.STRING_TYPE, TokenType.WHILE);

    // FIRST(decl)
    private static final Set<TokenType> FIRST_DECL = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.INT, TokenType.STRING_TYPE, TokenType.VOID);

    // FIRST(decl_local)
    private static final Set<TokenType> FIRST_DECL_LOCAL = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.INT, TokenType.STRING_TYPE);

    // FIRST(expr)
    private static final Set<TokenType> FIRST_EXPR = EnumSet.of(TokenType.CHAR_LIT, TokenType.FALSE, TokenType.ID, TokenType.LPAREN, TokenType.MINUS, TokenType.NOT, TokenType.NUM, TokenType.STRING_LIT, TokenType.TRUE);

    // FIRST(func_resto)
    private static final Set<TokenType> FIRST_FUNC_RESTO = EnumSet.of(TokenType.LPAREN);

    // FIRST(lista_args)
    private static final Set<TokenType> FIRST_LISTA_ARGS = EnumSet.of(TokenType.CHAR_LIT, TokenType.FALSE, TokenType.ID, TokenType.LPAREN, TokenType.MINUS, TokenType.NOT, TokenType.NUM, TokenType.STRING_LIT, TokenType.TRUE);

    // FIRST(lista_params)
    private static final Set<TokenType> FIRST_LISTA_PARAMS = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.INT, TokenType.STRING_TYPE);

    // FIRST(primario)
    private static final Set<TokenType> FIRST_PRIMARIO = EnumSet.of(TokenType.CHAR_LIT, TokenType.FALSE, TokenType.ID, TokenType.LPAREN, TokenType.NUM, TokenType.STRING_LIT, TokenType.TRUE);

    // FIRST(tipo)
    private static final Set<TokenType> FIRST_TIPO = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.INT, TokenType.STRING_TYPE);

    // FIRST(var_resto)
    private static final Set<TokenType> FIRST_VAR_RESTO = EnumSet.of(TokenType.ASSIGN, TokenType.SEMI);

    // FOLLOW(add_cauda)
    private static final Set<TokenType> FOLLOW_ADD_CAUDA = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.GE, TokenType.GT, TokenType.LE, TokenType.LT, TokenType.NEQ, TokenType.OR, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(and_cauda)
    private static final Set<TokenType> FOLLOW_AND_CAUDA = EnumSet.of(TokenType.COMMA, TokenType.OR, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(args)
    private static final Set<TokenType> FOLLOW_ARGS = EnumSet.of(TokenType.RPAREN);

    // FOLLOW(cmd)
    private static final Set<TokenType> FOLLOW_CMD = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.ID, TokenType.IF, TokenType.INT, TokenType.LBRACE, TokenType.RBRACE, TokenType.RETURN, TokenType.STRING_TYPE, TokenType.WHILE);

    // FOLLOW(cmd_id)
    private static final Set<TokenType> FOLLOW_CMD_ID = EnumSet.of(TokenType.SEMI);

    // FOLLOW(decl)
    private static final Set<TokenType> FOLLOW_DECL = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.EOF, TokenType.INT, TokenType.STRING_TYPE, TokenType.VOID);

    // FOLLOW(decl_resto)
    private static final Set<TokenType> FOLLOW_DECL_RESTO = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.EOF, TokenType.INT, TokenType.STRING_TYPE, TokenType.VOID);

    // FOLLOW(else_corpo)
    private static final Set<TokenType> FOLLOW_ELSE_CORPO = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.ID, TokenType.IF, TokenType.INT, TokenType.LBRACE, TokenType.RBRACE, TokenType.RETURN, TokenType.STRING_TYPE, TokenType.WHILE);

    // FOLLOW(else_opt)
    private static final Set<TokenType> FOLLOW_ELSE_OPT = EnumSet.of(TokenType.BOOL, TokenType.CHAR, TokenType.DOUBLE, TokenType.ID, TokenType.IF, TokenType.INT, TokenType.LBRACE, TokenType.RBRACE, TokenType.RETURN, TokenType.STRING_TYPE, TokenType.WHILE);

    // FOLLOW(eq_cauda)
    private static final Set<TokenType> FOLLOW_EQ_CAUDA = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.OR, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(init_opt)
    private static final Set<TokenType> FOLLOW_INIT_OPT = EnumSet.of(TokenType.SEMI);

    // FOLLOW(lista_args_cauda)
    private static final Set<TokenType> FOLLOW_LISTA_ARGS_CAUDA = EnumSet.of(TokenType.RPAREN);

    // FOLLOW(lista_cmd)
    private static final Set<TokenType> FOLLOW_LISTA_CMD = EnumSet.of(TokenType.RBRACE);

    // FOLLOW(lista_decl)
    private static final Set<TokenType> FOLLOW_LISTA_DECL = EnumSet.of(TokenType.EOF);

    // FOLLOW(lista_params_cauda)
    private static final Set<TokenType> FOLLOW_LISTA_PARAMS_CAUDA = EnumSet.of(TokenType.RPAREN);

    // FOLLOW(mul_cauda)
    private static final Set<TokenType> FOLLOW_MUL_CAUDA = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.GE, TokenType.GT, TokenType.LE, TokenType.LT, TokenType.MINUS, TokenType.NEQ, TokenType.OR, TokenType.PLUS, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(or_cauda)
    private static final Set<TokenType> FOLLOW_OR_CAUDA = EnumSet.of(TokenType.COMMA, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(params)
    private static final Set<TokenType> FOLLOW_PARAMS = EnumSet.of(TokenType.RPAREN);

    // FOLLOW(primario)
    private static final Set<TokenType> FOLLOW_PRIMARIO = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.GE, TokenType.GT, TokenType.LE, TokenType.LT, TokenType.MINUS, TokenType.NEQ, TokenType.OR, TokenType.PLUS, TokenType.RPAREN, TokenType.SEMI, TokenType.SLASH, TokenType.STAR);

    // FOLLOW(primario_id)
    private static final Set<TokenType> FOLLOW_PRIMARIO_ID = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.GE, TokenType.GT, TokenType.LE, TokenType.LT, TokenType.MINUS, TokenType.NEQ, TokenType.OR, TokenType.PLUS, TokenType.RPAREN, TokenType.SEMI, TokenType.SLASH, TokenType.STAR);

    // FOLLOW(rel_cauda)
    private static final Set<TokenType> FOLLOW_REL_CAUDA = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.NEQ, TokenType.OR, TokenType.RPAREN, TokenType.SEMI);

    // FOLLOW(ret_valor)
    private static final Set<TokenType> FOLLOW_RET_VALOR = EnumSet.of(TokenType.SEMI);

    // FOLLOW(tipo)
    private static final Set<TokenType> FOLLOW_TIPO = EnumSet.of(TokenType.ID);

    // FOLLOW(unario)
    private static final Set<TokenType> FOLLOW_UNARIO = EnumSet.of(TokenType.AND, TokenType.COMMA, TokenType.EQ, TokenType.GE, TokenType.GT, TokenType.LE, TokenType.LT, TokenType.MINUS, TokenType.NEQ, TokenType.OR, TokenType.PLUS, TokenType.RPAREN, TokenType.SEMI, TokenType.SLASH, TokenType.STAR);


    /** Âncoras de sincronização extras (além de FOLLOW): fim de comando ';', fim de bloco '}'
     *  e início de bloco '{'. Param o descarte de tokens sem estragar a estrutura de blocos. */
    private static final Set<TokenType> ANCHORS = EnumSet.of(TokenType.SEMI, TokenType.RBRACE, TokenType.LBRACE);

    private static final Map<TokenType, String> NOMES = new EnumMap<>(TokenType.class);
    static {
        NOMES.put(TokenType.ID, "identificador");
        NOMES.put(TokenType.NUM, "número");
        NOMES.put(TokenType.STRING_LIT, "string");
        NOMES.put(TokenType.CHAR_LIT, "char");
        NOMES.put(TokenType.LPAREN, "'('");
        NOMES.put(TokenType.RPAREN, "')'");
        NOMES.put(TokenType.LBRACE, "'{'");
        NOMES.put(TokenType.RBRACE, "'}'");
        NOMES.put(TokenType.SEMI, "';'");
        NOMES.put(TokenType.COMMA, "','");
        NOMES.put(TokenType.ASSIGN, "'='");
        NOMES.put(TokenType.EOF, "fim do arquivo");
        NOMES.put(TokenType.IF, "'if'");
        NOMES.put(TokenType.ELSE, "'else'");
        NOMES.put(TokenType.WHILE, "'while'");
        NOMES.put(TokenType.RETURN, "'return'");
        NOMES.put(TokenType.VOID, "'void'");
    }


    // Estado do parser

    private final Scanner scanner;
    private Token current;            // lookahead (1 token)
    private int tokenIndex = 0;       // quantos tokens já foram consumidos
    private int lastErrorIndex = -1;  // índice do token onde o último erro foi reportado
    private int lexicalErrors = 0;    // tokens ERROR vindos do scanner (já reportados por ele)
    private final List<String> errors = new ArrayList<>();
    private final List<Integer> errorLines = new ArrayList<>();

    public Parser(Scanner scanner) {
        this.scanner = scanner;
        advance();
        tokenIndex = 0;
    }

    /** Devolve a raiz da AST, ou null se houve algum erro (sintático ou léxico).
     *  Árvore com erro nunca é entregue às fases seguintes. */
    public Programa parse() {
        Programa arvore = parsePrograma();
        if (!errors.isEmpty() || lexicalErrors > 0) {
            return null;
        }
        return arvore;
    }

    public List<String> getErrors() { return errors; }
    public List<Integer> getErrorLines() { return errorLines; }
    public int getLexicalErrors() { return lexicalErrors; }


    // Infraestrutura: leitura de tokens, match, erro e sincronização


    /** Consome o token atual e lê o próximo. Tokens ERROR do scanner são descartados
     *  (o scanner já reportou o erro léxico); o parser só enxerga tokens "bons". */
    private void advance() {
        do {
            current = scanner.nextToken();
            if (current.type == TokenType.ERROR) lexicalErrors++;
        } while (current.type == TokenType.ERROR);
        tokenIndex++;
    }

    private boolean is(TokenType t) {
        return current.type == t;
    }

    /** Terminal: se bater, consome; senão reporta erro (sem consumir, como se o token faltante fosse inserido). */
    private void match(TokenType t) {
        if (current.type == t) {
            advance();
        } else {
            error("esperado " + nome(t) + " mas encontrado " + encontrado());
        }
    }

    private String nome(TokenType t) {
        return NOMES.getOrDefault(t, t.name());
    }

    private String encontrado() {
        if (current.type == TokenType.EOF) return "fim do arquivo";
        return "'" + current.lexeme + "'";
    }

    /** Reporta um erro sintático. Evita relatar vários erros no mesmo token (cascata). */
    private void error(String msg) {
        if (tokenIndex == lastErrorIndex) return;
        lastErrorIndex = tokenIndex;
        String full = "Erro sintático (linha " + current.line + ", coluna " + current.column + "): " + msg;
        errors.add(full);
        errorLines.add(current.line);
        System.err.println(full);
    }

    /** Modo pânico: descarta tokens até achar um token de sincronização ou o EOF.
     *  Se o token atual já é de sincronização, não consome nada. */
    private void sync(Set<TokenType> follow) {
        while (current.type != TokenType.EOF
                && !follow.contains(current.type)
                && !ANCHORS.contains(current.type)) {
            advance();
        }
    }

    private void errorSync(String msg, Set<TokenType> follow) {
        error(msg);
        sync(follow);
    }



    // Gramática: um método por não-terminal
    //
    // CP3: cada parseX() que corresponde a um nó da AST devolve esse nó. Os auxiliares devolvem
    // a "peça" que vira atributo de outro nó (String do tipo, lista de parâmetros, inicialização...).
    // As decisões por FIRST, o ε por FOLLOW e a sincronização são exatamente as do CP2.
    // Num caminho de erro o método pode devolver null: não há problema, porque o parser nunca lê
    // os campos dos nós que monta, e com erro a árvore inteira é descartada (parse() devolve null).


    // programa -> lista_decl EOF
    private Programa parsePrograma() {
        Token ini = current;
        List<Node> decls = parseListaDecl();
        match(TokenType.EOF);
        return new Programa(decls, ini.line, ini.column);
    }

    // lista_decl -> decl lista_decl | ε        (ε só se lookahead ∈ FOLLOW = {EOF})
    // Escrito como laço (equivale à recursão de cauda) para não estourar a pilha em programas grandes.
    // Não vira nó: vira a lista Programa.decls.
    private List<Node> parseListaDecl() {
        List<Node> decls = new ArrayList<>();
        while (true) {
            if (FIRST_DECL.contains(current.type)) {
                decls.add(parseDecl());
            } else if (FOLLOW_LISTA_DECL.contains(current.type)) {
                return decls; // ε
            } else {
                error("declaração esperada (tipo ou 'void') mas encontrado " + encontrado());
                // descarta até o início de uma nova declaração; consome ao menos 1 token (sem loop infinito)
                while (current.type != TokenType.EOF && !FIRST_DECL.contains(current.type)) {
                    advance();
                }
            }
        }
    }

    // decl -> tipo ID decl_resto | VOID ID func_resto
    // Devolve um DeclVar (variável global) ou um DeclFunc.
    private Node parseDecl() {
        Token ini = current;
        if (FIRST_TIPO.contains(current.type)) {
            String tipo = parseTipo();
            Token id = current;
            match(TokenType.ID);
            return parseDeclResto(ini, tipo, id.lexeme);
        } else if (is(TokenType.VOID)) {
            match(TokenType.VOID);
            Token id = current;
            match(TokenType.ID);
            return parseFuncResto(ini, "void", id.lexeme);
        } else {
            errorSync("declaração esperada mas encontrado " + encontrado(), FOLLOW_DECL);
            return null;
        }
    }

    // decl_resto -> func_resto | var_resto
    // Não-terminal da fatoração: recebe o "tipo ID" já lido e decide qual nó montar.
    private Node parseDeclResto(Token ini, String tipo, String nome) {
        if (FIRST_FUNC_RESTO.contains(current.type)) {
            return parseFuncResto(ini, tipo, nome);
        } else if (FIRST_VAR_RESTO.contains(current.type)) {
            Expr init = parseVarResto();
            return new DeclVar(tipo, nome, init, ini.line, ini.column);
        } else {
            errorSync("esperado '(' (função) ou '=' / ';' (variável) mas encontrado " + encontrado(), FOLLOW_DECL_RESTO);
            return null;
        }
    }

    // func_resto -> '(' params ')' bloco
    private DeclFunc parseFuncResto(Token ini, String tipo, String nome) {
        match(TokenType.LPAREN);
        List<Param> params = parseParams();
        match(TokenType.RPAREN);
        Bloco corpo = parseBloco();
        return new DeclFunc(tipo, nome, params, corpo, ini.line, ini.column);
    }

    // var_resto -> init_opt ';'
    // Devolve a expressão de inicialização (ou null), que vira o atributo DeclVar.init.
    private Expr parseVarResto() {
        Expr init = parseInitOpt();
        match(TokenType.SEMI);
        return init;
    }

    // init_opt -> '=' expr | ε                 (ε só se lookahead ∈ FOLLOW = {';'})
    private Expr parseInitOpt() {
        if (is(TokenType.ASSIGN)) {
            match(TokenType.ASSIGN);
            return parseExpr();
        } else if (FOLLOW_INIT_OPT.contains(current.type)) {
            return null; // ε: sem inicialização
        } else {
            errorSync("esperado '=' ou ';' mas encontrado " + encontrado(), FOLLOW_INIT_OPT);
            return null;
        }
    }

    // tipo -> int | double | bool | char | string
    // Não vira nó: vira um atributo String ("int", "double", ...) de DeclVar, DeclFunc e Param.
    private String parseTipo() {
        if (FIRST_TIPO.contains(current.type)) {
            String tipo = current.lexeme;
            match(current.type);
            return tipo;
        } else {
            errorSync("tipo esperado (int, double, bool, char, string) mas encontrado " + encontrado(), FOLLOW_TIPO);
            return null;
        }
    }

    // params -> lista_params | ε                (ε só se lookahead ∈ FOLLOW = {')'})
    private List<Param> parseParams() {
        List<Param> params = new ArrayList<>();
        if (FIRST_LISTA_PARAMS.contains(current.type)) {
            parseListaParams(params);
        } else if (FOLLOW_PARAMS.contains(current.type)) {
            // ε: lista vazia
        } else {
            errorSync("parâmetro ou ')' esperado mas encontrado " + encontrado(), FOLLOW_PARAMS);
        }
        return params;
    }

    // lista_params -> param lista_params_cauda
    private void parseListaParams(List<Param> params) {
        params.add(parseParam());
        parseListaParamsCauda(params);
    }

    // lista_params_cauda -> ',' param lista_params_cauda | ε
    private void parseListaParamsCauda(List<Param> params) {
        if (is(TokenType.COMMA)) {
            match(TokenType.COMMA);
            params.add(parseParam());
            parseListaParamsCauda(params);
        } else if (FOLLOW_LISTA_PARAMS_CAUDA.contains(current.type)) {
            // ε
        } else {
            errorSync("esperado ',' ou ')' mas encontrado " + encontrado(), FOLLOW_LISTA_PARAMS_CAUDA);
        }
    }

    // param -> tipo ID
    private Param parseParam() {
        Token ini = current;
        String tipo = parseTipo();
        Token id = current;
        match(TokenType.ID);
        return new Param(tipo, id.lexeme, ini.line, ini.column);
    }

    // bloco -> '{' lista_cmd '}'
    private Bloco parseBloco() {
        Token ini = current;
        match(TokenType.LBRACE);
        List<Cmd> cmds = parseListaCmd();
        match(TokenType.RBRACE);
        return new Bloco(cmds, ini.line, ini.column);
    }

    // lista_cmd -> cmd lista_cmd | ε            (ε só se lookahead ∈ FOLLOW = {'}'})
    // Também escrito como laço. No erro, sincroniza em ';' ou '}'.  Não vira nó: vira Bloco.cmds.
    private List<Cmd> parseListaCmd() {
        List<Cmd> cmds = new ArrayList<>();
        while (true) {
            if (FIRST_CMD.contains(current.type)) {
                cmds.add(parseCmd());
            } else if (FOLLOW_LISTA_CMD.contains(current.type)) {
                return cmds; // ε
            } else {
                errorSync("comando esperado mas encontrado " + encontrado(), FOLLOW_LISTA_CMD);
                if (is(TokenType.SEMI)) {
                    advance();            // consome o ';' de ancoragem e continua nos próximos comandos
                } else if (FIRST_CMD.contains(current.type)) {
                    // '{' (âncora que começa um comando): volta ao laço, parseCmd vai consumi-lo
                } else {
                    return cmds;          // '}' ou EOF: deixa o bloco tratar
                }
            }
        }
    }

    // cmd -> decl_local | if_cmd | while_cmd | return_cmd | bloco | ID cmd_id ';'
    private Cmd parseCmd() {
        if (FIRST_DECL_LOCAL.contains(current.type)) {
            return parseDeclLocal();
        } else if (is(TokenType.IF)) {
            return parseIfCmd();
        } else if (is(TokenType.WHILE)) {
            return parseWhileCmd();
        } else if (is(TokenType.RETURN)) {
            return parseReturnCmd();
        } else if (is(TokenType.LBRACE)) {
            return parseBloco();
        } else if (is(TokenType.ID)) {
            Token id = current;
            match(TokenType.ID);
            Cmd cmd = parseCmdId(id);
            match(TokenType.SEMI);
            return cmd;
        } else {
            errorSync("comando esperado mas encontrado " + encontrado(), FOLLOW_CMD);
            return null;
        }
    }

    // cmd_id -> '=' expr | '(' args ')'
    // Não-terminal da fatoração: recebe o ID já lido e monta um Atrib ou um CmdChamada.
    private Cmd parseCmdId(Token id) {
        if (is(TokenType.ASSIGN)) {
            match(TokenType.ASSIGN);
            Expr valor = parseExpr();
            return new Atrib(id.lexeme, valor, id.line, id.column);
        } else if (is(TokenType.LPAREN)) {
            match(TokenType.LPAREN);
            List<Expr> args = parseArgs();
            match(TokenType.RPAREN);
            Chamada chamada = new Chamada(id.lexeme, args, id.line, id.column);
            return new CmdChamada(chamada, id.line, id.column);
        } else {
            errorSync("esperado '=' (atribuição) ou '(' (chamada) mas encontrado " + encontrado(), FOLLOW_CMD_ID);
            return null;
        }
    }

    // decl_local -> tipo ID var_resto
    private DeclVar parseDeclLocal() {
        Token ini = current;
        String tipo = parseTipo();
        Token id = current;
        match(TokenType.ID);
        Expr init = parseVarResto();
        return new DeclVar(tipo, id.lexeme, init, ini.line, ini.column);
    }

    // if_cmd -> 'if' '(' expr ')' bloco else_opt
    private If parseIfCmd() {
        Token ini = current;
        match(TokenType.IF);
        match(TokenType.LPAREN);
        Expr cond = parseExpr();
        match(TokenType.RPAREN);
        Bloco entao = parseBloco();
        Cmd senao = parseElseOpt();
        return new If(cond, entao, senao, ini.line, ini.column);
    }

    // else_opt -> 'else' else_corpo | ε        (ε só se lookahead ∈ FOLLOW(else_opt))
    // Não vira nó: vira o atributo If.senao (null quando não há else).
    private Cmd parseElseOpt() {
        if (is(TokenType.ELSE)) {
            match(TokenType.ELSE);
            return parseElseCorpo();
        } else if (FOLLOW_ELSE_OPT.contains(current.type)) {
            return null; // ε: sem else
        } else {
            errorSync("esperado 'else' ou próximo comando mas encontrado " + encontrado(), FOLLOW_ELSE_OPT);
            return null;
        }
    }

    // else_corpo -> bloco | if_cmd            (permite "else if")
    private Cmd parseElseCorpo() {
        if (is(TokenType.LBRACE)) {
            return parseBloco();
        } else if (is(TokenType.IF)) {
            return parseIfCmd();
        } else {
            errorSync("esperado '{' ou 'if' depois de 'else' mas encontrado " + encontrado(), FOLLOW_ELSE_CORPO);
            return null;
        }
    }

    // while_cmd -> 'while' '(' expr ')' bloco
    private While parseWhileCmd() {
        Token ini = current;
        match(TokenType.WHILE);
        match(TokenType.LPAREN);
        Expr cond = parseExpr();
        match(TokenType.RPAREN);
        Bloco corpo = parseBloco();
        return new While(cond, corpo, ini.line, ini.column);
    }

    // return_cmd -> 'return' ret_valor ';'
    private Retorno parseReturnCmd() {
        Token ini = current;
        match(TokenType.RETURN);
        Expr valor = parseRetValor();
        match(TokenType.SEMI);
        return new Retorno(valor, ini.line, ini.column);
    }

    // ret_valor -> expr | ε                    (ε só se lookahead ∈ FOLLOW = {';'})
    private Expr parseRetValor() {
        if (FIRST_EXPR.contains(current.type)) {
            return parseExpr();
        } else if (FOLLOW_RET_VALOR.contains(current.type)) {
            return null; // ε: retorno sem valor
        } else {
            errorSync("esperada expressão ou ';' mas encontrado " + encontrado(), FOLLOW_RET_VALOR);
            return null;
        }
    }

    // args -> lista_args | ε                   (ε só se lookahead ∈ FOLLOW = {')'})
    private List<Expr> parseArgs() {
        List<Expr> args = new ArrayList<>();
        if (FIRST_LISTA_ARGS.contains(current.type)) {
            parseListaArgs(args);
        } else if (FOLLOW_ARGS.contains(current.type)) {
            // ε: lista vazia
        } else {
            errorSync("argumento ou ')' esperado mas encontrado " + encontrado(), FOLLOW_ARGS);
        }
        return args;
    }

    // lista_args -> expr lista_args_cauda
    private void parseListaArgs(List<Expr> args) {
        args.add(parseExpr());
        parseListaArgsCauda(args);
    }

    // lista_args_cauda -> ',' expr lista_args_cauda | ε
    private void parseListaArgsCauda(List<Expr> args) {
        if (is(TokenType.COMMA)) {
            match(TokenType.COMMA);
            args.add(parseExpr());
            parseListaArgsCauda(args);
        } else if (FOLLOW_LISTA_ARGS_CAUDA.contains(current.type)) {
            // ε
        } else {
            errorSync("esperado ',' ou ')' mas encontrado " + encontrado(), FOLLOW_LISTA_ARGS_CAUDA);
        }
    }

    // ------------------------- expressões -------------------------
    // Uma camada por nível de precedência (da menor para a maior):
    //   ||   &&   == !=   < <= > >=   + -   * /   unário (! -)   primário
    //
    // Padrão do CP3 para os níveis binários (Aula 7):
    //   X_expr  lê o primeiro operando e passa para a cauda;
    //   X_cauda(esq, ini) recebe o operando esquerdo JÁ construído; a cada operador lido monta
    //           Bin(op, esq, dir) e passa esse Bin como novo "esq" para a próxima volta.
    //   Assim a - b - c vira Bin(-, Bin(-, a, b), c): associatividade à esquerda.
    //   'ini' é o primeiro token da expressão inteira (a posição do Bin).

    // expr -> or_expr
    private Expr parseExpr() {
        return parseOrExpr();
    }

    // or_expr -> and_expr or_cauda
    private Expr parseOrExpr() {
        Token ini = current;
        Expr esq = parseAndExpr();
        return parseOrCauda(esq, ini);
    }

    // or_cauda -> '||' and_expr or_cauda | ε
    private Expr parseOrCauda(Expr esq, Token ini) {
        if (is(TokenType.OR)) {
            Token op = current;
            match(TokenType.OR);
            Expr dir = parseAndExpr();
            return parseOrCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_OR_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_OR_CAUDA);
            return esq;
        }
    }

    // and_expr -> eq_expr and_cauda
    private Expr parseAndExpr() {
        Token ini = current;
        Expr esq = parseEqExpr();
        return parseAndCauda(esq, ini);
    }

    // and_cauda -> '&&' eq_expr and_cauda | ε
    private Expr parseAndCauda(Expr esq, Token ini) {
        if (is(TokenType.AND)) {
            Token op = current;
            match(TokenType.AND);
            Expr dir = parseEqExpr();
            return parseAndCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_AND_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_AND_CAUDA);
            return esq;
        }
    }

    // eq_expr -> rel_expr eq_cauda
    private Expr parseEqExpr() {
        Token ini = current;
        Expr esq = parseRelExpr();
        return parseEqCauda(esq, ini);
    }

    // eq_cauda -> '==' rel_expr eq_cauda | '!=' rel_expr eq_cauda | ε
    private Expr parseEqCauda(Expr esq, Token ini) {
        if (is(TokenType.EQ) || is(TokenType.NEQ)) {   // duas alternativas com o mesmo corpo
            Token op = current;
            match(current.type);
            Expr dir = parseRelExpr();
            return parseEqCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_EQ_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_EQ_CAUDA);
            return esq;
        }
    }

    // rel_expr -> add_expr rel_cauda
    private Expr parseRelExpr() {
        Token ini = current;
        Expr esq = parseAddExpr();
        return parseRelCauda(esq, ini);
    }

    // rel_cauda -> ('<' | '<=' | '>' | '>=') add_expr rel_cauda | ε
    private Expr parseRelCauda(Expr esq, Token ini) {
        if (is(TokenType.LT) || is(TokenType.LE) || is(TokenType.GT) || is(TokenType.GE)) {
            Token op = current;
            match(current.type);
            Expr dir = parseAddExpr();
            return parseRelCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_REL_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_REL_CAUDA);
            return esq;
        }
    }

    // add_expr -> mul_expr add_cauda
    private Expr parseAddExpr() {
        Token ini = current;
        Expr esq = parseMulExpr();
        return parseAddCauda(esq, ini);
    }

    // add_cauda -> ('+' | '-') mul_expr add_cauda | ε
    private Expr parseAddCauda(Expr esq, Token ini) {
        if (is(TokenType.PLUS) || is(TokenType.MINUS)) {
            Token op = current;
            match(current.type);
            Expr dir = parseMulExpr();
            return parseAddCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_ADD_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_ADD_CAUDA);
            return esq;
        }
    }

    // mul_expr -> unario mul_cauda
    private Expr parseMulExpr() {
        Token ini = current;
        Expr esq = parseUnario();
        return parseMulCauda(esq, ini);
    }

    // mul_cauda -> ('*' | '/') unario mul_cauda | ε
    private Expr parseMulCauda(Expr esq, Token ini) {
        if (is(TokenType.STAR) || is(TokenType.SLASH)) {
            Token op = current;
            match(current.type);
            Expr dir = parseUnario();
            return parseMulCauda(new Bin(op.lexeme, esq, dir, ini.line, ini.column), ini);
        } else if (FOLLOW_MUL_CAUDA.contains(current.type)) {
            return esq; // ε
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_MUL_CAUDA);
            return esq;
        }
    }

    // unario -> '!' unario | '-' unario | primario
    private Expr parseUnario() {
        if (is(TokenType.NOT) || is(TokenType.MINUS)) {
            Token op = current;
            match(current.type);
            Expr expr = parseUnario();
            return new Unario(op.lexeme, expr, op.line, op.column);
        } else if (FIRST_PRIMARIO.contains(current.type)) {
            return parsePrimario();
        } else {
            errorSync("expressão esperada mas encontrado " + encontrado(), FOLLOW_UNARIO);
            return null;
        }
    }

    // primario -> NUM | STRING_LIT | CHAR_LIT | True | False | '(' expr ')' | ID primario_id
    private Expr parsePrimario() {
        Token t = current;
        switch (current.type) {
            case NUM:
                match(TokenType.NUM);   // o scanner usa NUM para int e double: o '.' decide
                return new Literal(t.lexeme.contains(".") ? "double" : "int", t.lexeme, t.line, t.column);
            case STRING_LIT:
                match(TokenType.STRING_LIT);
                return new Literal("string", t.lexeme, t.line, t.column);
            case CHAR_LIT:
                match(TokenType.CHAR_LIT);
                return new Literal("char", t.lexeme, t.line, t.column);
            case TRUE:
            case FALSE:
                match(current.type);
                return new Literal("bool", t.lexeme, t.line, t.column);
            case LPAREN:
                match(TokenType.LPAREN);
                Expr dentro = parseExpr();
                match(TokenType.RPAREN);
                return dentro;          // parênteses não viram nó: devolve a expressão de dentro
            case ID:
                match(TokenType.ID);
                return parsePrimarioId(t);
            default:
                errorSync("expressão esperada mas encontrado " + encontrado(), FOLLOW_PRIMARIO);
                return null;
        }
    }

    // primario_id -> '(' args ')' | ε          (ε só se lookahead ∈ FOLLOW(primario_id))
    // Não-terminal da fatoração: recebe o ID já lido e monta uma Chamada ou um Id.
    private Expr parsePrimarioId(Token id) {
        if (is(TokenType.LPAREN)) {
            match(TokenType.LPAREN);
            List<Expr> args = parseArgs();
            match(TokenType.RPAREN);
            return new Chamada(id.lexeme, args, id.line, id.column);
        } else if (FOLLOW_PRIMARIO_ID.contains(current.type)) {
            return new Id(id.lexeme, id.line, id.column); // ε: é só uma variável
        } else {
            errorSync("operador ou fim da expressão esperado mas encontrado " + encontrado(), FOLLOW_PRIMARIO_ID);
            return new Id(id.lexeme, id.line, id.column);
        }
    }
}
