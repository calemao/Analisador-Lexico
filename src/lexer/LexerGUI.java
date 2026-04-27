package lexer;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * LexerGUI — Interface gráfica completa.
 *
 * Incorpora os conceitos dos três PDFs:
 *
 * ① Scanner          — PDF 2: Fase 1, limpeza do código-fonte.
 * ② Tokens           — PDF 1+2: tabela de tokens com lexema, tipo, padrão.
 * ③ Rep. Interna     — PDF 3: [Classe, Valor, Posição] + Simples vs Argumento.
 * ④ Fluxo Abstrato   — PDF 2: montante := deposito + taxa * 60 → id := id + id * num.
 * ⑤ Tab. Símbolos    — PDF 2+3: nome, tipo, escopo, endereço, tamanho, linhas.
 * ⑥ Padrões (ER)     — PDF 2: Token/Lexema/Padrão.
 * ⑦ Erros            — PDF 3: Léxico, Sintático, Semântico + recuperação.
 * ⑧ Fases Compilador — PDF 1+3: diagrama das fases com status atual.
 */
public class LexerGUI extends JFrame {

    // ---- Paleta ----
    static final Color BG      = new Color(0x1E1E2E);
    static final Color SURFACE = new Color(0x181825);
    static final Color OVERLAY = new Color(0x313244);
    static final Color MUTED   = new Color(0x6C7086);
    static final Color TEXT    = new Color(0xCDD6F4);
    static final Color BLUE    = new Color(0x89B4FA);
    static final Color GREEN   = new Color(0xA6E3A1);
    static final Color RED     = new Color(0xF38BA8);
    static final Color YELLOW  = new Color(0xF9E2AF);
    static final Color PEACH   = new Color(0xFAB387);
    static final Color MAUVE   = new Color(0xCBA6F7);
    static final Color TEAL    = new Color(0x94E2D5);
    static final Color SKY     = new Color(0x89DCEB);
    static final Color PINK    = new Color(0xF5C2E7);
    static final Color ROSEWATER = new Color(0xF5E0DC);

    static final Map<TokenType, Color> TOKEN_COLORS = new EnumMap<>(TokenType.class);
    static {
        TOKEN_COLORS.put(TokenType.KEYWORD,        MAUVE);
        TOKEN_COLORS.put(TokenType.IDENTIFIER,     BLUE);
        TOKEN_COLORS.put(TokenType.INTEGER,        PEACH);
        TOKEN_COLORS.put(TokenType.FLOAT,          PEACH);
        TOKEN_COLORS.put(TokenType.RELATIONAL_OP,  GREEN);
        TOKEN_COLORS.put(TokenType.ASSIGNMENT,     TEAL);
        TOKEN_COLORS.put(TokenType.ARITHMETIC_OP,  RED);
        TOKEN_COLORS.put(TokenType.DELIMITER,      MUTED);
        TOKEN_COLORS.put(TokenType.STRING,         YELLOW);
        TOKEN_COLORS.put(TokenType.COMMENT,        new Color(0x45475A));
        TOKEN_COLORS.put(TokenType.ERROR,          new Color(0xFF5555));
    }

    // ---- Componentes principais ----
    private JTextPane sourceEditor;
    private JTextArea scannedArea;
    private JTable tokenTable, symbolTable, patternTable, internalTable, errorTable;
    private DefaultTableModel tokenModel, symbolModel, patternModel, internalModel, errorModel;
    private JTextArea abstractArea, origArea;
    private JLabel statusLabel, scanReportLabel;
    private JPanel statsPanel, phasesPanel;
    private JTabbedPane tabs;

    public LexerGUI() {
        super("Analisador Léxico — Compiladores · SENAI-Fatesg 5º Período");
        initUI();
        loadExamplePDF3();
    }

