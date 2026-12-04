package com.closepf.comms.oracle;

/** The database failed while reading or saving plans. Nothing of the plan being saved was kept. */
public class PlanStoreException extends RuntimeException {

    public PlanStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
