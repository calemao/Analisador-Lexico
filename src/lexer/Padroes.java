package lexer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Padroes — Define a relação Token / Lexema / Padrão.
 *
 * PDF 2 explica com clareza a distinção entre os três conceitos:
 *
 *   TOKEN   = Categoria de símbolo reconhecida.
 *             Exemplos: ID, NUM, IF, WHILE, OP_RELACIONAL
 *
 *   LEXEMA  = Texto real encontrado no código.
 *             Exemplo: "pi" é um lexema do token ID
 *
 *   PADRÃO  = Regra que define o token (Expressão Regular).
 *             Exemplo: letra(letra|digito)* define identificadores.
 *
 * Exemplo do PDF 2:
 *   montante := deposito + taxa * 60
 *   ↓ análise léxica
 *   id       :=  id      + id   * num
 *
 * Esta classe centraliza os padrões (expressões regulares descritivas)
 * de cada tipo de token da linguagem.
 */
public class Padroes {

    /**
     * Informações de um padrão de token.
     */
    public static class Padrao {
        public final String token;       // nome do token (ex: ID)
        public final String expressaoER; // expressão regular (descritiva)
        public final String exemplo;     // exemplo de lexema
        public final String descricao;   // descrição em português

        public Padrao(String token, String expressaoER, String exemplo, String descricao) {
            this.token       = token;
            this.expressaoER = expressaoER;
            this.exemplo     = exemplo;
            this.descricao   = descricao;
        }
    }

    // Mapa ordenado: TokenType → Padrao
    private static final Map<TokenType, Padrao> PADROES = new LinkedHashMap<>();

    static {
        // PDF 2: "letra(letra|digito)* define identificadores"
        PADROES.put(TokenType.IDENTIFIER,
            new Padrao("ID",
                "[a-zA-Z_][a-zA-Z0-9_]*",
                "montante, pi, x1",
                "Começa com letra ou '_', seguido de letras/dígitos"));

        PADROES.put(TokenType.KEYWORD,
            new Padrao("KW",
                "if | else | while | for | int | ...",
                "if, while, int",
                "Palavras reservadas da linguagem (lista fixa)"));

        // PDF 2: "num" — ex: montante := deposito + taxa * 60 → ... * num
        PADROES.put(TokenType.INTEGER,
            new Padrao("NUM_INT",
                "[0-9]+",
                "60, 23, 100",
                "Sequência de um ou mais dígitos decimais"));

        PADROES.put(TokenType.FLOAT,
            new Padrao("NUM_REAL",
                "[0-9]+\\.[0-9]+",
                "3.14, 2.71",
                "Dígitos, ponto decimal, mais dígitos"));

        PADROES.put(TokenType.RELATIONAL_OP,
            new Padrao("OP_REL",
                "== | != | < | > | <= | >=",
                ">=, ==, !=",
                "Operadores de comparação/relação"));

        PADROES.put(TokenType.ASSIGNMENT,
            new Padrao("ATRIB",
                ":= | =",
                ":=, =",
                "Operador de atribuição"));

        PADROES.put(TokenType.ARITHMETIC_OP,
            new Padrao("OP_ARIT",
                "[+\\-*/]",
                "+, -, *, /",
                "Operadores aritméticos básicos"));

        PADROES.put(TokenType.DELIMITER,
            new Padrao("DELIM",
                "[();,{}\\[\\]]",
                ";, (, )",
                "Delimitadores e pontuação"));

        PADROES.put(TokenType.STRING,
            new Padrao("STR",
                "\"[^\"]*\"",
                "\"hello\"",
                "Literal string entre aspas duplas"));

        PADROES.put(TokenType.COMMENT,
            new Padrao("COMENT",
                "//.*  |  /\\*[\\s\\S]*?\\*/",
                "// comentário",
                "Comentário de linha ou bloco (removido no scanning)"));

        PADROES.put(TokenType.ERROR,
            new Padrao("ERRO",
                "qualquer padrão inválido",
                "!epa, @#",
                "Sequência de caracteres não reconhecida → erro léxico"));
    }

    public static Padrao get(TokenType type) {
        return PADROES.get(type);
    }

    public static Map<TokenType, Padrao> getTodos() {
        return java.util.Collections.unmodifiableMap(PADROES);
    }
}
