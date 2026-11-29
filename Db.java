import java.sql.*;
import java.util.*;

class Db {
    private final Connection c;

    Db(String file) throws SQLException {
        c = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS members(name TEXT PRIMARY KEY)");
            s.execute("CREATE TABLE IF NOT EXISTS expenses(id INTEGER PRIMARY KEY AUTOINCREMENT, descr TEXT, payer TEXT, amount INTEGER, split_type TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS shares(expense_id INTEGER, member TEXT, cents INTEGER)");
            s.execute("CREATE TABLE IF NOT EXISTS payments(id INTEGER PRIMARY KEY AUTOINCREMENT, from_m TEXT, to_m TEXT, cents INTEGER)");
            try { s.execute("ALTER TABLE payments ADD COLUMN paid_at TEXT"); } catch (SQLException ignored) { }
            s.execute("CREATE TABLE IF NOT EXISTS loans(id INTEGER PRIMARY KEY AUTOINCREMENT, lender TEXT, borrower TEXT, cents INTEGER, lent_at TEXT)");
        }
    }

    void addMember(String n) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO members VALUES(?)")) { p.setString(1, n); p.executeUpdate(); }
    }

    List<String> members() throws SQLException {
        List<String> l = new ArrayList<>();
        try (ResultSet r = c.createStatement().executeQuery("SELECT name FROM members ORDER BY rowid")) { while (r.next()) l.add(r.getString(1)); }
        return l;
    }

    void addExpense(String d, String payer, long amt, String type, List<Share> shares) throws SQLException {
        c.setAutoCommit(false);
        try (PreparedStatement p = c.prepareStatement("INSERT INTO expenses(descr,payer,amount,split_type) VALUES(?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, d); p.setString(2, payer); p.setLong(3, amt); p.setString(4, type); p.executeUpdate();
            ResultSet k = p.getGeneratedKeys(); k.next(); long id = k.getLong(1);
            try (PreparedStatement q = c.prepareStatement("INSERT INTO shares VALUES(?,?,?)")) {
                for (Share s : shares) { q.setLong(1, id); q.setString(2, s.name); q.setLong(3, s.cents); q.executeUpdate(); }
            }
            c.commit();
        } catch (SQLException e) { c.rollback(); throw e; } finally { c.setAutoCommit(true); }
    }

    List<String[]> expenses() throws SQLException {
        List<String[]> l = new ArrayList<>();
        try (ResultSet r = c.createStatement().executeQuery("SELECT descr,payer,amount,split_type FROM expenses ORDER BY id")) {
            while (r.next()) l.add(new String[]{r.getString(1), r.getString(2), String.format("%.2f", r.getLong(3) / 100.0), r.getString(4), ""});
        }
        return l;
    }

    List<Share> balances() throws SQLException {
        List<Share> m = new ArrayList<>();
        String q = "SELECT name, COALESCE((SELECT SUM(amount) FROM expenses WHERE payer=name),0) - COALESCE((SELECT SUM(cents) FROM shares WHERE member=name),0) + COALESCE((SELECT SUM(cents) FROM payments WHERE from_m=name),0) - COALESCE((SELECT SUM(cents) FROM payments WHERE to_m=name),0) + COALESCE((SELECT SUM(cents) FROM loans WHERE lender=name),0) - COALESCE((SELECT SUM(cents) FROM loans WHERE borrower=name),0) FROM members ORDER BY rowid";
        try (ResultSet r = c.createStatement().executeQuery(q)) { while (r.next()) m.add(new Share(r.getString(1), r.getLong(2))); }
        return m;
    }

    int naivePayments() throws SQLException {
        try (ResultSet r = c.createStatement().executeQuery("SELECT COUNT(*) FROM shares s JOIN expenses e ON e.id=s.expense_id WHERE s.member<>e.payer AND s.cents>0")) { r.next(); return r.getInt(1); }
    }

    void addPayment(String from, String to, long cents) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO payments(from_m,to_m,cents,paid_at) VALUES(?,?,?,?)")) {
            String now = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
            p.setString(1, from); p.setString(2, to); p.setLong(3, cents); p.setString(4, now); p.executeUpdate();
        }
    }

    List<String[]> payments() throws SQLException {
        List<String[]> l = new ArrayList<>();
        try (ResultSet r = c.createStatement().executeQuery("SELECT from_m,to_m,cents,paid_at FROM payments ORDER BY id")) {
            while (r.next()) l.add(new String[]{"Payment to " + r.getString(2), r.getString(1), String.format("%.2f", r.getLong(3) / 100.0), "Settlement", r.getString(4) == null ? "" : r.getString(4)});
        }
        return l;
    }

    void addLoan(String lender, String borrower, long cents) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO loans(lender,borrower,cents,lent_at) VALUES(?,?,?,?)")) {
            String now = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
            p.setString(1, lender); p.setString(2, borrower); p.setLong(3, cents); p.setString(4, now); p.executeUpdate();
        }
    }

    List<String[]> loans() throws SQLException {
        List<String[]> l = new ArrayList<>();
        try (ResultSet r = c.createStatement().executeQuery("SELECT lender,borrower,cents,lent_at FROM loans ORDER BY id")) {
            while (r.next()) l.add(new String[]{"Loan to " + r.getString(2), r.getString(1), String.format("%.2f", r.getLong(3) / 100.0), "Loan", r.getString(4)});
        }
        return l;
    }

    void removeMember(String n) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("DELETE FROM members WHERE name=?")) { p.setString(1, n); p.executeUpdate(); }
    }

    void clear() throws SQLException {
        try (Statement s = c.createStatement()) { s.execute("DELETE FROM loans"); s.execute("DELETE FROM payments"); s.execute("DELETE FROM shares"); s.execute("DELETE FROM expenses"); s.execute("DELETE FROM members"); }
    }
}
