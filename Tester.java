import java.util.*;

/** Console tests for the core logic. Needs no database or jar. Run: java Tester */
public class Tester {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    static long total(List<Share> l) {
        long t = 0;
        for (Share s : l) t += s.cents;
        return t;
    }

    static Share find(List<Share> l, String name) {
        for (Share s : l) if (s.name.equals(name)) return s;
        return null;
    }

    static List<Share> balances(Object... pairs) {
        List<Share> l = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) l.add(new Share((String) pairs[i], ((Number) pairs[i + 1]).longValue()));
        return l;
    }

    static boolean settlesToZero(List<Share> bal, List<Transaction> tx) {
        List<Share> copy = new ArrayList<>();
        for (Share s : bal) copy.add(new Share(s.name, s.cents));
        for (Transaction t : tx) {
            find(copy, t.from()).cents += t.cents();
            find(copy, t.to()).cents -= t.cents();
        }
        for (Share s : copy) if (s.cents != 0) return false;
        return true;
    }

    public static void main(String[] args) {
        List<String> three = List.of("Ali", "Sara", "Omar");

        System.out.println("--- Equal split ---");
        try {
            List<Share> r = new EqualSplit().shares(10000, three);
            check("Equal: shares add up to total", total(r) == 10000);
            check("Equal: leftover fils go to first person", r.get(0).cents == 3334 && r.get(1).cents == 3333);
        } catch (InvalidSplitException e) { check("Equal split threw unexpectedly", false); }

        try { new EqualSplit().shares(0, three); check("Equal: zero amount rejected", false); }
        catch (InvalidSplitException e) { check("Equal: zero amount rejected", true); }

        try { new EqualSplit().shares(5000, new ArrayList<>()); check("Equal: no participants rejected", false); }
        catch (InvalidSplitException e) { check("Equal: no participants rejected", true); }

        System.out.println("--- Percent split ---");
        try {
            List<Share> r = new PercentSplit(new double[]{50, 30, 20}).shares(10000, three);
            check("Percent: 50/30/20 gives 5000/3000/2000", r.get(0).cents == 5000 && r.get(1).cents == 3000 && r.get(2).cents == 2000);
            List<Share> odd = new PercentSplit(new double[]{33.33, 33.33, 33.34}).shares(10000, three);
            check("Percent: odd percentages still add up to total", total(odd) == 10000);
        } catch (InvalidSplitException e) { check("Percent split threw unexpectedly", false); }

        try { new PercentSplit(new double[]{50, 30, 10}).shares(10000, three); check("Percent: total not 100 rejected", false); }
        catch (InvalidSplitException e) { check("Percent: total not 100 rejected", true); }

        try { new PercentSplit(new double[]{50, 50}).shares(10000, three); check("Percent: wrong count rejected", false); }
        catch (InvalidSplitException e) { check("Percent: wrong count rejected", true); }

        System.out.println("--- Exact split ---");
        try {
            List<Share> r = new ExactSplit(new double[]{40, 35.5, 24.5}).shares(10000, three);
            check("Exact: amounts add up to total", total(r) == 10000);
            check("Exact: values converted to fils", r.get(1).cents == 3550);
        } catch (InvalidSplitException e) { check("Exact split threw unexpectedly", false); }

        try { new ExactSplit(new double[]{40, 35, 20}).shares(10000, three); check("Exact: mismatch rejected", false); }
        catch (InvalidSplitException e) { check("Exact: mismatch rejected", true); }

        System.out.println("--- Debt simplifier ---");
        List<Share> b1 = balances("A", 5000, "B", -3000, "C", -2000);
        List<Transaction> t1 = DebtSimplifier.simplify(b1);
        check("Simplify: 3 people, 2 payments", t1.size() == 2);
        check("Simplify: everyone ends at zero", settlesToZero(b1, t1));
        check("Simplify: input list not changed", b1.get(0).cents == 5000);

        List<Share> b2 = balances("A", 7000, "B", 3000, "C", -4000, "D", -6000);
        List<Transaction> t2 = DebtSimplifier.simplify(b2);
        check("Simplify: 4 people, at most 3 payments", t2.size() <= 3);
        check("Simplify: 4 people all settle to zero", settlesToZero(b2, t2));

        List<Share> b3 = balances("A", 0, "B", 0);
        check("Simplify: everyone settled gives no payments", DebtSimplifier.simplify(b3).isEmpty());

        List<Share> b4 = balances("A", 1234, "B", -500, "C", -734);
        check("Simplify: odd amounts settle exactly", settlesToZero(b4, DebtSimplifier.simplify(b4)));

        List<Share> b5 = balances("A", 5000, "B", -1000, "C", -4000);
        check("Part payment: A paid 120, B paid back 30 leaves B owing 10", DebtSimplifier.simplify(b5).size() == 2 && settlesToZero(b5, DebtSimplifier.simplify(b5)));

        List<Share> b6 = balances("Dhruv", 2000, "Nikhil", -2000);
        List<Transaction> t6 = DebtSimplifier.simplify(b6);
        check("Loan: Dhruv lends Nikhil 20, so Nikhil owes Dhruv 20", t6.size() == 1 && t6.get(0).from().equals("Nikhil") && t6.get(0).to().equals("Dhruv") && t6.get(0).cents() == 2000);

        System.out.println("\nResult: " + passed + " passed, " + failed + " failed");
    }
}
