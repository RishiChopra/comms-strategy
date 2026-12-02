package com.closepf.comms.plan;

/** Identifies a loan the way the business does: the loan number plus its suffix. */
public record LoanReference(String loanNumber, String loanSuffix) {

    public LoanReference {
        if (loanNumber == null || loanNumber.isBlank() || loanSuffix == null || loanSuffix.isBlank()) {
            throw new IllegalArgumentException("A loan reference needs a loan number and a loan suffix");
        }
    }
}
