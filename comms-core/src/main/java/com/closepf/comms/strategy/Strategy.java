package com.closepf.comms.strategy;

/** A named sequence and the candidates it is for: "MP_DIGI_REP: a digital customer with a missed payment who can still be re-presented". */
public record Strategy(String name, Criteria criteria, Sequence sequence) {

    public Strategy {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A strategy needs a name");
        }
        if (criteria == null || sequence == null) {
            throw new IllegalArgumentException("Strategy " + name + " needs criteria and a sequence");
        }
    }
}
