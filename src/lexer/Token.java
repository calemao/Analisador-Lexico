package lexer;

/**
 * Token — Representação interna de um token.
 *
 * PDF 3 — "Representação Interna de Tokens":
 *   Cada token pode guardar 3 informações:
 *
 *   ┌───────────┬──────────────────────────────┐
 *   │  Campo    │  Significado                 │
 *   ├───────────┼──────────────────────────────┤
 *   │  Classe   │  Tipo do token               │
 *   │  Valor    │  Conteúdo (lexema)           │
 *   │  Posição  │  Onde apareceu (linha:col)   │
 *   └───────────┴──────────────────────────────┘
 *
 *   Exemplo do PDF 3:
 *     [id,  x,    linha 3]
 *     [num, 10,   linha 5]
 *
 * PDF 3 — "Tipos de Token":
 *
 *   Token Simples  — não precisa de valor adicional.
 *     Exemplos: if, while, +, -, ;, (
 *     Representação: [IF, —, linha 2]
 *
 *   Token com Argumento — precisa armazenar valor.
 *     Exemplos: identificadores, números, strings.
 *     Representação: [id, "nome"], [num, 10], [str, "texto"]
 */
public class Token {

    // ---- Os três campos do PDF 3 ----
    private final TokenType type;    // CLASSE  — categoria do token
    private final String    lexeme;  // VALOR   — texto real encontrado
    private final int       line;    // POSIÇÃO — linha
    private final int       column;  // POSIÇÃO — coluna

    public Token(TokenType type, String lexeme, int line, int column) {
        this.type   = type;
        this.lexeme = lexeme;
        this.line   = line;
        this.column = column;
    }

    // -------------------------------------------------------------------------
    // PDF 3: "Token Simples — não precisa de valor adicional."
    // Tokens simples são palavras reservadas e delimitadores/operadores fixos.
    // -------------------------------------------------------------------------
    public boolean isSimple() {
        return switch (type) {
            case KEYWORD, DELIMITER, ARITHMETIC_OP, RELATIONAL_OP, ASSIGNMENT -> true;
            default -> false;
        };
    }

    // -------------------------------------------------------------------------
    // PDF 3: "Token com Argumento — precisa armazenar valor."
    // -------------------------------------------------------------------------
    public boolean hasArgument() {
        return !isSimple();
    }

    // ---- Getters ----
    public TokenType getType()   { return type; }
    public String    getLexeme() { return lexeme; }
    public int       getLine()   { return line; }
    public int       getColumn() { return column; }

    /**
     * Representação interna no formato do PDF 3:
     *   [Classe, Valor, Posição]
     *
     * Token simples:    [IF,  —,       L2:C5]
     * Token c/ argum.:  [ID,  montante, L1:C1]
     */
    public String toInternalForm() {
        String classe = type.getDisplayName();
        String valor  = isSimple() ? "—" : lexeme;
        String pos    = "L" + line + ":C" + column;
        return String.format("[%s, %s, %s]", classe, valor, pos);
    }

    /**
     * Formato compacto como no PDF 3:
     *   [id, x, linha 3]
     *   [num, 10, linha 5]
     */
    public String toPDF3Form() {
        Padroes.Padrao pad = Padroes.get(type);
        String tokenName = (pad != null) ? pad.token.toLowerCase() : type.getDisplayName().toLowerCase();
        String valor     = isSimple() ? "—" : lexeme;
        return "[" + tokenName + ", " + valor + ", linha " + line + "]";
    }

    @Override
    public String toString() {
        return String.format("<%s, \"%s\", L%d:C%d>",
                type.getDisplayName(), lexeme, line, column);
    }
}
