package com.closepf.comms.eligibility.planstore;

/** What {@link PlanStore#save} did. */
public sealed interface SaveResult {

    /** The entries were saved. */
    record Saved() implements SaveResult {}

    /** Nothing was saved: the loan is already planned for that anchor date under this strategy. */
    record AlreadyPlanned(String strategyName) implements SaveResult {}
}
