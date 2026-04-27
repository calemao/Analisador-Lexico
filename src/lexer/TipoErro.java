package lexer;

/**
 * TipoErro — Tipos de erros detectados pelo compilador.
 *
 * PDF 3 — "Atendimento a Erros":
 *   "O compilador deve detectar erros e continuar analisando."
 *
 *   ┌─────────────┬────────────────────────────────────────────────────────┐
 *   │  Tipo       │  Descrição                                             │
 *   ├─────────────┼────────────────────────────────────────────────────────┤
 *   │  LÉXICO     │  Caractere inválido ou token inexistente.              │
 *   │             │  Ex: !epa, @#, símbolo desconhecido                   │
 *   ├─────────────┼────────────────────────────────────────────────────────┤
 *   │  SINTÁTICO  │  Estrutura errada da linguagem.                        │
 *   │             │  Ex: "if x +" — falta condição e bloco corretos        │
 *   ├─────────────┼────────────────────────────────────────────────────────┤
 *   │  SEMÂNTICO  │  Sintaxe correta, mas significado errado.              │
 *   │             │  Ex: somar vetor com procedimento                      │
 *   └─────────────┴────────────────────────────────────────────────────────┘
 *
 * PDF 3 — "Recuperação de Erros":
 *   "O compilador tenta se ressincronizar após erro para continuar
 *    análise e mostrar mais erros ao usuário."
 */
public enum TipoErro {

    /**
     * LÉXICO — detectado durante a Análise Léxica.
     * PDF 3: "Caractere inválido ou token inexistente."
     * Esta fase (Lexer.java) é a única que conseguimos detectar aqui.
     */
    LEXICO("Léxico", "Caractere inválido ou token inexistente."),

    /**
     * SINTÁTICO — detectado durante a Análise Sintática.
     * PDF 3: "Estrutura errada da linguagem. Ex: if x +"
     * Identificado por análise de padrões simples.
     */
    SINTATICO("Sintático", "Estrutura errada da linguagem (ex: if x +)."),

    /**
     * SEMÂNTICO — detectado durante a Análise Semântica.
     * PDF 3: "Sintaxe correta, mas significado errado.
     *         Ex: somar vetor com procedimento."
     * Identificado por incompatibilidade de tipos/uso.
     */
    SEMANTICO("Semântico", "Sintaxe correta, mas significado inválido.");

    private final String displayName;
    private final String descricao;

    TipoErro(String displayName, String descricao) {
        this.displayName = displayName;
        this.descricao   = descricao;
    }

    public String getDisplayName() { return displayName; }
    public String getDescricao()   { return descricao; }
}
