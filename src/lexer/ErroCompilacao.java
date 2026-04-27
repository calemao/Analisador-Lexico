package lexer;

/**
 * ErroCompilacao — Representa um erro detectado pelo compilador.
 *
 * PDF 3 — "Atendimento a Erros":
 *   O compilador detecta erros e deve:
 *     1. Registrar o tipo, mensagem e posição do erro.
 *     2. Tentar se ressincronizar ("Recuperação de Erros").
 *     3. Continuar analisando para mostrar mais erros ao usuário.
 *
 * PDF 3 — "Recuperação de Erros":
 *   "O compilador tenta se ressincronizar após erro para continuar
 *    análise e mostrar mais erros ao usuário."
 */
public class ErroCompilacao {

    private final TipoErro tipo;
    private final String   mensagem;
    private final int      linha;
    private final int      coluna;
    private final String   contexto;       // trecho do código onde ocorreu
    private       boolean  recuperado;     // se o compilador conseguiu se ressincronizar

    public ErroCompilacao(TipoErro tipo, String mensagem, int linha, int coluna, String contexto) {
        this.tipo       = tipo;
        this.mensagem   = mensagem;
        this.linha      = linha;
        this.coluna     = coluna;
        this.contexto   = contexto;
        this.recuperado = false;
    }

    public void marcarRecuperado() { this.recuperado = true; }

    public TipoErro getTipo()      { return tipo; }
    public String   getMensagem()  { return mensagem; }
    public int      getLinha()     { return linha; }
    public int      getColuna()    { return coluna; }
    public String   getContexto()  { return contexto; }
    public boolean  isRecuperado() { return recuperado; }

    /**
     * Formato de exibição baseado no PDF 3.
     * Ex: [LÉXICO]  Linha 3, Col 5: lexema inválido '!epa'  → Recuperado: sim
     */
    @Override
    public String toString() {
        return String.format("[%s]  Linha %d, Col %d: %s%s",
            tipo.getDisplayName(),
            linha, coluna,
            mensagem,
            recuperado ? "  ✓ (recuperado)" : "  ✗ (fatal)");
    }
}
