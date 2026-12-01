# comms-strategy

Built one small, tested piece at a time. The earlier big version is in `comms-strategy-backup` (read-only reference).

Run the tests: `gradle test` (JAVA_HOME = Zulu 25).

## Increments

1. **Sequence**: given an anchor date and configured steps, when is each message due? (`plan/Sequence`, `Communication`)
2. **Strategy selection**: several named strategies per process; the candidate picks one by attributes, the candidate must fit exactly one; a book that could be ambiguous is refused (`plan/Match`, `Strategy`, `StrategyBook`)
