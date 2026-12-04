package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.persistence.PlanStore;

/** The store that keeps one context's plans. */
@FunctionalInterface
interface PlanStores {

    PlanStore forContext(String context);
}
