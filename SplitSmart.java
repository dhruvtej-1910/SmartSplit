import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;

public class SplitSmart extends JFrame {
    private static final Color LINE = new Color(0xE5E7EB), MUTED = new Color(0x6B7280), INK = new Color(0x111827);
    private final Db db;
    private final DefaultListModel<String> mem = new DefaultListModel<>();
    private final JList<String> memList = new JList<>(mem);
    private final JLabel sMembers = new JLabel("0"), sExpenses = new JLabel("0"), sTotal = new JLabel("AED 0.00");
    private final DefaultTableModel tm = new DefaultTableModel(new String[]{"Description", "Paid by", "Amount (AED)", "Type", "Date & time"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    SplitSmart(Db db) {
        super("SplitSmart");
        this.db = db;

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), BorderFactory.createEmptyBorder(14, 24, 14, 24)));
        JLabel title = new JLabel("SplitSmart");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(INK);
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.RIGHT, 32, 0));
        stats.setOpaque(false);
        stats.add(stat("MEMBERS", sMembers));
        stats.add(stat("EXPENSES", sExpenses));
        stats.add(stat("TOTAL SPENT", sTotal));
        top.add(title, BorderLayout.WEST);
        top.add(stats, BorderLayout.EAST);

        JLabel mh = new JLabel("MEMBERS");
        mh.setFont(mh.getFont().deriveFont(Font.BOLD, 11f));
        mh.setForeground(MUTED);
        memList.setFixedCellHeight(36);
        memList.setCellRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, foc);
                c.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return c;
            }
        });
        JScrollPane ls = new JScrollPane(memList);
        ls.setBorder(BorderFactory.createLineBorder(LINE));
        JPanel mb = new JPanel(new GridLayout(0, 1, 0, 6));
        mb.add(btn("Add member", e -> addMember()));
        mb.add(btn("Remove member", e -> removeMember()));
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setBorder(BorderFactory.createEmptyBorder(16, 24, 0, 12));
        left.add(mh, BorderLayout.NORTH);
        left.add(ls, BorderLayout.CENTER);
        left.add(mb, BorderLayout.SOUTH);
        left.setPreferredSize(new Dimension(240, 0));

        JTable table = new JTable(tm) {
            public void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    String msg = "Nothing here yet. Add members, then click Add expense.";
                    g.setColor(MUTED);
                    g.drawString(msg, (getWidth() - g.getFontMetrics().stringWidth(msg)) / 2, getHeight() / 3);
                }
            }
        };
        table.setFillsViewportHeight(true);
        table.setRowHeight(38);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        JTableHeader h = table.getTableHeader();
        h.setFont(h.getFont().deriveFont(Font.BOLD, 12f));
        h.setForeground(MUTED);
        h.setPreferredSize(new Dimension(0, 38));
        if (h.getDefaultRenderer() instanceof DefaultTableCellRenderer) ((DefaultTableCellRenderer) h.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.LEFT);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int row, int col) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(tb, v, sel, foc, row, col);
                c.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                String kind = String.valueOf(tb.getValueAt(row, 3));
                if (!sel) c.setForeground(kind.equals("Settlement") ? new Color(22, 140, 70) : kind.equals("Loan") ? new Color(180, 100, 0) : tb.getForeground());
                return c;
            }
        });
        JScrollPane ts = new JScrollPane(table);
        ts.setBorder(BorderFactory.createLineBorder(LINE));
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createEmptyBorder(16, 12, 0, 24));
        center.add(ts, BorderLayout.CENTER);

        JButton addExp = btn("Add expense", e -> addExpense());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(addExp);
        actions.add(btn("Record payment", e -> recordPayment()));
        actions.add(btn("Lend money", e -> lendMoney()));
        actions.add(btn("Balances", e -> showBalances()));
        actions.add(btn("Settle up", e -> settleUp()));
        actions.add(btn("Export CSV", e -> exportCsv()));
        JButton rst = btn("Reset", e -> reset());
        rst.setForeground(new Color(0xDC2626));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(16, 24, 18, 24));
        bar.add(actions, BorderLayout.WEST);
        bar.add(rst, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(left, BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        add(bar, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(addExp);
        setSize(1180, 660);
        setMinimumSize(new Dimension(1000, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        refresh();
    }

    private JPanel stat(String caption, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setOpaque(false);
        JLabel c = new JLabel(caption);
        c.setFont(c.getFont().deriveFont(Font.BOLD, 11f));
        c.setForeground(MUTED);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 20f));
        value.setForeground(INK);
        p.add(c);
        p.add(value);
        return p;
    }

    private JButton btn(String t, java.awt.event.ActionListener a) {
        JButton b = new JButton(t);
        b.addActionListener(a);
        b.setPreferredSize(new Dimension(b.getPreferredSize().width + 20, 38));
        return b;
    }

    private JPanel form(Object... rows) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < rows.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(new JLabel((String) rows[i]), c);
            c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) rows[i + 1], c);
        }
        return p;
    }

    private void err(String m) { JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE); }
    private static String money(long c) { return "AED " + String.format("%,.2f", Math.abs(c) / 100.0); }

    private void refresh() {
        try {
            mem.clear(); db.members().forEach(mem::addElement);
            tm.setRowCount(0);
            List<String[]> ex = db.expenses();
            for (String[] r : ex) tm.addRow(r);
            for (String[] r : db.payments()) tm.addRow(r);
            for (String[] r : db.loans()) tm.addRow(r);
            double total = 0;
            for (String[] r : ex) total += Double.parseDouble(r[2]);
            sMembers.setText(String.valueOf(mem.size()));
            sExpenses.setText(String.valueOf(ex.size()));
            sTotal.setText("AED " + String.format("%,.2f", total));
        } catch (SQLException e) { err(e.getMessage()); }
    }

    private void addMember() {
        String n = JOptionPane.showInputDialog(this, "Member name:");
        if (n == null) return;
        n = n.trim();
        if (n.isEmpty()) { err("Name cannot be empty"); return; }
        try { db.addMember(n); refresh(); } catch (SQLException e) { err("Could not add (name may already exist)"); }
    }

    private void removeMember() {
        String n = memList.getSelectedValue();
        if (n == null) { err("Select a member in the list first"); return; }
        try {
            for (Share s : db.balances())
                if (s.name.equals(n) && s.cents != 0) {
                    err(n + (s.cents > 0 ? " is still owed " : " still owes ") + money(s.cents) + ". Settle up first, then remove.");
                    return;
                }
            if (JOptionPane.showConfirmDialog(this, "Remove " + n + " from the group?", "Remove member", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            db.removeMember(n);
            refresh();
        } catch (SQLException e) { err(e.getMessage()); }
    }

    private void addExpense() {
        if (mem.size() < 2) { err("Add at least 2 members first"); return; }
        String[] names = Collections.list(mem.elements()).toArray(new String[0]);
        JTextField d = new JTextField(18), a = new JTextField(18), v = new JTextField(18);
        v.putClientProperty("JTextField.placeholderText", "Percent or Exact only, e.g. 50,30,20");
        JComboBox<String> payer = new JComboBox<>(names), type = new JComboBox<>(new String[]{"Equal", "Percent", "Exact"});
        JPanel whoBox = new JPanel(new GridLayout(0, 2, 8, 0));
        JCheckBox[] cb = new JCheckBox[names.length];
        for (int i = 0; i < names.length; i++) { cb[i] = new JCheckBox(names[i], true); whoBox.add(cb[i]); }
        JPanel p = form("Description", d, "Amount (AED)", a, "Paid by", payer, "Split type", type, "Shared by", whoBox, "Values", v);
        if (JOptionPane.showConfirmDialog(this, p, "Add expense", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            long amt = Math.round(Double.parseDouble(a.getText().trim()) * 100);
            List<String> who = new ArrayList<>();
            for (JCheckBox c : cb) if (c.isSelected()) who.add(c.getText());
            String t = (String) type.getSelectedItem();
            SplitStrategy s = new EqualSplit();
            if (!t.equals("Equal")) {
                String[] parts = v.getText().split(",");
                if (parts.length != who.size()) throw new InvalidSplitException("Enter exactly " + who.size() + " values");
                double[] m = new double[parts.length];
                for (int i = 0; i < parts.length; i++) m[i] = Double.parseDouble(parts[i].trim());
                s = t.equals("Percent") ? new PercentSplit(m) : new ExactSplit(m);
            }
            db.addExpense(d.getText().trim(), (String) payer.getSelectedItem(), amt, t, s.shares(amt, who));
            refresh();
        } catch (NumberFormatException e) { err("Please enter valid numbers");
        } catch (InvalidSplitException | SQLException e) { err(e.getMessage()); }
    }

    private void lendMoney() {
        if (mem.size() < 2) { err("Add at least 2 members first"); return; }
        String[] names = Collections.list(mem.elements()).toArray(new String[0]);
        JComboBox<String> lender = new JComboBox<>(names), borrower = new JComboBox<>(names);
        borrower.setSelectedIndex(1);
        JTextField a = new JTextField(14);
        JPanel p = form("Giving the money", lender, "Receiving it", borrower, "Amount (AED)", a);
        if (JOptionPane.showConfirmDialog(this, p, "Lend money", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            long amt = Math.round(Double.parseDouble(a.getText().trim()) * 100);
            if (amt <= 0) throw new InvalidSplitException("Amount must be greater than 0");
            if (lender.getSelectedItem().equals(borrower.getSelectedItem())) throw new InvalidSplitException("Lender and borrower must be different people");
            db.addLoan((String) lender.getSelectedItem(), (String) borrower.getSelectedItem(), amt);
            refresh();
        } catch (NumberFormatException e) { err("Please enter a valid number");
        } catch (InvalidSplitException | SQLException e) { err(e.getMessage()); }
    }

    private void recordPayment() {
        if (mem.size() < 2) { err("Add at least 2 members first"); return; }
        String[] names = Collections.list(mem.elements()).toArray(new String[0]);
        JComboBox<String> from = new JComboBox<>(names), to = new JComboBox<>(names);
        to.setSelectedIndex(1);
        JTextField a = new JTextField(14);
        JPanel p = form("Who is paying", from, "Paying to", to, "Amount (AED)", a);
        if (JOptionPane.showConfirmDialog(this, p, "Record payment", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            long amt = Math.round(Double.parseDouble(a.getText().trim()) * 100);
            if (amt <= 0) throw new InvalidSplitException("Amount must be greater than 0");
            if (from.getSelectedItem().equals(to.getSelectedItem())) throw new InvalidSplitException("Payer and receiver must be different people");
            String payer = (String) from.getSelectedItem(), recv = (String) to.getSelectedItem();
            long owed = 0;
            for (Transaction t : DebtSimplifier.simplify(db.balances()))
                if (t.from().equals(payer) && t.to().equals(recv)) owed = t.cents();
            if (owed == 0) throw new InvalidSplitException(payer + " does not owe " + recv + " anything");
            if (amt > owed) throw new InvalidSplitException(payer + " only owes " + recv + " " + money(owed));
            db.addPayment(payer, recv, amt);
            refresh();
        } catch (NumberFormatException e) { err("Please enter a valid number");
        } catch (InvalidSplitException | SQLException e) { err(e.getMessage()); }
    }

    private void showBalances() {
        try {
            StringBuilder sb = new StringBuilder();
            List<Share> bal = db.balances();
            if (!bal.isEmpty()) {
                List<Transaction> tx = DebtSimplifier.simplify(bal);
                sb.append(tx.isEmpty() ? "Everyone is settled up.\n" : "Who owes whom:\n");
                for (Transaction t : tx) sb.append("   ").append(t.from()).append(" owes ").append(t.to()).append("  ").append(money(t.cents())).append("\n");
                sb.append("\nIn total:\n");
                for (Share s : bal) {
                    sb.append("   ").append(s.name).append(": ");
                    sb.append(s.cents > 0 ? "gets back " + money(s.cents) : s.cents < 0 ? "has to pay " + money(s.cents) : "all settled").append("\n");
                }
            }
            JOptionPane.showMessageDialog(this, sb.length() == 0 ? "No members yet" : sb.toString(), "Who owes whom", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) { err(e.getMessage()); }
    }

    private void settleUp() {
        try {
            List<Transaction> tx = DebtSimplifier.simplify(db.balances());
            StringBuilder sb = new StringBuilder(db.naivePayments() + " payments  ->  " + tx.size() + " payments\n\n");
            for (Transaction t : tx) sb.append(t.from()).append(" pays ").append(t.to()).append("  ").append(money(t.cents())).append("\n");
            JOptionPane.showMessageDialog(this, sb.toString(), "Settle up", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) { err(e.getMessage()); }
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("expenses.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile())) {
            w.println("Description,Paid by,Amount (AED),Split");
            for (String[] r : db.expenses()) w.println("\"" + r[0] + "\"," + r[1] + "," + r[2] + "," + r[3]);
            JOptionPane.showMessageDialog(this, "Saved to " + fc.getSelectedFile());
        } catch (IOException | SQLException e) { err("Export failed: " + e.getMessage()); }
    }

    private void reset() {
        if (JOptionPane.showConfirmDialog(this, "Delete all members, expenses, payments and loans?", "Reset", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { db.clear(); refresh(); } catch (SQLException e) { err(e.getMessage()); }
    }

    public static void main(String[] args) {
        try {
            try {
                UIManager.put("Button.arc", 10);
                UIManager.put("Component.arc", 8);
                UIManager.put("TextComponent.arc", 8);
                UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 14));
                UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
            } catch (Exception e) { /* flatlaf.jar missing: Java's default look is used */ }
            Db db = new Db("splitsmart.db");
            SwingUtilities.invokeLater(() -> new SplitSmart(db).setVisible(true));
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage() + "\nPut sqlite-jdbc.jar next to the program and run with it on the classpath.");
        }
    }
}
