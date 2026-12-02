package com.closepf.comms.frontend.edit;

import com.closepf.comms.strategy.StrategyBook;

/**
 * What the presenter has typed so far, kept in memory for one browser session. It never touches the configuration or
 * any database; {@link #reset()} goes back to the configured strategies.
 */
public class StrategyDraft {

    private volatile StrategyEdits edits = StrategyEdits.none();

    public EditedStrategies current(StrategyBook original) {
        return StrategyEditor.apply(original, edits);
    }

    public void replace(StrategyEdits edits) {
        this.edits = edits;
    }

    public void reset() {
        this.edits = StrategyEdits.none();
    }
}
