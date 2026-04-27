package lexer;

import java.util.*;

/**
 * TabelaDeSimbolos — Versão expandida baseada no PDF 3.
 *
 * PDF 3 — "Tabela de Símbolos":
 *   "Estrutura usada por várias fases do compilador."
 *   "Armazena informações dos identificadores."
 *
 *   Pode guardar:
 *     ✓ nome
 *     ✓ tipo
 *     ✓ endereço de memória
 *     ✓ escopo
 *     ✓ parâmetros
 *     ✓ tamanho
 *     ✓ subrotinas
 *     ✓ variáveis declaradas
 *
 * PDF 3 — "Estruturas usadas na Tabela de Símbolos":
 *   Para busca rápida: Lista linear, Árvore binária, Tabela Hash, Ponteiros.
 *   → Implementamos com LinkedHashMap (ordem de inserção + acesso O(1)).
 *
 * PDF 3 — Tabela de Símbolos é usada por VÁRIAS fases:
 *   - Léxica: insere identificadores ao reconhecê-los.
 *   - Sintática: verifica se identificadores foram declarados.
 *   - Semântica: verifica tipos e compatibilidade.
 */
public class SymbolTable {

    /**
     * Entrada expandida da Tabela de Símbolos.
     * Campos baseados no PDF 3.
     */
    public static class Entry {
        // ---- Campos do PDF 3 ----
        private final String       name;         // nome (lexema)
        private       TokenType    tokenType;    // tipo do token (ID, NUM...)
        private       String       dataType;     // tipo da variável (int, float, string...)
        private       String       scope;        // escopo (global, local, nome da função)
        private       String       memAddress;   // endereço de memória (atribuído p/ simulação)
        private       int          size;         // tamanho em bytes
        private       boolean      isSubroutine; // é subrotina/função?
        private       List<String> parameters;   // parâmetros (se for função)

        // ---- Controle de uso ----
        private final List<Integer> lines;        // linhas onde aparece
        private       int           occurrences;  // total de ocorrências
        private       boolean       declared;     // foi declarada explicitamente?

        public Entry(String name, TokenType tokenType, int firstLine) {
            this.name         = name;
            this.tokenType    = tokenType;
            this.dataType     = "?";
            this.scope        = "global";
            this.memAddress   = "--";
            this.size         = 0;
            this.isSubroutine = false;
            this.parameters   = new ArrayList<>();
            this.lines        = new ArrayList<>();
            this.lines.add(firstLine);
            this.occurrences  = 1;
            this.declared     = false;
        }

        public void addOccurrence(int line) {
            occurrences++;
            if (!lines.contains(line)) lines.add(line);
        }

        // Getters
        public String       getName()         { return name; }
        public TokenType    getTokenType()    { return tokenType; }
        public String       getDataType()     { return dataType; }
        public String       getScope()        { return scope; }
        public String       getMemAddress()   { return memAddress; }
        public int          getSize()         { return size; }
        public boolean      isSubroutine()    { return isSubroutine; }
        public List<String> getParameters()   { return parameters; }
        public List<Integer> getLines()       { return Collections.unmodifiableList(lines); }
        public int          getOccurrences()  { return occurrences; }
        public boolean      isDeclared()      { return declared; }

        // Setters (preenchidos durante análise semântica simulada)
        public void setDataType(String t)    { this.dataType = t; }
        public void setScope(String s)       { this.scope = s; }
        public void setMemAddress(String a)  { this.memAddress = a; }
        public void setSize(int s)           { this.size = s; }
        public void setSubroutine(boolean b) { this.isSubroutine = b; }
        public void setDeclared(boolean b)   { this.declared = b; }
        public void addParameter(String p)   { this.parameters.add(p); }

        public String getLinesString() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                sb.append(lines.get(i));
                if (i < lines.size() - 1) sb.append(", ");
            }
            return sb.toString();
        }

        /** Representação interna no formato do PDF 3. */
        public String toInternalForm() {
            return String.format("[id, %s, linha %s]", name, lines.get(0));
        }
    }

    // ---- Implementação: LinkedHashMap = ordem de inserção + acesso O(1) ----
    // PDF 3: "Para busca rápida: Lista linear, Árvore binária, Tabela Hash, Ponteiros."
    private final LinkedHashMap<String, Entry> table = new LinkedHashMap<>();

    // Contador de endereços simulado
    private int nextAddress = 1000;

    /**
     * Insere ou atualiza um identificador na tabela.
     * PDF 3: inserido durante a Análise Léxica.
     */
    public void insert(String name, TokenType type, int line) {
        if (table.containsKey(name)) {
            table.get(name).addOccurrence(line);
        } else {
            Entry e = new Entry(name, type, line);
            // Atribui endereço de memória simulado
            e.setMemAddress("0x" + Integer.toHexString(nextAddress).toUpperCase());
            nextAddress += 4;
            table.put(name, e);
        }
    }

    /**
     * Análise semântica simulada:
     * Detecta declarações de variáveis e atualiza tipo na tabela.
     * PDF 3: "A tabela é usada pela análise semântica para verificar tipos."
     *
     * Estratégia simples: se um token KEYWORD (tipo) aparece antes de um ID,
     * o ID recebe aquele tipo de dado.
     */
    public void applySemanticInfo(java.util.List<Token> tokens) {
        for (int i = 0; i < tokens.size() - 1; i++) {
            Token cur  = tokens.get(i);
            Token next = tokens.get(i + 1);

            // Padrão: keyword_de_tipo seguido de identificador
            if (cur.getType() == TokenType.KEYWORD && isDataTypeKeyword(cur.getLexeme())
                && next.getType() == TokenType.IDENTIFIER) {
                Entry e = table.get(next.getLexeme());
                if (e != null) {
                    e.setDataType(cur.getLexeme());
                    e.setDeclared(true);
                    e.setSize(sizeOf(cur.getLexeme()));
                }
            }

            // Padrão: identificador seguido de ( → subrotina
            if (cur.getType() == TokenType.IDENTIFIER && next.getLexeme().equals("(")) {
                Entry e = table.get(cur.getLexeme());
                if (e != null && e.isSubroutine()) continue;
                // Só marca como subrotina se houver pattern function/void antes
            }
        }
    }

    private boolean isDataTypeKeyword(String kw) {
        return switch (kw) {
            case "int","float","double","char","boolean","void","String","var" -> true;
            default -> false;
        };
    }

    private int sizeOf(String type) {
        return switch (type) {
            case "char"    -> 1;
            case "boolean" -> 1;
            case "int"     -> 4;
            case "float"   -> 4;
            case "double"  -> 8;
            case "String"  -> 8;
            default        -> 4;
        };
    }

    public boolean  contains(String name) { return table.containsKey(name); }
    public Entry    lookup(String name)   { return table.get(name); }
    public Collection<Entry> getEntries() { return Collections.unmodifiableCollection(table.values()); }
    public int      size()                { return table.size(); }
    public void     clear()               { table.clear(); nextAddress = 1000; }
}
