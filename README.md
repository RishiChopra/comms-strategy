# comms-strategy

Built one small, tested piece at a time. The earlier big version is in `comms-strategy-backup` (read-only reference).

Run the tests: `gradle test` (JAVA_HOME = Zulu 25; needs Gradle 9.1 or newer).

## Modules

| Module | Holds | Rule |
|---|---|---|
| `comms-core` | The domain: strategies, sequences, later entries, planning and sending logic | **No Spring, no JDBC, no dependencies.** `gradle check` fails if the core gets any dependency |
| `comms-spring` | YAML binding and the one real `communications.yml` (the four pathways; jobs and frontend load it with `spring.config.import=classpath:communications.yml`); Oracle adapters later. An app uses it with `@Import(CommsConfiguration.class)`; there is no auto-configuration | Depends on the core, never the other way round. An unknown top-level key, a bad channel, a bad day or a core rule broken in the YAML stops startup. The Spring Boot version is `springBootVersion` in `gradle.properties` |
| `comms-eligibility` | Finds each candidate's strategy, applies the rules, plans and saves entries, reports one outcome per candidate | Plain Java; depends on the core only |
| `comms-frontend` | Business-facing web app (Spring Boot, Thymeleaf, Shadleaf components; htmx later): view the strategies (read-only), simulate the eligibility run | Reads the same `communication` YAML as the jobs. Run: `gradle :comms-frontend:bootRun`, then open http://localhost:8080. No CSS build: Shadleaf ships its own CSS and JavaScript; `static/css/application.css` holds only the page layout and timeline |
| `shortfall-job`, `arrears-job` | Boot apps (later) | Thin: configuration plus a few process-specific rules |

## Increments

1. **Sequence**: given an anchor date and configured communications, when is each one due? (`strategy/Sequence`, `Communication`)
2. **Strategy selection**: several named strategies per process; a candidate must meet exactly one strategy's criteria; a book that could be ambiguous is refused (`strategy/Criteria`, `Strategy`, `StrategyBook`)
