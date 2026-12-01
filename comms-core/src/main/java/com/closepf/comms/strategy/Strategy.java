package com.closepf.comms.strategy;

/** A named sequence and the candidates it is for: "pl-representation: PL unpaids being re-presented". */
public record Strategy(String name, Criteria criteria, Sequence sequence) {

    public Strategy {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A strategy needs a name");
        }
    }
}
