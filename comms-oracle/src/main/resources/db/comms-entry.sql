-- One row per planned communication, for both processes and every context (PL, CL). STEP_NUMBER is the communication's
-- place in its plan (1, 2, ...). The unique key allows one plan per process, context, loan and anchor date, whatever its
-- strategy: a second run saving such a plan fails on its first row and saves nothing, even when it chose another strategy.
-- Its index starts with the process, context and loan, so it also answers "is this loan already planned for this anchor date?".
CREATE TABLE COMMS_ENTRY (
  ENTRY_ID        NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  PROCESS_TYPE    VARCHAR2(20)  NOT NULL,
  CONTEXT         VARCHAR2(10)  NOT NULL,
  LOAN_NUMBER     VARCHAR2(30)  NOT NULL,
  LOAN_SUFFIX     VARCHAR2(10)  NOT NULL,
  ANCHOR_DATE     DATE          NOT NULL,
  ORIGIN          VARCHAR2(30)  NOT NULL,
  STRATEGY_NAME   VARCHAR2(40)  NOT NULL,
  STEP_NUMBER     NUMBER(3)     NOT NULL,
  STEP_CODE       VARCHAR2(40)  NOT NULL,
  CHANNEL         VARCHAR2(20)  NOT NULL,
  TEMPLATE_KEY    VARCHAR2(80),
  DUE_DATE        DATE          NOT NULL,
  STATUS          VARCHAR2(20)  DEFAULT 'PLANNED' NOT NULL,
  CREATED_AT      TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT UQ_COMMS_ENTRY UNIQUE (PROCESS_TYPE, CONTEXT, LOAN_NUMBER, LOAN_SUFFIX, ANCHOR_DATE, STEP_NUMBER)
)
