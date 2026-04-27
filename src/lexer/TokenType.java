package lexer;

/**
 * TipoToken - Define os tipos de tokens reconhecidos pelo analisador léxico.
 *
 * De acordo com o PDF (slide Análise Léxica):
 * "Tokens são sequências de caracteres tendo um significado específico.
 *  Ex.: Identificador, Inteiro, Relação."
 *
 * O analisador usa EXPRESSÕES REGULARES para definir quais lexemas formam cada token.
 */
public enum TokenType {

    // --- Palavras reservadas da linguagem ---
    KEYWORD("Palavra Reservada"),

    // --- Identificadores (Ex: X1, nome, variavel) ---
    // Regra léxica: letra seguida de zero ou mais letras/dígitos
    // Expressão Regular: [a-zA-Z_][a-zA-Z0-9_]*
    IDENTIFIER("Identificador"),

    // --- Literais Inteiros (Ex: 23, 100) ---
    // Expressão Regular: [0-9]+
    INTEGER("Inteiro"),

    // --- Literais de Ponto Flutuante (Ex: 3.14) ---
    // Expressão Regular: [0-9]+\.[0-9]+
    FLOAT("Real"),

    // --- Operadores Relacionais (Ex: >=, ==, !=) ---
    // Citado no PDF como exemplo de token: "Relação"
    RELATIONAL_OP("Operador Relacional"),

    // --- Operador de Atribuição ---
    ASSIGNMENT("Atribuição"),

    // --- Operadores Aritméticos (+, -, *, /) ---
    ARITHMETIC_OP("Operador Aritmético"),

    // --- Delimitadores (; , ( ) { } [ ]) ---
    DELIMITER("Delimitador"),

    // --- Literais String (Ex: "hello") ---
    STRING("String"),

    // --- Comentário ---
    COMMENT("Comentário"),

    // --- ERRO LÉXICO ---
    // Exemplo do PDF: "!epa não é um lexema válido em C"
    // Quando nenhuma regra casa, o token é marcado como ERRO
    ERROR("ERRO Léxico");

    private final String displayName;

    TokenType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
