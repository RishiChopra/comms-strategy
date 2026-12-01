# comms-strategy

Built one small, tested piece at a time. The earlier big version is in `comms-strategy-backup` (read-only reference).

Run the tests: `gradle test` (JAVA_HOME = Zulu 25; needs Gradle 9.1 or newer).

## Modules

| Module | Holds | Rule |
|---|---|---|
| `comms-core` | The domain: strategies, sequences, later entries, planning and sending logic | **No Spring, no JDBC, no dependencies.** Spring on its classpath fails the build |
| `comms-spring` | YAML binding, Oracle adapters, auto-configuration | Depends on the core, never the other way round |
| `shortfall-job`, `arrears-job` | Boot apps (later) | Thin: configuration plus a few process-specific rules |

## Increments

1. **Sequence**: given an anchor date and configured communications, when is each one due? (`strategy/Sequence`, `Communication`)
2. **Strategy selection**: several named strategies per process; a candidate must meet exactly one strategy's criteria; a book that could be ambiguous is refused (`strategy/Criteria`, `Strategy`, `StrategyBook`)