    // =========================================================================
    // UI principal
    // =========================================================================
    private void initUI() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1380, 860);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(buildHeader(),    BorderLayout.NORTH);
        add(buildContent(),   BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        getRootPane().registerKeyboardAction(e -> runAnalysis(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(SURFACE);
        h.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("⚙  ANALISADOR LÉXICO  —  Compiladores");
        title.setFont(new Font("Monospaced", Font.BOLD, 17));
        title.setForeground(MAUVE);

        JLabel sub = new JLabel("   PDF 1+2+3  ·  Token/Lexema/Padrão  ·  [Classe,Valor,Posição]  ·  Tabela de Símbolos  ·  3 Tipos de Erro");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 10));
        sub.setForeground(MUTED);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(title); left.add(sub);

        JButton btnRun  = mkBtn("▶  Analisar",    GREEN,  SURFACE);
        JButton btnClr  = mkBtn("✕  Limpar",      RED,    SURFACE);
        JButton btnExC  = mkBtn("⚡  Exemplo C",   SKY,    SURFACE);
        JButton btnEx2  = mkBtn("📘  Exemplo PDF2",YELLOW, SURFACE);
        JButton btnEx3  = mkBtn("📗  Exemplo PDF3",TEAL,   SURFACE);

        btnRun.addActionListener(e -> runAnalysis());
        btnClr.addActionListener(e -> clearAll());
        btnExC.addActionListener(e -> loadExampleC());
        btnEx2.addActionListener(e -> loadExamplePDF2());
        btnEx3.addActionListener(e -> loadExamplePDF3());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        right.setOpaque(false);
        right.add(btnEx3); right.add(btnEx2); right.add(btnExC);
        right.add(btnClr); right.add(btnRun);

        h.add(left, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JSplitPane buildContent() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildEditor(), buildTabs());
        split.setDividerLocation(430);
        split.setDividerSize(4);
        split.setBorder(null);
        split.setBackground(BG);
        return split;
    }

    // ---- Editor de código-fonte ----
    private JPanel buildEditor() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);
        p.add(secLabel("📄  PROGRAMA FONTE  (Ctrl+Enter = Analisar)"), BorderLayout.NORTH);

        sourceEditor = new JTextPane();
        sourceEditor.setBackground(SURFACE);
        sourceEditor.setForeground(TEXT);
        sourceEditor.setCaretColor(MAUVE);
        sourceEditor.setFont(new Font("Monospaced", Font.PLAIN, 14));
        sourceEditor.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane sc = new JScrollPane(sourceEditor);
        sc.setRowHeaderView(new LineNumbers(sourceEditor));
        sc.setBorder(new LineBorder(OVERLAY, 1));
        sc.getViewport().setBackground(SURFACE);
        p.add(sc, BorderLayout.CENTER);

        scanReportLabel = new JLabel("  Aguardando análise...");
        scanReportLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        scanReportLabel.setForeground(MUTED);
        scanReportLabel.setBackground(SURFACE);
        scanReportLabel.setOpaque(true);
        scanReportLabel.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, OVERLAY), new EmptyBorder(3, 8, 3, 8)));
        p.add(scanReportLabel, BorderLayout.SOUTH);
        return p;
    }

    // ---- Painel de abas de saída ----
    private JPanel buildTabs() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);

        tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setBackground(SURFACE);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 11));

        tabs.addTab("① Scanner",        buildScannerTab());
        tabs.addTab("② Tokens",         buildTokensTab());
        tabs.addTab("③ Rep. Interna",   buildInternalTab());
        tabs.addTab("④ Fluxo Abstrato", buildAbstractTab());
        tabs.addTab("⑤ Tab. Símbolos",  buildSymbolTab());
        tabs.addTab("⑥ Padrões (ER)",   buildPatternsTab());
        tabs.addTab("⑦ Erros",          buildErrorsTab());
        tabs.addTab("⑧ Fases",          buildPhasesTab());

        p.add(tabs, BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ① Scanner ----
    private JPanel buildScannerTab() {
        JPanel p = panel();
        p.add(infoLabel("FASE 1 — Scanner",
            "PDF 2+3: Remove espaços, comentários, linhas vazias. Saída usada pela análise léxica."), BorderLayout.NORTH);
        scannedArea = textArea(new Color(0xA6ADC8));
        scannedArea.setText("(execute a análise)");
        p.add(scroll(scannedArea), BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ② Tokens ----
    private JPanel buildTokensTab() {
        JPanel p = panel();
        p.add(infoLabel("FASE 2 — Análise Léxica",
            "PDF 1+2: Sequência de tokens. Lexema = texto real. Token = categoria."), BorderLayout.NORTH);
        String[] cols = {"#", "Lexema", "Token (Tipo)", "Padrão (ER)", "Simples?", "L", "C"};
        tokenModel = model(cols);
        tokenTable = table(tokenModel, new int[]{28, 140, 130, 160, 65, 35, 35});
        tokenTable.setDefaultRenderer(Object.class, (t,v,s,f,r,c) -> {
            JLabel lbl = (JLabel) new DefaultTableCellRenderer()
                .getTableCellRendererComponent(t,v,s,f,r,c);
            if (!s) {
                lbl.setBackground(SURFACE);
                String tp = (String) t.getValueAt(r, 2);
                lbl.setForeground(colorForName(tp));
            }
            lbl.setBorder(new EmptyBorder(0,5,0,5));
            lbl.setHorizontalAlignment(c == 0 || c >= 5 ? SwingConstants.CENTER : SwingConstants.LEFT);
            return lbl;
        });
        p.add(scroll(tokenTable), BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ③ Representação Interna (PDF 3) ----
    private JPanel buildInternalTab() {
        JPanel p = panel();
        p.add(infoLabel("Representação Interna de Tokens",
            "PDF 3: Cada token tem 3 campos: Classe (tipo), Valor (conteúdo), Posição (linha:col)."), BorderLayout.NORTH);

        // Tabela com as 3 colunas + categoria (simples/argumento)
        String[] cols = {"Forma PDF3", "Classe", "Valor", "Posição", "Categoria"};
        internalModel = model(cols);
        internalTable = table(internalModel, new int[]{200, 130, 130, 80, 120});
        internalTable.setDefaultRenderer(Object.class, (t,v,s,f,r,c) -> {
            JLabel lbl = (JLabel) new DefaultTableCellRenderer()
                .getTableCellRendererComponent(t,v,s,f,r,c);
            if (!s) {
                lbl.setBackground(SURFACE);
                lbl.setForeground(switch(c) {
                    case 0 -> YELLOW;
                    case 1 -> MAUVE;
                    case 2 -> BLUE;
                    case 3 -> TEAL;
                    case 4 -> {
                        String cat = (String) t.getValueAt(r, 4);
                        yield "Simples".equals(cat) ? GREEN : PEACH;
                    }
                    default -> TEXT;
                });
            }
            lbl.setBorder(new EmptyBorder(0,5,0,5));
            return lbl;
        });

        // Legenda PDF 3
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 4));
        legend.setBackground(new Color(0x181825));
        legend.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,OVERLAY), new EmptyBorder(4,8,4,8)));
        legend.add(badge("Token Simples",      GREEN,  "não precisa de valor adicional (if, while, +, ;)"));
        legend.add(badge("Token c/ Argumento", PEACH,  "precisa armazenar valor (id, num, str)"));

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);
        main.add(scroll(internalTable), BorderLayout.CENTER);
        main.add(legend, BorderLayout.SOUTH);
        p.add(main, BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ④ Fluxo Abstrato ----
    private JPanel buildAbstractTab() {
        JPanel p = panel();
        p.add(infoLabel("Fluxo Abstrato de Tokens",
            "PDF 2: \"montante := deposito + taxa * 60  →  id := id + id * num\""), BorderLayout.NORTH);

        origArea = new JTextArea("(aguardando análise)");
        origArea.setBackground(new Color(0x1E1E2E));
        origArea.setForeground(new Color(0xA6ADC8));
        origArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        origArea.setEditable(false);
        origArea.setBorder(new EmptyBorder(8,8,8,8));
        origArea.setLineWrap(true);

        abstractArea = new JTextArea("(aguardando análise)");
        abstractArea.setBackground(SURFACE);
        abstractArea.setForeground(YELLOW);
        abstractArea.setFont(new Font("Monospaced", Font.BOLD, 13));
        abstractArea.setEditable(false);
        abstractArea.setBorder(new EmptyBorder(8,8,8,8));
        abstractArea.setLineWrap(true);

        JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
            titledScroll(origArea, "Lexemas reais (código concreto)", TEXT),
            titledScroll(abstractArea, "Fluxo Abstrato — nomes dos tokens", YELLOW));
        sp.setDividerLocation(180);
        sp.setDividerSize(4);
        sp.setBorder(null);
        sp.setBackground(BG);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ⑤ Tabela de Símbolos ----
    private JPanel buildSymbolTab() {
        JPanel p = panel();
        p.add(infoLabel("Tabela de Símbolos",
            "PDF 3: nome, tipo, endereço de memória, escopo, tamanho, ocorrências, declarado?"), BorderLayout.NORTH);
        String[] cols = {"#","Nome","Token","Tipo Dado","Escopo","End. Memória","Tamanho","Linhas","Ocorr.","Decl?"};
        symbolModel = model(cols);
        symbolTable = table(symbolModel, new int[]{28,130,80,80,80,90,60,80,55,50});
        symbolTable.setDefaultRenderer(Object.class, (t,v,s,f,r,c) -> {
            JLabel lbl = (JLabel) new DefaultTableCellRenderer()
                .getTableCellRendererComponent(t,v,s,f,r,c);
            if (!s) {
                lbl.setBackground(SURFACE);
                lbl.setForeground(switch(c) {
                    case 1 -> BLUE;
                    case 3 -> PEACH;
                    case 4 -> TEAL;
                    case 5 -> new Color(0x6C7086);
                    case 9 -> {
                        String val = String.valueOf(t.getValueAt(r, 9));
                        yield "sim".equals(val) ? GREEN : RED;
                    }
                    default -> TEXT;
                });
            }
            lbl.setBorder(new EmptyBorder(0,5,0,5));
            lbl.setHorizontalAlignment(c == 0 || c >= 7 ? SwingConstants.CENTER : SwingConstants.LEFT);
            return lbl;
        });

        // Nota PDF 3
        JLabel note = new JLabel(
            "  📌  PDF 3: \"A tabela de símbolos é usada por várias fases: Léxica, Sintática e Semântica.\"  " +
            "  Estrutura implementada: LinkedHashMap (acesso O(1), similar à Tabela Hash do PDF 3).");
        note.setFont(new Font("SansSerif", Font.ITALIC, 10));
        note.setForeground(MUTED);
        note.setBackground(SURFACE);
        note.setOpaque(true);
        note.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,OVERLAY), new EmptyBorder(4,8,4,8)));

        p.add(scroll(symbolTable), BorderLayout.CENTER);
        p.add(note, BorderLayout.SOUTH);
        return p;
    }

    // ---- Aba ⑥ Padrões ----
    private JPanel buildPatternsTab() {
        JPanel p = panel();
        p.add(infoLabel("Token / Lexema / Padrão",
            "PDF 2+3: Token = categoria. Lexema = texto real. Padrão = expressão regular."), BorderLayout.NORTH);
        String[] cols = {"Token","Padrão (Expressão Regular)","Exemplo de Lexema","Descrição"};
        patternModel = model(cols);
        patternTable = table(patternModel, new int[]{80,200,130,280});
        patternTable.setDefaultRenderer(Object.class, (t,v,s,f,r,c) -> {
            JLabel lbl = (JLabel) new DefaultTableCellRenderer()
                .getTableCellRendererComponent(t,v,s,f,r,c);
            if (!s) {
                lbl.setBackground(SURFACE);
                lbl.setForeground(switch(c) {
                    case 0 -> MAUVE; case 1 -> GREEN;
                    case 2 -> YELLOW; default -> TEXT;
                });
            }
            lbl.setBorder(new EmptyBorder(0,5,0,5));
            return lbl;
        });
        for (Map.Entry<TokenType, Padroes.Padrao> e : Padroes.getTodos().entrySet()) {
            Padroes.Padrao pad = e.getValue();
            patternModel.addRow(new Object[]{pad.token, pad.expressaoER, pad.exemplo, pad.descricao});
        }
        p.add(scroll(patternTable), BorderLayout.CENTER);
        return p;
    }

    // ---- Aba ⑦ Erros ----
    private JPanel buildErrorsTab() {
        JPanel p = panel();
        p.add(infoLabel("Erros do Compilador",
            "PDF 3: Léxico (char inválido) | Sintático (estrutura errada) | Semântico (significado errado)"), BorderLayout.NORTH);

        String[] cols = {"#","Tipo","Linha","Col","Mensagem","Contexto","Recuperado?"};
        errorModel = model(cols);
        errorTable = table(errorModel, new int[]{28,80,40,40,250,100,80});
        errorTable.setDefaultRenderer(Object.class, (t,v,s,f,r,c) -> {
            JLabel lbl = (JLabel) new DefaultTableCellRenderer()
                .getTableCellRendererComponent(t,v,s,f,r,c);
            if (!s) {
                lbl.setBackground(SURFACE);
                String tipo = (String) t.getValueAt(r, 1);
                Color base = switch(tipo) {
                    case "Léxico"    -> RED;
                    case "Sintático" -> YELLOW;
                    case "Semântico" -> PEACH;
                    default -> TEXT;
                };
                lbl.setForeground(c == 1 ? base : c == 6 ?
                    ("sim ✓".equals(String.valueOf(t.getValueAt(r,6))) ? GREEN : RED) : TEXT);
            }
            lbl.setBorder(new EmptyBorder(0,5,0,5));
            lbl.setHorizontalAlignment(c == 0 || c == 2 || c == 3 ? SwingConstants.CENTER : SwingConstants.LEFT);
            return lbl;
        });

        // Legenda dos tipos de erro (PDF 3)
        JPanel legend = new JPanel(new GridLayout(3, 1, 0, 0));
        legend.setBackground(SURFACE);
        legend.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,OVERLAY), new EmptyBorder(6,10,6,10)));

        addErrorLegend(legend, "LÉXICO",    RED,    "Caractere inválido ou token inexistente.  Ex: !epa, @#$");
        addErrorLegend(legend, "SINTÁTICO", YELLOW, "Estrutura errada da linguagem.  Ex: if x +  (sem parênteses e sem bloco)");
        addErrorLegend(legend, "SEMÂNTICO", PEACH,  "Sintaxe correta, mas significado inválido.  Ex: somar vetor com procedimento.");

        p.add(scroll(errorTable), BorderLayout.CENTER);
        p.add(legend, BorderLayout.SOUTH);
        return p;
    }

    // ---- Aba ⑧ Fases do Compilador ----
    private JPanel buildPhasesTab() {
        JPanel p = panel();
        p.add(infoLabel("Fases do Compilador",
            "PDF 1+3: Análise (Léxica → Sintática → Semântica) + Síntese (Intermediário → Otimização → Objeto)"), BorderLayout.NORTH);

        phasesPanel = new JPanel();
        phasesPanel.setBackground(SURFACE);
        phasesPanel.setLayout(new BoxLayout(phasesPanel, BoxLayout.Y_AXIS));
        phasesPanel.setBorder(new EmptyBorder(20, 30, 20, 30));

        // Será populado após análise
        buildPhaseDiagram(null);

        JScrollPane sc = new JScrollPane(phasesPanel);
        sc.setBorder(new LineBorder(OVERLAY, 1));
        sc.getViewport().setBackground(SURFACE);
        p.add(sc, BorderLayout.CENTER);
        return p;
    }

    /** Constrói o diagrama de fases com status atual. */
    private void buildPhaseDiagram(Lexer lexer) {
        phasesPanel.removeAll();

        boolean ran = (lexer != null);
        int tokCount  = ran ? lexer.getTokens().size() : 0;
        int symCount  = ran ? lexer.getSymbolTable().size() : 0;
        int errLex    = ran ? lexer.getErrorsByType(TipoErro.LEXICO).size() : 0;
        int errSin    = ran ? lexer.getErrorsByType(TipoErro.SINTATICO).size() : 0;
        int errSem    = ran ? lexer.getErrorsByType(TipoErro.SEMANTICO).size() : 0;

        String[][] phases = {
            // {emoji, nome, tipo, detalhe}
            {"📝", "Programa Fonte",          "ENTRADA",  ran ? "código-fonte recebido" : "aguardando"},
            {"①",  "Análise Léxica",          "ANALISE",  ran ? tokCount + " tokens  |  " + symCount + " símbolos  |  " + errLex + " erro(s) léxico(s)" : "—"},
            {"②",  "Análise Sintática",        "ANALISE",  ran ? errSin + " aviso(s) sintático(s) detectado(s)" : "—"},
            {"③",  "Análise Semântica",        "ANALISE",  ran ? errSem + " aviso(s) semântico(s) detectado(s)" : "—"},
            {"④",  "Geração Código Interm.",   "SINTESE",  "não implementada neste protótipo"},
            {"⑤",  "Otimização de Código",     "SINTESE",  "não implementada neste protótipo"},
            {"⑥",  "Geração Código Objeto",    "SINTESE",  "não implementada neste protótipo"},
            {"🎯", "Programa Alvo",            "SAIDA",    ran ? "resultado das fases anteriores" : "aguardando"},
        };

        for (int i = 0; i < phases.length; i++) {
            String[] ph = phases[i];
            phasesPanel.add(buildPhaseRow(ph[0], ph[1], ph[2], ph[3], ran, i));
            if (i < phases.length - 1) phasesPanel.add(buildArrow());
        }

        phasesPanel.revalidate();
        phasesPanel.repaint();
    }

    private JPanel buildPhaseRow(String emoji, String name, String tipo, String detail, boolean ran, int idx) {
        Color c = switch(tipo) {
            case "ANALISE" -> BLUE;
            case "SINTESE" -> MAUVE;
            case "ENTRADA" -> TEAL;
            case "SAIDA"   -> GREEN;
            default        -> MUTED;
        };

        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setBackground(new Color(0x313244));
        row.setBorder(new CompoundBorder(
            new LineBorder(c.darker(), 1),
            new EmptyBorder(10, 16, 10, 16)));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JLabel iconLbl = new JLabel(emoji + "  " + name);
        iconLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        iconLbl.setForeground(c);

        JLabel typeLbl = new JLabel("[" + tipo + "]");
        typeLbl.setFont(new Font("Monospaced", Font.PLAIN, 11));
        typeLbl.setForeground(MUTED);

        JLabel detLbl = new JLabel(detail);
        detLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        boolean active = ran && idx <= 3;
        detLbl.setForeground(active ? TEXT : MUTED);

        JPanel right = new JPanel(new GridLayout(2, 1, 0, 0));
        right.setOpaque(false);
        right.add(typeLbl);
        right.add(detLbl);

        row.add(iconLbl, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);

        JLabel statusDot = new JLabel(ran && idx <= 3 ? "  ●  " : "  ○  ");
        statusDot.setForeground(ran && idx <= 3 ? GREEN : MUTED);
        statusDot.setFont(new Font("Monospaced", Font.BOLD, 16));
        row.add(statusDot, BorderLayout.CENTER);
        return row;
    }

    private Component buildArrow() {
        JLabel a = new JLabel("        ▼", SwingConstants.LEFT);
        a.setForeground(OVERLAY);
        a.setFont(new Font("Monospaced", Font.PLAIN, 13));
        a.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return a;
    }

    // =========================================================================
    // Lógica de análise
    // =========================================================================
    private void runAnalysis() {
        String src = sourceEditor.getText();
        if (src.trim().isEmpty()) { statusLabel.setText("⚠ Código-fonte vazio."); return; }

        // ---- Fase 1: Scanner ----
        Scanner scanner = new Scanner(src);
        String cleaned = scanner.scan();
        scannedArea.setText(cleaned);
        scanReportLabel.setText("  Fase 1 (Scanner): " + scanner.getReport());
        scanReportLabel.setForeground(GREEN);

        // ---- Fase 2: Análise Léxica ----
        Lexer lexer = new Lexer(cleaned);
        List<Token> tokens = lexer.tokenize();

        // ② Tabela de tokens
        tokenModel.setRowCount(0);
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            Padroes.Padrao pad = Padroes.get(t.getType());
            tokenModel.addRow(new Object[]{
                i+1, t.getLexeme(), t.getType().getDisplayName(),
                pad != null ? pad.expressaoER : "—",
                t.isSimple() ? "simples" : "c/ argum.",
                t.getLine(), t.getColumn()
            });
        }

        // ③ Representação Interna (PDF 3)
        internalModel.setRowCount(0);
        for (Token t : tokens) {
            if (t.getType() == TokenType.COMMENT) continue;
            Padroes.Padrao pad = Padroes.get(t.getType());
            String tokenName = pad != null ? pad.token : t.getType().getDisplayName();
            String valor = t.isSimple() ? "—" : t.getLexeme();
            String pos   = "L" + t.getLine() + ":C" + t.getColumn();
            internalModel.addRow(new Object[]{
                t.toPDF3Form(),
                tokenName, valor, pos,
                t.isSimple() ? "Simples" : "Com Argumento"
            });
        }

        // ④ Fluxo Abstrato
        origArea.setText(buildConcreteStream(tokens));
        abstractArea.setText(lexer.getAbstractStream());

        // ⑤ Tabela de Símbolos
        symbolModel.setRowCount(0);
        int idx = 1;
        for (SymbolTable.Entry e : lexer.getSymbolTable().getEntries()) {
            symbolModel.addRow(new Object[]{
                idx++, e.getName(), e.getTokenType().getDisplayName(),
                e.getDataType(), e.getScope(), e.getMemAddress(),
                e.getSize() > 0 ? e.getSize() + "B" : "?",
                e.getLinesString(), e.getOccurrences(),
                e.isDeclared() ? "sim" : "não"
            });
        }

        // ⑦ Erros (todos os tipos)
        errorModel.setRowCount(0);
        List<ErroCompilacao> erros = lexer.getErrors();
        for (int i = 0; i < erros.size(); i++) {
            ErroCompilacao e = erros.get(i);
            errorModel.addRow(new Object[]{
                i+1, e.getTipo().getDisplayName(),
                e.getLinha(), e.getColuna(),
                e.getMensagem(), e.getContexto(),
                e.isRecuperado() ? "sim ✓" : "não ✗"
            });
        }
        if (!erros.isEmpty()) tabs.setSelectedIndex(6); // abre aba de erros

        // ⑧ Diagrama de fases
        buildPhaseDiagram(lexer);

        // Status
        long lex = erros.stream().filter(e -> e.getTipo()==TipoErro.LEXICO).count();
        long sin = erros.stream().filter(e -> e.getTipo()==TipoErro.SINTATICO).count();
        long sem = erros.stream().filter(e -> e.getTipo()==TipoErro.SEMANTICO).count();
        statusLabel.setText(String.format(
            "✓  %d tokens  |  %d símbolos  |  Erros: %d léxico(s)  %d sintático(s)  %d semântico(s)",
            tokens.size(), lexer.getSymbolTable().size(), lex, sin, sem));
    }

    private String buildConcreteStream(List<Token> tokens) {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokens)
            if (t.getType() != TokenType.COMMENT) sb.append(t.getLexeme()).append(" ");
        return sb.toString().trim();
    }

    // =========================================================================
    // Exemplos
    // =========================================================================
    private void loadExampleC() {
        sourceEditor.setText(
            "// Exemplo C — Análise Léxica\n" +
            "int main() {\n" +
            "    int x1 = 10;\n" +
            "    float pi = 3.14;\n" +
            "    if (x1 >= 5) {\n" +
            "        x1 = x1 + 1;\n" +
            "    } else {\n" +
            "        x1 = x1 - 1;\n" +
            "    }\n" +
            "    boolean ok = (x1 != 0);\n" +
            "    String msg = \"hello world\";\n" +
            "    !epa\n" +  // erro léxico intencional
            "    return 0;\n" +
            "}\n");
        statusLabel.setText("Exemplo C carregado. Ctrl+Enter para analisar.");
    }

    private void loadExamplePDF2() {
        sourceEditor.setText(
            "// Exemplo clássico do PDF 2\n" +
            "// Fluxo esperado: id := id + id * num\n" +
            "montante := deposito + taxa * 60\n" +
            "saldo := montante - taxa\n" +
            "if (montante >= 1000) then\n" +
            "    saldo := saldo + montante * 0.05\n" +
            "end\n");
        tabs.setSelectedIndex(3);
        statusLabel.setText("Exemplo PDF2 carregado. Ctrl+Enter para analisar.");
    }

    /**
     * Exemplo do PDF 3: demonstra [Classe, Valor, Posição],
     * token simples vs com argumento, tabela de símbolos expandida
     * e os três tipos de erro.
     */
    private void loadExamplePDF3() {
        sourceEditor.setText(
            "// Exemplo PDF 3 — Rep. Interna + Tipos de Erro\n" +
            "// PDF 3: [id, x, linha 3]  [num, 10, linha 5]\n" +
            "\n" +
            "int contador = 0;\n" +
            "float media = 0.0;\n" +
            "String nome = \"Pedro\";\n" +
            "\n" +
            "// Tokens simples (nao guardam valor): if, while, +, ;, (\n" +
            "// Tokens com argumento: id=contador, num=10, str=\"Pedro\"\n" +
            "while (contador < 10) {\n" +
            "    contador = contador + 1;\n" +
            "    media = media + contador;\n" +
            "}\n" +
            "media = media / 10;\n" +
            "\n" +
            "// --- ERROS para demonstrar os 3 tipos do PDF 3 ---\n" +
            "\n" +
            "// Erro LEXICO: caractere invalido\n" +
            "@invalido\n" +
            "\n" +
            "// Erro SINTATICO: operador sem operando direito\n" +
            "if (contador +\n" +
            "\n" +
            "// Identificadores entram na Tabela de Simbolos:\n" +
            "// contador, media, nome\n");
        tabs.setSelectedIndex(2); // abre Rep. Interna
        statusLabel.setText("Exemplo PDF 3 carregado. Ctrl+Enter para analisar.");
    }

    // =========================================================================
    // Utilitários de UI
    // =========================================================================
    private void clearAll() {
        sourceEditor.setText("");
        scannedArea.setText("(execute a análise)");
        tokenModel.setRowCount(0);
        internalModel.setRowCount(0);
        symbolModel.setRowCount(0);
        errorModel.setRowCount(0);
        if (origArea != null) origArea.setText("(aguardando)");
        if (abstractArea != null) abstractArea.setText("(aguardando)");
        buildPhaseDiagram(null);
        scanReportLabel.setText("  Aguardando análise...");
        scanReportLabel.setForeground(MUTED);
        statusLabel.setText("Pronto.");
    }

    private JPanel panel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);
        return p;
    }

    private JLabel secLabel(String t) {
        JLabel l = new JLabel("  " + t);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(BLUE);
        l.setBackground(SURFACE);
        l.setOpaque(true);
        l.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,OVERLAY), new EmptyBorder(5,8,5,8)));
        return l;
    }

    private JLabel infoLabel(String bold, String normal) {
        JLabel l = new JLabel(
            "<html><b style='color:#89B4FA'>" + bold + "</b>" +
            "<span style='color:#6C7086'>  " + normal + "</span></html>");
        l.setBackground(SURFACE);
        l.setOpaque(true);
        l.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,OVERLAY), new EmptyBorder(5,10,5,10)));
        return l;
    }

    private JButton mkBtn(String text, Color fg, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setForeground(bg); b.setBackground(fg);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(6,12,6,12));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(fg.brighter()); }
            public void mouseExited(MouseEvent  e) { b.setBackground(fg); }
        });
        return b;
    }

    private DefaultTableModel model(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JTable table(DefaultTableModel m, int[] widths) {
        JTable t = new JTable(m);
        t.setBackground(SURFACE); t.setForeground(TEXT);
        t.setGridColor(OVERLAY);
        t.setFont(new Font("Monospaced", Font.PLAIN, 13));
        t.setRowHeight(24);
        t.setSelectionBackground(OVERLAY); t.setSelectionForeground(TEXT);
        t.getTableHeader().setBackground(SURFACE);
        t.getTableHeader().setForeground(BLUE);
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        for (int i = 0; i < widths.length && i < m.getColumnCount(); i++)
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        return t;
    }

    private JScrollPane scroll(JComponent c) {
        JScrollPane sc = new JScrollPane(c);
        sc.setBorder(new LineBorder(OVERLAY, 1));
        sc.getViewport().setBackground(SURFACE);
        return sc;
    }

    private JScrollPane scroll(JTable t) {
        return scroll((JComponent) t);
    }

    private JPanel titledScroll(JTextArea area, String title, Color titleColor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);
        JLabel l = new JLabel("  " + title);
        l.setForeground(titleColor); l.setBackground(SURFACE); l.setOpaque(true);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,OVERLAY), new EmptyBorder(4,6,4,6)));
        JScrollPane sc = new JScrollPane(area);
        sc.setBorder(new LineBorder(OVERLAY, 1));
        sc.getViewport().setBackground(SURFACE);
        p.add(l, BorderLayout.NORTH);
        p.add(sc, BorderLayout.CENTER);
        return p;
    }

    private JTextArea textArea(Color fg) {
        JTextArea a = new JTextArea();
        a.setBackground(SURFACE); a.setForeground(fg);
        a.setFont(new Font("Monospaced", Font.PLAIN, 13));
        a.setEditable(false);
        a.setBorder(new EmptyBorder(8,10,8,10));
        return a;
    }

    private JPanel badge(String label, Color color, String tooltip) {
        JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        b.setBackground(OVERLAY);
        b.setBorder(new CompoundBorder(new LineBorder(color.darker(), 1), new EmptyBorder(3,8,3,8)));
        b.setToolTipText(tooltip);
        JLabel l = new JLabel("● " + label);
        l.setForeground(color);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.add(l);
        return b;
    }

    private void addErrorLegend(JPanel p, String tipo, Color color, String desc) {
        JLabel l = new JLabel(
            "<html>  <b style='color:" + colorHex(color) + "'>[" + tipo + "]</b>" +
            "<span style='color:#6C7086'>  " + desc + "</span></html>");
        l.setFont(new Font("SansSerif", Font.PLAIN, 11));
        l.setBackground(SURFACE);
        l.setOpaque(true);
        l.setBorder(new EmptyBorder(2, 0, 2, 0));
        p.add(l);
    }

    private String colorHex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    private Color colorForName(String name) {
        for (Map.Entry<TokenType, Color> e : TOKEN_COLORS.entrySet())
            if (e.getKey().getDisplayName().equals(name)) return e.getValue();
        return TEXT;
    }

    // ---- Status bar ----
    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(SURFACE);
        bar.setBorder(new EmptyBorder(3,12,3,12));
        statusLabel = new JLabel("Pronto. Ctrl+Enter para analisar.");
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        JLabel hint = new JLabel("SENAI-Fatesg  ·  Compiladores  ·  5º Período");
        hint.setForeground(new Color(0x45475A));
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(hint, BorderLayout.EAST);
        return bar;
    }

    // =========================================================================
    // Números de linha
    // =========================================================================
    private static class LineNumbers extends JPanel {
        private final JTextPane ed;
        LineNumbers(JTextPane e) {
            this.ed = e;
            setBackground(new Color(0x313244));
            setForeground(new Color(0x585B70));
            setFont(new Font("Monospaced", Font.PLAIN, 14));
            setBorder(new EmptyBorder(0,6,0,6));
            setPreferredSize(new Dimension(36, 0));
            e.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent v)  { repaint(); }
                public void removeUpdate(javax.swing.event.DocumentEvent v)  { repaint(); }
                public void changedUpdate(javax.swing.event.DocumentEvent v) { repaint(); }
            });
        }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(getFont()); g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int lh = ed.getFontMetrics(ed.getFont()).getHeight();
            int y0 = ed.getInsets().top + fm.getAscent();
            int n  = ed.getDocument().getDefaultRootElement().getElementCount();
            for (int i = 1; i <= n; i++) {
                String s = String.valueOf(i);
                g2.drawString(s, getWidth() - fm.stringWidth(s) - 4, y0 + (i-1)*lh);
            }
        }
    }

    // =========================================================================
    // Main
    // =========================================================================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LexerGUI().setVisible(true));
    }
}
