import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class Scanner {
    private final String source;
    private int pos = 0;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("int", TokenType.INT);
        KEYWORDS.put("double", TokenType.DOUBLE);
        KEYWORDS.put("bool", TokenType.BOOL);
        KEYWORDS.put("char", TokenType.CHAR);
        KEYWORDS.put("string", TokenType.STRING_TYPE);
        KEYWORDS.put("return", TokenType.RETURN);
        KEYWORDS.put("True", TokenType.TRUE);
        KEYWORDS.put("False", TokenType.FALSE);
        KEYWORDS.put("void", TokenType.VOID);
    }

    public Scanner(String source) {
        this.source = source;
    }

    private boolean hasNext() {
        return pos < source.length();
    }

    private char peek() {
        return source.charAt(pos);
    }

    private char advance() {
        char c = source.charAt(pos);
        pos++;
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }

    private void skipWhitespaceAndComments() {
        while (hasNext()) {
            char c = peek();
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                advance();
            } else if (c == '/' && pos + 1 < source.length() && source.charAt(pos + 1) == '/') {
                while (hasNext() && peek() != '\n') {
                    advance();
                }
            } else if (c == '/' && pos + 1 < source.length() && source.charAt(pos + 1) == '*') {
                advance();
                advance();
                while (hasNext() && !(peek() == '*' && pos + 1 < source.length() && source.charAt(pos + 1) == '/')) {
                    advance();
                }
                if (hasNext()) {
                    advance();
                    advance();
                }
            } else {
                break;
            }
        }
    }

    private boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private Token scanIdentifierOrKeyword(int startLine, int startColumn) {
        StringBuilder sb = new StringBuilder();

        while (hasNext() && (isLetter(peek()) || isDigit(peek()) || peek() == '_')) {
            sb.append(advance());
        }

        String lexeme = sb.toString();

        if (KEYWORDS.containsKey(lexeme)) {
            return new Token(KEYWORDS.get(lexeme), lexeme, startLine, startColumn);
        } else {
            return new Token(TokenType.ID, lexeme, startLine, startColumn);
        }
    }

    private Token scanNumber(int startLine, int startColumn) {
        StringBuilder sb = new StringBuilder();

        while (hasNext() && isDigit(peek())) {
            sb.append(advance());
        }

        if (hasNext() && peek() == '.' && pos + 1 < source.length() && isDigit(source.charAt(pos + 1))) {
            sb.append(advance());
            while (hasNext() && isDigit(peek())) {
                sb.append(advance());
            }
        }

        String lexeme = sb.toString();
        return new Token(TokenType.NUM, lexeme, startLine, startColumn);
    }

    private Token scanOperator(int startLine, int startColumn) {
        char c = advance();

        switch (c) {
            case '=':
                if (hasNext() && peek() == '=') {
                    advance();
                    return new Token(TokenType.EQ, "==", startLine, startColumn);
                }
                return new Token(TokenType.ASSIGN, "=", startLine, startColumn);

            case '<':
                if (hasNext() && peek() == '=') {
                    advance();
                    return new Token(TokenType.LE, "<=", startLine, startColumn);
                }
                return new Token(TokenType.LT, "<", startLine, startColumn);

            case '>':
                if (hasNext() && peek() == '=') {
                    advance();
                    return new Token(TokenType.GE, ">=", startLine, startColumn);
                }
                return new Token(TokenType.GT, ">", startLine, startColumn);

            case '!':
                if (hasNext() && peek() == '=') {
                    advance();
                    return new Token(TokenType.NEQ, "!=", startLine, startColumn);
                }
                return new Token(TokenType.NOT, "!", startLine, startColumn);

            case '+':
                return new Token(TokenType.PLUS, "+", startLine, startColumn);

            case '-':
                return new Token(TokenType.MINUS, "-", startLine, startColumn);

            case '*':
                return new Token(TokenType.STAR, "*", startLine, startColumn);

            case '/':
                return new Token(TokenType.SLASH, "/", startLine, startColumn);

            case '&':
                if (hasNext() && peek() == '&') {
                    advance();
                    return new Token(TokenType.AND, "&&", startLine, startColumn);
                }
                throw new RuntimeException("Erro léxico: '&' isolado não é válido (linha " + startLine + ")");

            case '|':
                if (hasNext() && peek() == '|') {
                    advance();
                    return new Token(TokenType.OR, "||", startLine, startColumn);
                }
                throw new RuntimeException("Erro léxico: '|' isolado não é válido (linha " + startLine + ")");

            default:
                throw new RuntimeException("Caractere não reconhecido: '" + c + "' (linha " + startLine + ")");
        }
    }

    private Token scanString(int startLine, int startColumn) {
        StringBuilder sb = new StringBuilder();
        advance(); // consome a aspas de abertura

        while (hasNext() && peek() != '"') {
            if (peek() == '\\' && pos + 1 < source.length() &&
                (source.charAt(pos + 1) == '"' || source.charAt(pos + 1) == '\\')) {
                sb.append(advance());
                sb.append(advance());
            } else {
                sb.append(advance());
            }
        }

        if (!hasNext()) {
            throw new RuntimeException("Erro léxico: string não fechada até o EOF (linha " + startLine + ")");
        }

        advance(); // consome a aspas de fechamento

        String lexeme = sb.toString();
        return new Token(TokenType.STRING_LIT, lexeme, startLine, startColumn);
    }

    private Token scanChar(int startLine, int startColumn) {
        advance(); // consome a aspas simples de abertura

        if (!hasNext()) {
            throw new RuntimeException("Erro léxico: char não fechado até o EOF (linha " + startLine + ")");
        }

        char content = advance();

        if (!hasNext() || peek() != '\'') {
            throw new RuntimeException("Erro léxico: char com mais de 1 caractere ou não fechado (linha " + startLine + ")");
        }

        advance(); // consome a aspas simples de fechamento

        return new Token(TokenType.CHAR_LIT, String.valueOf(content), startLine, startColumn);
    }

    private Token scanDelimiter(int startLine, int startColumn) {
        char c = advance();

        switch (c) {
            case '(':
                return new Token(TokenType.LPAREN, "(", startLine, startColumn);
            case ')':
                return new Token(TokenType.RPAREN, ")", startLine, startColumn);
            case '{':
                return new Token(TokenType.LBRACE, "{", startLine, startColumn);
            case '}':
                return new Token(TokenType.RBRACE, "}", startLine, startColumn);
            case ';':
                return new Token(TokenType.SEMI, ";", startLine, startColumn);
            case ',':
                return new Token(TokenType.COMMA, ",", startLine, startColumn);
            default:
                throw new RuntimeException("Delimitador não reconhecido: '" + c + "'");
        }
    }

    public Token nextToken() {
        skipWhitespaceAndComments();

        if (!hasNext()) {
            return new Token(TokenType.EOF, "", line, column);
        }

        int startLine = line;
        int startColumn = column;
        char c = peek();

        try {
            if (isLetter(c)) {
                return scanIdentifierOrKeyword(startLine, startColumn);
            }

            if (isDigit(c)) {
                return scanNumber(startLine, startColumn);
            }

            if (c == '=' || c == '<' || c == '>' || c == '!' ||
                c == '+' || c == '-' || c == '*' || c == '/' ||
                c == '&' || c == '|') {
                return scanOperator(startLine, startColumn);
            }

            if (c == '"') {
                return scanString(startLine, startColumn);
            }

            if (c == '\'') {
                return scanChar(startLine, startColumn);
            }

            if (c == '(' || c == ')' || c == '{' || c == '}' || c == ';' || c == ',') {
                return scanDelimiter(startLine, startColumn);
            }

            advance();
            throw new RuntimeException("caractere inválido '" + c + "'");

        } catch (RuntimeException e) {
            System.err.println("Erro léxico (linha " + startLine + ", coluna " + startColumn + "): " + e.getMessage());
            return new Token(TokenType.ERROR, String.valueOf(c), startLine, startColumn);
        }
    }
}
