package lexer;

/**
 * Scanner — Fase 1 do processo de duas etapas descrito no PDF 2.
 *
 * PDF 2 (Scanner em duas etapas):
 *   "Alguns compiladores dividem em:
 *    1. Scanning  → Remove espaços, comentários, limpeza.
 *    2. Análise Léxica → Reconhecimento de tokens complexos."
 *
 * Responsabilidades do Scanner (esta classe):
 *   ✓ Copiar o arquivo texto (manter estrutura)
 *   ✓ Remover excesso de espaços
 *   ✓ Remover linhas vazias
 *   ✓ Remover comentários de linha (//)
 *   ✓ Remover comentários de bloco (/* ... *‌/)
 *
 * Saída: código-fonte "limpo", pronto para a Análise Léxica (Fase 2).
 *
 * PDF 2 exercícios propostos — todos implementados aqui:
 *   "Copiar arquivo texto, remover excesso de espaços,
 *    remover linhas vazias, remover comentários // e /* *‌/"
 */
public class Scanner {

    private final String source;

    // Relatório das operações realizadas
    private int removedLineComments   = 0;
    private int removedBlockComments  = 0;
    private int removedBlankLines     = 0;
    private int collapsedSpaces       = 0;

    public Scanner(String source) {
        this.source = source;
    }

    /**
     * scan() — executa todas as etapas de limpeza do código-fonte.
     *
     * Ordem das operações:
     *   1. Remove comentários de bloco (/* *‌/)  — antes dos de linha para não confundir
     *   2. Remove comentários de linha (//)
     *   3. Remove excesso de espaços por linha
     *   4. Remove linhas vazias
     *
     * @return código-fonte limpo, pronto para análise léxica
     */
    public String scan() {
        String result = source;
        result = removeBlockComments(result);
        result = removeLineComments(result);
        result = collapseSpaces(result);
        result = removeBlankLines(result);
        return result;
    }

    /**
     * Remove comentários de bloco: /* ... *‌/
     * PDF 2: "Remover comentários /* comentário *‌/"
     */
    private String removeBlockComments(String text) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            if (i + 1 < text.length() &&
                text.charAt(i) == '/' && text.charAt(i + 1) == '*') {
                // Encontrou início de comentário de bloco — avança até */
                i += 2;
                while (i < text.length()) {
                    if (i + 1 < text.length() &&
                        text.charAt(i) == '*' && text.charAt(i + 1) == '/') {
                        i += 2;
                        removedBlockComments++;
                        break;
                    }
                    // Preserva quebras de linha para manter contagem correta
                    if (text.charAt(i) == '\n') sb.append('\n');
                    i++;
                }
            } else {
                sb.append(text.charAt(i));
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * Remove comentários de linha: // até fim da linha.
     * PDF 2: "Remover comentários // comentário"
     */
    private String removeLineComments(String text) {
        StringBuilder sb = new StringBuilder();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            // Procura // fora de strings
            boolean inString = false;
            int commentPos = -1;
            for (int j = 0; j < line.length(); j++) {
                char c = line.charAt(j);
                if (c == '"') inString = !inString;
                if (!inString && j + 1 < line.length() &&
                    c == '/' && line.charAt(j + 1) == '/') {
                    commentPos = j;
                    break;
                }
            }
            if (commentPos >= 0) {
                sb.append(line, 0, commentPos);
                removedLineComments++;
            } else {
                sb.append(line);
            }
            if (i < lines.length - 1) sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Colapsa espaços excessivos (múltiplos espaços → um único espaço).
     * PDF 2: "Remover excesso de espaços"
     * Preserva indentação inicial de cada linha.
     */
    private String collapseSpaces(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            // Conta indentação
            int indent = 0;
            while (indent < line.length() && line.charAt(indent) == ' ') indent++;
            // Colapsa espaços no conteúdo
            String content = line.substring(indent);
            String collapsed = content.replaceAll("[ \\t]+", " ").trim();
            if (!collapsed.equals(content.trim())) collapsedSpaces++;
            String indentStr = " ".repeat(indent);
            sb.append(indentStr).append(collapsed);
            if (i < lines.length - 1) sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Remove linhas vazias ou que contêm apenas espaços.
     * PDF 2: "Remover linhas vazias"
     */
    private String removeBlankLines(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        boolean lastWasBlank = false;
        for (String line : lines) {
            boolean blank = line.trim().isEmpty();
            if (blank) {
                removedBlankLines++;
                // Permite no máximo UMA linha em branco consecutiva
                if (!lastWasBlank) sb.append('\n');
            } else {
                sb.append(line).append('\n');
            }
            lastWasBlank = blank;
        }
        return sb.toString().stripTrailing();
    }

    // --- Relatório da fase de scanning ---
    public int getRemovedLineComments()  { return removedLineComments; }
    public int getRemovedBlockComments() { return removedBlockComments; }
    public int getRemovedBlankLines()    { return removedBlankLines; }
    public int getCollapsedSpaces()      { return collapsedSpaces; }

    public String getReport() {
        return String.format(
            "Scanning concluído: %d comentários de linha, %d de bloco, " +
            "%d linhas vazias removidas, %d linhas com espaços colapsados.",
            removedLineComments, removedBlockComments,
            removedBlankLines, collapsedSpaces);
    }
}
