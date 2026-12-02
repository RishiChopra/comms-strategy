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

    /** Adds a communication to the strategy at this position (starting at 0), keeping what was typed. */
    public void addCommunication(StrategyBook original, StrategyEdits typed, int strategyIndex) {
        this.edits = StrategyEditor.addCommunication(original, typed, strategyIndex);
    }

    /** Removes a communication from the strategy at this position, keeping what was typed. The last one cannot be removed. */
    public void removeCommunication(StrategyBook original, StrategyEdits typed, int strategyIndex, int stepIndex) {
        this.edits = StrategyEditor.removeCommunication(original, typed, strategyIndex, stepIndex);
    }

    public void reset() {
        this.edits = StrategyEdits.none();
    }
}
