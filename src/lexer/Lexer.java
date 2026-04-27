package lexer;

import java.util.*;

/**
 * Lexer — Analisador Léxico (Fase 2 do processo em duas etapas).
 *
 * PDFs 1, 2 e 3 — conceitos implementados:
 *
 * PDF 1: "Lê da esquerda para a direita, agrupa em tokens."
 * PDF 2: Token/Lexema/Padrão, Tabela de Símbolos, fluxo abstrato (id := id + id * num).
 * PDF 3: Representação interna [Classe, Valor, Posição], Token Simples vs com Argumento,
 *        Tabela de Símbolos expandida, tipos de erro (Léxico/Sintático/Semântico),
 *        recuperação de erros.
 */
public class Lexer {

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "if","else","while","for","do","return",
            "int","float","double","char","boolean",
            "void","class","public","private","static",
            "new","null","true","false","break","continue",
            "String","import","package",
            "begin","end","program","var","procedure","function",
            "then","to","downto","array","of","type","const","write","read"
    ));

    private final String source;
    private int pos, line, column;

    private final List<Token>          tokens         = new ArrayList<>();
    private final List<ErroCompilacao> errors         = new ArrayList<>();
    private final SymbolTable          symTable       = new SymbolTable();
    private final StringBuilder        abstractStream = new StringBuilder();

    public Lexer(String source) {
        this.source = source;
        pos = 0; line = 1; column = 1;
    }

    // =========================================================================
    // tokenize()
    // =========================================================================
    public List<Token> tokenize() {
        tokens.clear(); errors.clear(); symTable.clear();
        abstractStream.setLength(0);
        pos = 0; line = 1; column = 1;

        while (pos < source.length()) {
            skipWhitespace();
            if (pos >= source.length()) break;

            char c = peek();
            int tl = line, tc = column;
            Token t;

            if (c == '/' && has(1) && source.charAt(pos+1) == '/')      t = readLineComment(tl,tc);
            else if (c == '/' && has(1) && source.charAt(pos+1) == '*') t = readBlockComment(tl,tc);
            else if (c == '"')                                            t = readString(tl,tc);
            else if (Character.isLetter(c) || c == '_')                  t = readIdentifierOrKeyword(tl,tc);
            else if (Character.isDigit(c))                               t = readNumber(tl,tc);
            else if (c == ':')                                            t = readColonOrAssign(tl,tc);
            else if ("=!<>".indexOf(c) >= 0)                             t = readRelationalOrAssignment(tl,tc);
            else if ("+-*/".indexOf(c) >= 0)                             t = new Token(TokenType.ARITHMETIC_OP, String.valueOf(advance()), tl, tc);
            else if ("();,{}[]".indexOf(c) >= 0)                         t = new Token(TokenType.DELIMITER, String.valueOf(advance()), tl, tc);
            else {
                // --- ERRO LÉXICO ---
                // PDF 3: "Caractere inválido ou token inexistente."
                String errLex = readErrorLexeme();
                ErroCompilacao err = new ErroCompilacao(
                    TipoErro.LEXICO,
                    "lexema inválido '" + errLex + "'",
                    tl, tc, errLex);
                err.marcarRecuperado(); // PDF 3: recuperação — pula o token e continua
                errors.add(err);
                t = new Token(TokenType.ERROR, errLex, tl, tc);
            }

            tokens.add(t);
            processToken(t);
        }

        // Análise semântica simulada — preenche tipos na tabela de símbolos
        // PDF 3: "A tabela é usada pela análise semântica para verificar tipos."
        symTable.applySemanticInfo(tokens);

        // Detecta erros sintáticos simples (PDF 3: "if x +")
        detectSyntaxErrors();

        return Collections.unmodifiableList(tokens);
    }

    // =========================================================================
    // Processamento de token — Tabela de Símbolos + Fluxo Abstrato
    // =========================================================================
    private void processToken(Token t) {
        if (t.getType() == TokenType.COMMENT) return;

        if (t.getType() == TokenType.IDENTIFIER)
            symTable.insert(t.getLexeme(), TokenType.IDENTIFIER, t.getLine());

        switch (t.getType()) {
            case IDENTIFIER    -> abstractStream.append("id ");
            case INTEGER       -> abstractStream.append("num ");
            case FLOAT         -> abstractStream.append("num_real ");
            case KEYWORD       -> abstractStream.append(t.getLexeme()).append(" ");
            case RELATIONAL_OP -> abstractStream.append("op_rel(").append(t.getLexeme()).append(") ");
            case ASSIGNMENT    -> abstractStream.append(t.getLexeme()).append(" ");
            case ARITHMETIC_OP -> abstractStream.append(t.getLexeme()).append(" ");
            case DELIMITER     -> abstractStream.append(t.getLexeme()).append(" ");
            case STRING        -> abstractStream.append("str ");
            case ERROR         -> abstractStream.append("ERRO(").append(t.getLexeme()).append(") ");
            default            -> abstractStream.append(t.getLexeme()).append(" ");
        }
    }

    // =========================================================================
    // Detecção simples de erros sintáticos e semânticos
    // PDF 3: Erros Sintáticos = "Estrutura errada da linguagem. Ex: if x +"
    //        Erros Semânticos = "Sintaxe correta, mas significado errado."
    // =========================================================================
    private void detectSyntaxErrors() {
        List<Token> nonComment = tokens.stream()
            .filter(t -> t.getType() != TokenType.COMMENT)
            .toList();

        for (int i = 0; i < nonComment.size(); i++) {
            Token t = nonComment.get(i);

            // Erro sintático: operador aritmético/relacional sem operando direito
            // PDF 3 exemplo: "if x +"
            if (t.getType() == TokenType.ARITHMETIC_OP || t.getType() == TokenType.RELATIONAL_OP) {
                boolean missingRight = (i + 1 >= nonComment.size())
                    || nonComment.get(i+1).getType() == TokenType.ARITHMETIC_OP
                    || nonComment.get(i+1).getType() == TokenType.RELATIONAL_OP
                    || nonComment.get(i+1).getLexeme().equals(";");
                if (missingRight) {
                    errors.add(new ErroCompilacao(
                        TipoErro.SINTATICO,
                        "operador '" + t.getLexeme() + "' sem operando direito",
                        t.getLine(), t.getColumn(),
                        t.getLexeme()));
                }
            }

            // Erro sintático: if sem condição entre parênteses
            if (t.getType() == TokenType.KEYWORD && t.getLexeme().equals("if")) {
                boolean missingParen = (i + 1 < nonComment.size())
                    && !nonComment.get(i+1).getLexeme().equals("(");
                if (missingParen) {
                    errors.add(new ErroCompilacao(
                        TipoErro.SINTATICO,
                        "'if' sem parênteses na condição (esperado '(')",
                        t.getLine(), t.getColumn(), "if"));
                }
            }

            // Erro semântico: uso de identificador não declarado
            // PDF 3: "Sintaxe correta, mas significado errado."
            if (t.getType() == TokenType.IDENTIFIER) {
                SymbolTable.Entry entry = symTable.lookup(t.getLexeme());
                if (entry != null && !entry.isDeclared() && !entry.getDataType().equals("?")) {
                    // Tem tipo mas não foi marcado como declarado — inconsistência
                }
                // Nota: não marcamos erro aqui pois nosso lexer não é completo
            }
        }
    }

    // =========================================================================
    // Leitores de token
    // =========================================================================
    private Token readIdentifierOrKeyword(int l, int c) {
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && (Character.isLetterOrDigit(peek()) || peek() == '_'))
            sb.append(advance());
        String word = sb.toString();
        TokenType type = KEYWORDS.contains(word) ? TokenType.KEYWORD : TokenType.IDENTIFIER;
        return new Token(type, word, l, c);
    }

    private Token readNumber(int l, int c) {
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && Character.isDigit(peek())) sb.append(advance());
        if (pos < source.length() && peek() == '.' &&
            has(1) && Character.isDigit(source.charAt(pos+1))) {
            sb.append(advance());
            while (pos < source.length() && Character.isDigit(peek())) sb.append(advance());
            return new Token(TokenType.FLOAT, sb.toString(), l, c);
        }
        return new Token(TokenType.INTEGER, sb.toString(), l, c);
    }

    private Token readColonOrAssign(int l, int c) {
        advance();
        if (pos < source.length() && peek() == '=') { advance(); return new Token(TokenType.ASSIGNMENT, ":=", l, c); }
        return new Token(TokenType.DELIMITER, ":", l, c);
    }

    private Token readRelationalOrAssignment(int l, int c) {
        char ch = advance();
        if (pos < source.length() && peek() == '=') {
            String op = "" + ch + advance();
            return new Token(ch == '=' ? TokenType.RELATIONAL_OP : TokenType.RELATIONAL_OP, op, l, c);
        }
        if (ch == '=') return new Token(TokenType.ASSIGNMENT,    "=", l, c);
        if (ch == '<') return new Token(TokenType.RELATIONAL_OP, "<", l, c);
        if (ch == '>') return new Token(TokenType.RELATIONAL_OP, ">", l, c);
        // '!' isolado = erro léxico
        ErroCompilacao err = new ErroCompilacao(TipoErro.LEXICO,
            "operador '!' sem '=' seguinte", l, c, "!");
        err.marcarRecuperado();
        errors.add(err);
        return new Token(TokenType.ERROR, "!", l, c);
    }

    private Token readString(int l, int c) {
        StringBuilder sb = new StringBuilder();
        sb.append(advance());
        while (pos < source.length() && peek() != '"' && peek() != '\n') {
            if (peek() == '\\') sb.append(advance());
            sb.append(advance());
        }
        if (pos < source.length() && peek() == '"') {
            sb.append(advance()); return new Token(TokenType.STRING, sb.toString(), l, c);
        }
        ErroCompilacao err = new ErroCompilacao(TipoErro.LEXICO,
            "string não fechada", l, c, sb.toString());
        err.marcarRecuperado();
        errors.add(err);
        return new Token(TokenType.ERROR, sb.toString(), l, c);
    }

    private Token readLineComment(int l, int c) {
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && peek() != '\n') sb.append(advance());
        return new Token(TokenType.COMMENT, sb.toString(), l, c);
    }

    private Token readBlockComment(int l, int c) {
        StringBuilder sb = new StringBuilder();
        sb.append(advance()); sb.append(advance());
        while (pos < source.length()) {
            if (peek() == '*' && has(1) && source.charAt(pos+1) == '/') {
                sb.append(advance()); sb.append(advance()); break;
            }
            sb.append(advance());
        }
        return new Token(TokenType.COMMENT, sb.toString(), l, c);
    }

    private String readErrorLexeme() {
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && !Character.isWhitespace(peek())
               && "();,{}[]".indexOf(peek()) < 0 && !Character.isLetterOrDigit(peek()))
            sb.append(advance());
        return sb.isEmpty() ? String.valueOf(advance()) : sb.toString();
    }

    // =========================================================================
    // Navegação
    // =========================================================================
    private char peek()    { return source.charAt(pos); }
    private boolean has(int n) { return pos + n < source.length(); }
    private char advance() {
        char c = source.charAt(pos++);
        if (c == '\n') { line++; column = 1; } else { column++; }
        return c;
    }
    private void skipWhitespace() {
        while (pos < source.length() && Character.isWhitespace(peek())) advance();
    }

    // =========================================================================
    // Resultados
    // =========================================================================
    public List<Token>          getTokens()          { return Collections.unmodifiableList(tokens); }
    public List<ErroCompilacao> getErrors()          { return Collections.unmodifiableList(errors); }
    public SymbolTable          getSymbolTable()     { return symTable; }
    public String               getAbstractStream()  { return abstractStream.toString().trim(); }

    public List<ErroCompilacao> getErrorsByType(TipoErro tipo) {
        return errors.stream().filter(e -> e.getTipo() == tipo).toList();
    }

    public int countByType(TokenType type) {
        return (int) tokens.stream().filter(t -> t.getType() == type).count();
    }
}
