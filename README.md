# SplitSmart

Group expense splitter with debt simplification. A Java Swing desktop app that stores its data in SQLite through JDBC.

Add members, record shared expenses in AED (equal, percentage or exact split), and the app works out who owes whom and reduces all debts to the fewest possible payments.

## Features

- Add and remove members (removal only when their balance is zero)
- Add expenses with an Equal, Percent or Exact split
- Balances: shows who owes whom in plain language
- Settle up: shows the minimum payments, for example 4 payments reduced to 2
- Record payment: part or full repayment, checked against what the payer really owes, saved with date and time
- Lend money: creates a new debt between two members, saved with date and time
- Export the expense table to CSV
- All data saved in `splitsmart.db`, amounts stored as whole fils (1 AED = 100 fils)

## Requirements

- Java 16 or newer (JDK, so that `javac` works)
- Three jar files in the same folder as the code:
  `sqlite-jdbc.jar`, `slf4j-api.jar`, `flatlaf.jar`

## Run

```
git clone https://github.com/dhruvtej-1910/SmartSplit.git
cd SmartSplit
javac *.java
```

macOS / Linux:

```
java -cp ".:sqlite-jdbc.jar:slf4j-api.jar:flatlaf.jar" SplitSmart
```

Windows (semicolons instead of colons):

```
java -cp ".;sqlite-jdbc.jar;slf4j-api.jar;flatlaf.jar" SplitSmart
```

The first run creates `splitsmart.db` in the same folder.

If a jar is missing, download it into the project folder:

```
curl -L -o sqlite-jdbc.jar https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar
curl -L -o slf4j-api.jar https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar
curl -L -o flatlaf.jar https://repo1.maven.org/maven2/com/formdev/flatlaf/3.5.1/flatlaf-3.5.1.jar
```

If the window opens with a plain grey look, `flatlaf.jar` is missing from the classpath. If you see "No suitable driver", `sqlite-jdbc.jar` is missing.

## Tests

The core logic (splits and debt simplifier) has 20 console checks. They need no database or jars:

```
javac Core.java Tester.java
java Tester
```

The last line should read `Result: 20 passed, 0 failed`.

## Files

| File | What it contains |
|---|---|
| `Core.java` | `SplitStrategy`, `BaseSplit`, `EqualSplit`, `PercentSplit`, `ExactSplit`, `Share`, `Transaction`, `DebtSimplifier`, `InvalidSplitException` |
| `Db.java` | SQLite and JDBC layer: members, expenses, shares, payments, loans, balances |
| `SplitSmart.java` | Swing user interface and `main` |
| `Tester.java` | Console tests |

## Java concepts used

GUI and event handling, inheritance, abstract class, interface, polymorphism, custom exception handling, file handling (CSV export), JDBC with SQLite, collections, records.

## Team

Dhruvtej Devaganugala, Nikhileshwar Adi, Sriman Ravuri, Talari Venkat Koushik, Govardhan Polepalli, Saketh

Birla Institute of Technology and Science, Pilani, Dubai Campus. Object-Oriented Programming with Java, 2nd Year, 1st Semester.
