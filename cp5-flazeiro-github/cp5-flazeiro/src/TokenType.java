public enum TokenType {
    // identificador e palavras reservadas
    ID,
    IF, ELSE, WHILE, INT, DOUBLE, BOOL, CHAR,
    STRING_TYPE, RETURN, TRUE, FALSE, VOID,

    // Literais
    NUM, STRING_LIT,
    CHAR_LIT,

    // Operadores
    ASSIGN, EQ, LT, LE, GT, GE, NEQ, NOT, PLUS, MINUS, STAR,
    SLASH, AND, OR,

    // Delimitadores
    LPAREN, RPAREN, LBRACE, RBRACE, SEMI, COMMA,

    // Fim do arquivo / erro
    EOF,
    ERROR
}
