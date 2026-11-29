import java.util.*;

class InvalidSplitException extends Exception { InvalidSplitException(String m) { super(m); } }

class Share {
    final String name;
    long cents;
    Share(String name, long cents) { this.name = name; this.cents = cents; }
}

interface SplitStrategy { List<Share> shares(long cents, List<String> who) throws InvalidSplitException; }

abstract class BaseSplit implements SplitStrategy {
    protected void check(long cents, List<String> who) throws InvalidSplitException {
        if (cents <= 0) throw new InvalidSplitException("Amount must be greater than 0");
        if (who.isEmpty()) throw new InvalidSplitException("Select at least one participant");
    }
}

class EqualSplit extends BaseSplit {
    public List<Share> shares(long cents, List<String> who) throws InvalidSplitException {
        check(cents, who);
        List<Share> out = new ArrayList<>();
        long base = cents / who.size(), rem = cents % who.size();
        for (int i = 0; i < who.size(); i++) out.add(new Share(who.get(i), base + (i < rem ? 1 : 0)));
        return out;
    }
}

class PercentSplit extends BaseSplit {
    private final double[] pct;
    PercentSplit(double[] pct) { this.pct = pct; }
    public List<Share> shares(long cents, List<String> who) throws InvalidSplitException {
        check(cents, who);
        if (pct.length != who.size()) throw new InvalidSplitException("Enter one percentage per person");
        double sum = 0;
        for (double p : pct) sum += p;
        if (Math.abs(sum - 100) > 0.01) throw new InvalidSplitException("Percentages must add up to 100 (now " + sum + ")");
        List<Share> out = new ArrayList<>();
        long used = 0;
        for (int i = 0; i < who.size(); i++) {
            long s = (i == who.size() - 1) ? cents - used : Math.round(cents * pct[i] / 100.0);
            out.add(new Share(who.get(i), s));
            used += s;
        }
        return out;
    }
}

class ExactSplit extends BaseSplit {
    private final double[] amounts;
    ExactSplit(double[] amounts) { this.amounts = amounts; }
    public List<Share> shares(long cents, List<String> who) throws InvalidSplitException {
        check(cents, who);
        if (amounts.length != who.size()) throw new InvalidSplitException("Enter one amount per person");
        List<Share> out = new ArrayList<>();
        long sum = 0;
        for (int i = 0; i < who.size(); i++) {
            long c = Math.round(amounts[i] * 100);
            out.add(new Share(who.get(i), c));
            sum += c;
        }
        if (sum != cents) throw new InvalidSplitException("Amounts add up to AED " + sum / 100.0 + " but total is AED " + cents / 100.0);
        return out;
    }
}

record Transaction(String from, String to, long cents) {}

class DebtSimplifier {
    /** balances: positive = is owed money, negative = owes money */
    static List<Transaction> simplify(List<Share> balances) {
        List<Share> b = new ArrayList<>();
        for (Share s : balances) b.add(new Share(s.name, s.cents));
        List<Transaction> out = new ArrayList<>();
        while (true) {
            Share cred = null, debt = null;
            for (Share s : b) {
                if (s.cents > 0 && (cred == null || s.cents > cred.cents)) cred = s;
                if (s.cents < 0 && (debt == null || s.cents < debt.cents)) debt = s;
            }
            if (cred == null || debt == null) break;
            long pay = Math.min(cred.cents, -debt.cents);
            out.add(new Transaction(debt.name, cred.name, pay));
            cred.cents -= pay;
            debt.cents += pay;
        }
        return out;
    }
}
