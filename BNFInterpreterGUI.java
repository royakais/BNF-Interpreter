import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class BNFInterpreterGUI {

    // ------------------------------
    // Entry
    // ------------------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BNFInterpreterGUI().createAndShowGUI());
    }

    // ------------------------------
    // UI components
    // ------------------------------
    private JFrame frame;
    private JTextArea editor;
    private JTextArea tokensArea;
    private JTextArea prodArea;
    private JTextPane outputPane;
    private ASTPanel astPanel;

    private void createAndShowGUI() {
        frame = new JFrame("BNF Interpreter — Enhanced");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1100, 720);
        frame.setLocationRelativeTo(null);

        editor = new JTextArea(defaultProgram());
        editor.setFont(new Font("Consolas", Font.PLAIN, 14));
        JScrollPane editorScroll = new JScrollPane(editor);
        editorScroll.setPreferredSize(new Dimension(420, 600));
        editorScroll.setBorder(new EmptyBorder(6, 6, 6, 6));

        outputPane = new JTextPane();
        outputPane.setEditable(false);
        outputPane.setFont(new Font("Consolas", Font.PLAIN, 13));
        JScrollPane outScroll = new JScrollPane(outputPane);

        tokensArea = new JTextArea();
        tokensArea.setEditable(false);
        tokensArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        prodArea = new JTextArea();
        prodArea.setEditable(false);
        prodArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JTabbedPane rightTabs = new JTabbedPane();
        rightTabs.addTab("Output", outScroll);

        JPanel tokProd = new JPanel(new GridLayout(2, 1));
        tokProd.add(new JScrollPane(tokensArea));
        tokProd.add(new JScrollPane(prodArea));
        rightTabs.addTab("Tokens / Productions", tokProd);

        astPanel = new ASTPanel();
        astPanel.setBackground(Color.WHITE);
        JScrollPane astScroll = new JScrollPane(astPanel);
        rightTabs.addTab("AST", astScroll);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorScroll, rightTabs);
        split.setResizeWeight(0.45);

        frame.getContentPane().add(split, BorderLayout.CENTER);

        // toolbar
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        JButton runBtn = new JButton("Run");
        JButton parseBtn = new JButton("Parse");
        JButton clearBtn = new JButton("Clear Output");
        toolbar.add(runBtn);
        toolbar.add(parseBtn);
        toolbar.add(clearBtn);
        frame.add(toolbar, BorderLayout.NORTH);

        // actions
        runBtn.addActionListener(e -> runAllStatements());
        parseBtn.addActionListener(e -> parseOnly());
        clearBtn.addActionListener(e -> {
            outputPane.setText("");
            tokensArea.setText("");
            prodArea.setText("");
            astPanel.setRoot(null);
            astPanel.repaint();
        });

        frame.setVisible(true);
    }

    private String defaultProgram() {
        return "let x = 5 + 3 * 2\n" +
                "let y = (x + 1) * 2\n" +
                "print y\n" +
                "// try expressions too:\n" +
                "x + y * 2\n";
    }

    // ------------------------------
    // Run & Parse orchestration
    // ------------------------------
    private void runAllStatements() {
        String src = editor.getText();
        tokensArea.setText("");
        prodArea.setText("");
        astPanel.setRoot(null);
        outputPane.setText("");
        Evaluator evaluator = new Evaluator();

        // split into statements: accept semicolons or newlines. Keep line numbers for
        // errors.
        List<SourceStmt> stmts = splitStatements(src);
        StringBuilder output = new StringBuilder();
        List<String> allTokens = new ArrayList<>();
        List<String> allProds = new ArrayList<>();

        int idx = 0;
        try {
            for (SourceStmt ss : stmts) {
                idx++;
                if (ss.text.isBlank())
                    continue;
                Parser parser = new Parser(ss.text, ss.lineNumber);
                Parser.ParseResult pr = parser.parseStatement();
                allTokens.add("Line " + ss.lineNumber + " : " + parser.getTokensDisplay());
                allProds.addAll(parser.getProductions());

                // execute and append output lines
                evaluator.executeNode(pr.node, output);
                // show AST of last statement parsed
                astPanel.setRoot(pr.node);
            }
            setOutputPlain(output.toString());
            tokensArea.setText(String.join("\n", allTokens));
            prodArea.setText(String.join("\n", allProds));
            astPanel.revalidate();
            astPanel.repaint();
        } catch (ParseException pe) {
            setOutputError("Syntax error (line " + peLine(pe) + "): " + pe.getMessage());
            tokensArea.setText(String.join("\n", allTokens));
            prodArea.setText(String.join("\n", allProds));
            astPanel.setRoot(null);
        } catch (RuntimeException re) {
            setOutputError("Runtime error (statement " + idx + "): " + re.getMessage());
        } catch (Exception ex) {
            setOutputError("Unexpected error: " + ex.getMessage());
        }
    }

    private void parseOnly() {
        String src = editor.getText();
        tokensArea.setText("");
        prodArea.setText("");
        astPanel.setRoot(null);
        outputPane.setText("");

        List<SourceStmt> stmts = splitStatements(src);
        try {
            for (SourceStmt ss : stmts) {
                if (ss.text.isBlank())
                    continue;
                Parser parser = new Parser(ss.text, ss.lineNumber);
                Parser.ParseResult pr = parser.parseStatement();
                tokensArea.setText("Line " + ss.lineNumber + " : " + parser.getTokensDisplay());
                prodArea.setText(String.join("\n", parser.getProductions()));
                astPanel.setRoot(pr.node);
                astPanel.revalidate();
                astPanel.repaint();
                setOutputPlain("Parse successful (line " + ss.lineNumber + ")");
                return;
            }
            setOutputPlain("Nothing to parse.");
        } catch (ParseException pe) {
            setOutputError("Syntax error (line " + peLine(pe) + "): " + pe.getMessage());
        } catch (Exception ex) {
            setOutputError("Unexpected error: " + ex.getMessage());
        }
    }

    // extract line number from ParseException if present, else -1
    private int peLine(ParseException pe) {
        if (pe.lineNumber >= 0)
            return pe.lineNumber;
        return -1;
    }

    // split by semicolons and newlines, keep original line numbers for better
    // errors
    private List<SourceStmt> splitStatements(String src) {
        List<SourceStmt> out = new ArrayList<>();
        String[] lines = src.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            // remove comments
            String code = line.split("//", 2)[0];
            // if semicolons appear, split them (keeping same line number)
            String[] parts = code.split(";");
            for (String p : parts) {
                String t = p.trim();
                if (!t.isEmpty())
                    out.add(new SourceStmt(t, i + 1));
            }
        }
        return out;
    }

    static class SourceStmt {
        String text;
        int lineNumber;

        SourceStmt(String t, int ln) {
            text = t;
            lineNumber = ln;
        }
    }

    // ------------------------------
    // Output helpers
    // ------------------------------
    private void setOutputPlain(String s) {
        outputPane.setForeground(Color.BLACK);
        outputPane.setText(s);
    }

    private void setOutputError(String s) {
        outputPane.setForeground(new Color(160, 0, 0));
        outputPane.setText(s);
    }

    // ------------------------------
    // Parser & Tokenizer
    // ------------------------------
    static class ParseException extends Exception {
        int lineNumber = -1;

        ParseException(String m) {
            super(m);
        }

        ParseException(String m, int lineNumber) {
            super(m);
            this.lineNumber = lineNumber;
        }
    }

    static class Token {
        String type; // NUM, ID, LET, PRINT, PLUS, MINUS, MUL, DIV, EQ, LP, RP, EOF
        String text;
        int pos; // position in the statement (char index)

        Token(String type, String text, int pos) {
            this.type = type;
            this.text = text;
            this.pos = pos;
        }

        public String toString() {
            return type + "('" + text + "')";
        }
    }

    static class Parser {
        private final List<Token> toks = new ArrayList<>();
        private int pos = 0;
        private final List<String> productions = new ArrayList<>();
        private final int lineNumber;

        static class ParseResult {
            Node node;

            ParseResult(Node n) {
                node = n;
            }
        }

        Parser(String line, int lineNumber) throws ParseException {
            this.lineNumber = lineNumber;
            tokenize(line);
        }

        List<String> getProductions() {
            return productions;
        }

        String getTokensDisplay() {
            StringBuilder sb = new StringBuilder();
            for (Token t : toks)
                sb.append(t.toString()).append(" ");
            return sb.toString().trim();
        }

        private void tokenize(String s) throws ParseException {
            toks.clear();
            int i = 0;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (Character.isWhitespace(c)) {
                    i++;
                    continue;
                }
                if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/')
                    break; // comment
                if (Character.isDigit(c)) {
                    int j = i;
                    while (j < s.length() && Character.isDigit(s.charAt(j)))
                        j++;
                    toks.add(new Token("NUM", s.substring(i, j), i));
                    i = j;
                    continue;
                }
                if (Character.isLetter(c)) {
                    int j = i;
                    while (j < s.length() && Character.isLetterOrDigit(s.charAt(j)))
                        j++;
                    String w = s.substring(i, j);
                    if (w.equals("let"))
                        toks.add(new Token("LET", w, i));
                    else if (w.equals("print"))
                        toks.add(new Token("PRINT", w, i));
                    else
                        toks.add(new Token("ID", w, i));
                    i = j;
                    continue;
                }
                switch (c) {
                    case '+':
                        toks.add(new Token("PLUS", "+", i));
                        break;
                    case '-':
                        toks.add(new Token("MINUS", "-", i));
                        break;
                    case '*':
                        toks.add(new Token("MUL", "*", i));
                        break;
                    case '/':
                        toks.add(new Token("DIV", "/", i));
                        break;
                    case '=':
                        toks.add(new Token("EQ", "=", i));
                        break;
                    case '(':
                        toks.add(new Token("LP", "(", i));
                        break;
                    case ')':
                        toks.add(new Token("RP", ")", i));
                        break;
                    default:
                        throw new ParseException("Invalid character: '" + c + "'", lineNumber);
                }
                i++;
            }
            toks.add(new Token("EOF", "<EOF>", s.length()));
        }

        private Token look() {
            return toks.get(pos);
        }

        private Token consume() {
            Token t = toks.get(pos);
            pos++;
            return t;
        }

        private boolean accept(String type) {
            if (look().type.equals(type)) {
                consume();
                return true;
            }
            return false;
        }

        private void expect(String type) throws ParseException {
            if (!accept(type)) {
                Token t = look();
                throw new ParseException("Expected " + type + " but found " + t.type + " (" + t.text + ")", lineNumber);
            }
        }

        // Parse a statement:
        // Stmt -> LET ID EQ Expr
        // | PRINT Expr
        // | Expr
        ParseResult parseStatement() throws ParseException {
            productions.add("Stmt -> ...");
            Token t = look();
            if (t.type.equals("LET")) {
                productions.add("Stmt -> LET ID EQ Expr");
                consume(); // LET
                Token id = look();
                if (!id.type.equals("ID"))
                    throw new ParseException(
                            "Expected identifier after 'let' but found " + id.type + " (" + id.text + ")", lineNumber);
                consume();
                expect("EQ");
                Node expr = parseExpr();
                expect("EOF");
                return new ParseResult(new LetNode(id.text, expr));
            } else if (t.type.equals("PRINT")) {
                productions.add("Stmt -> PRINT Expr");
                consume(); // PRINT
                Node expr = parseExpr();
                expect("EOF");
                return new ParseResult(new PrintNode(expr));
            } else {
                productions.add("Stmt -> Expr");
                Node e = parseExpr();
                expect("EOF");
                return new ParseResult(e);
            }
        }

        // Expr -> Term { (+|-) Term }
        private Node parseExpr() throws ParseException {
            productions.add("Expr -> Term Expr'");
            Node left = parseTerm();
            while (look().type.equals("PLUS") || look().type.equals("MINUS")) {
                Token op = consume();
                productions.add("Expr' -> " + op.text + " Term Expr'");
                Node right = parseTerm();
                left = new BinaryNode(left, op.text, right);
            }
            productions.add("Expr' -> ε");
            return left;
        }

        // Term -> Factor { (*|/) Factor }
        private Node parseTerm() throws ParseException {
            productions.add("Term -> Factor Term'");
            Node left = parseFactor();
            while (look().type.equals("MUL") || look().type.equals("DIV")) {
                Token op = consume();
                productions.add("Term' -> " + op.text + " Factor Term'");
                Node right = parseFactor();
                left = new BinaryNode(left, op.text, right);
            }
            productions.add("Term' -> ε");
            return left;
        }

        // Factor -> NUM | ID | ( Expr )
        private Node parseFactor() throws ParseException {
            Token t = look();
            if (t.type.equals("NUM")) {
                consume();
                productions.add("Factor -> NUM");
                return new NumberNode(Integer.parseInt(t.text));
            } else if (t.type.equals("ID")) {
                consume();
                productions.add("Factor -> ID");
                return new VarNode(t.text);
            } else if (t.type.equals("LP")) {
                consume();
                productions.add("Factor -> ( Expr )");
                Node e = parseExpr();
                expect("RP");
                return e;
            } else {
                throw new ParseException("Unexpected token in factor: " + t.type + " (" + t.text + ")", lineNumber);
            }
        }
    }

    // ------------------------------
    // Evaluator
    // ------------------------------
    static class Evaluator {
        private final Map<String, Integer> env = new HashMap<>();

        // execute a single AST node and append results/messages to out
        void executeNode(Node node, StringBuilder out) {
            if (node instanceof LetNode) {
                LetNode ln = (LetNode) node;
                int v = eval(ln.value);
                env.put(ln.name, v);
                out.append("[let] ").append(ln.name).append(" = ").append(v).append("\n");
            } else if (node instanceof PrintNode) {
                PrintNode pn = (PrintNode) node;
                int v = eval(pn.value);
                out.append(v).append("\n");
            } else {
                int v = eval(node);
                out.append(v).append("\n");
            }
        }

        int eval(Node n) {
            if (n instanceof NumberNode)
                return ((NumberNode) n).value;
            if (n instanceof VarNode) {
                String name = ((VarNode) n).name;
                if (!env.containsKey(name))
                    throw new RuntimeException("Undefined variable: " + name);
                return env.get(name);
            }
            if (n instanceof BinaryNode) {
                BinaryNode b = (BinaryNode) n;
                int L = eval(b.left);
                int R = eval(b.right);
                switch (b.op) {
                    case "+":
                        return L + R;
                    case "-":
                        return L - R;
                    case "*":
                        return L * R;
                    case "/":
                        if (R == 0)
                            throw new RuntimeException("Division by zero");
                        return L / R;
                    default:
                        throw new RuntimeException("Unknown operator: " + b.op);
                }
            }
            throw new RuntimeException("Unknown node in eval");
        }
    }

    // ------------------------------
    // AST visualizer panel (improved)
    // ------------------------------
    static class ASTPanel extends JPanel {
        private Node root;
        private final Font nodeFont = new Font("SansSerif", Font.BOLD, 12);
        private final int nodeW = 90;
        private final int nodeH = 36;
        private final int vGap = 60;

        ASTPanel() {
            setPreferredSize(new Dimension(700, 600));
            setBackground(Color.WHITE);
        }

        void setRoot(Node r) {
            this.root = r;
            repaint();
        }

        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (root == null) {
                g.setColor(Color.GRAY);
                g.setFont(new Font("SansSerif", Font.ITALIC, 14));
                g.drawString("AST will appear here after Parse/Run", 20, 30);
                return;
            }
            NodeLayout layout = computeLayout(root);
            int totalW = layout.width;
            int startX = Math.max(20, (getWidth() - totalW) / 2);
            drawLayout(g, layout, startX, 20, 0);
        }

        // Layout info
        static class NodeLayout {
            Node node;
            int x, y;
            int width;
            List<NodeLayout> children = new ArrayList<>();
        }

        private NodeLayout computeLayout(Node node) {
            if (node == null)
                return null;
            NodeLayout nl = new NodeLayout();
            nl.node = node;
            List<Node> ch = childrenOf(node);
            if (ch.isEmpty()) {
                nl.width = nodeW;
            } else {
                for (Node c : ch)
                    nl.children.add(computeLayout(c));
                int sum = 0;
                for (NodeLayout cl : nl.children)
                    sum += cl.width;
                int gap = 30 * Math.max(1, nl.children.size());
                nl.width = Math.max(nodeW, sum + gap);
            }
            return nl;
        }

        private void drawLayout(Graphics2D g, NodeLayout layout, int x, int y, int depth) {
            int cx = x + (layout.width - nodeW) / 2;
            layout.x = cx;
            layout.y = y;

            int childX = x;
            for (NodeLayout cl : layout.children) {
                drawLayout(g, cl, childX, y + nodeH + vGap, depth + 1);
                childX += cl.width + 30;
            }

            // draw lines
            g.setColor(new Color(80, 80, 80));
            g.setStroke(new BasicStroke(2f));
            for (NodeLayout cl : layout.children) {
                int x1 = layout.x + nodeW / 2;
                int y1 = layout.y + nodeH;
                int x2 = cl.x + nodeW / 2;
                int y2 = cl.y;
                g.drawLine(x1, y1, x2, y2);
            }

            // draw rounded rect for node
            Color fill = colorForNode(layout.node, depth);
            g.setColor(fill);
            g.fillRoundRect(layout.x, layout.y, nodeW, nodeH, 14, 14);
            g.setColor(Color.DARK_GRAY);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(layout.x, layout.y, nodeW, nodeH, 14, 14);

            // draw label centered
            String label = labelOf(layout.node);
            g.setFont(nodeFont);
            FontMetrics fm = g.getFontMetrics();
            int tx = layout.x + (nodeW - fm.stringWidth(label)) / 2;
            int ty = layout.y + (nodeH + fm.getAscent()) / 2 - 3;
            g.setColor(Color.white);
            g.drawString(label, tx, ty);
        }

        private Color colorForNode(Node node, int depth) {
            // base color by type, then vary by depth
            Color base;
            if (node instanceof NumberNode)
                base = new Color(67, 160, 71); // green
            else if (node instanceof VarNode)
                base = new Color(38, 166, 254); // cyan
            else if (node instanceof LetNode)
                base = new Color(149, 117, 205); // purple
            else if (node instanceof PrintNode)
                base = new Color(255, 167, 38); // orange
            else if (node instanceof BinaryNode)
                base = new Color(239, 83, 80); // red
            else
                base = new Color(120, 120, 120);

            // darken/lighten by depth
            float factor = 1.0f - Math.min(0.6f, depth * 0.08f);
            int r = Math.max(0, Math.min(255, (int) (base.getRed() * factor)));
            int gr = Math.max(0, Math.min(255, (int) (base.getGreen() * factor)));
            int b = Math.max(0, Math.min(255, (int) (base.getBlue() * factor)));
            return new Color(r, gr, b);
        }

        private String labelOf(Node n) {
            if (n instanceof NumberNode)
                return Integer.toString(((NumberNode) n).value);
            if (n instanceof VarNode)
                return ((VarNode) n).name;
            if (n instanceof BinaryNode)
                return ((BinaryNode) n).op;
            if (n instanceof LetNode)
                return "let " + ((LetNode) n).name;
            if (n instanceof PrintNode)
                return "print";
            return "?";
        }

        private List<Node> childrenOf(Node n) {
            ArrayList<Node> list = new ArrayList<>();
            if (n instanceof BinaryNode) {
                list.add(((BinaryNode) n).left);
                list.add(((BinaryNode) n).right);
            } else if (n instanceof LetNode) {
                list.add(((LetNode) n).value);
            } else if (n instanceof PrintNode) {
                list.add(((PrintNode) n).value);
            }
            return list;
        }
    }

    // ------------------------------
    // AST Node classes (shared)
    // ------------------------------
    static abstract class Node {
    }

    static class NumberNode extends Node {
        int value;

        NumberNode(int v) {
            value = v;
        }
    }

    static class VarNode extends Node {
        String name;

        VarNode(String n) {
            name = n;
        }
    }

    static class BinaryNode extends Node {
        Node left, right;
        String op;

        BinaryNode(Node l, String o, Node r) {
            left = l;
            op = o;
            right = r;
        }
    }

    static class LetNode extends Node {
        String name;
        Node value;

        LetNode(String n, Node v) {
            name = n;
            value = v;
        }
    }

    static class PrintNode extends Node {
        Node value;

        PrintNode(Node v) {
            value = v;
        }
    }

}
