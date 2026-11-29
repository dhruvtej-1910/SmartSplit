# SplitSmart

Group expense splitter with debt simplification (Java Swing + SQLite via JDBC).

## Run
1. Download the SQLite JDBC jar from https://github.com/xerial/sqlite-jdbc/releases and save it here as `sqlite-jdbc.jar`.
2. Compile: `javac *.java`
3. Run (Windows): `java -cp ".;sqlite-jdbc.jar" SplitSmart`
   Run (Mac/Linux): `java -cp ".:sqlite-jdbc.jar" SplitSmart`

Requires Java 16+. Newer sqlite-jdbc versions may also need `slf4j-api.jar` on the classpath.

## Use
Add members, add expenses (Equal / Percent / Exact), then Balances or Settle up.
Percent/Exact values are typed in the order of the selected people, e.g. `50,30,20`.
