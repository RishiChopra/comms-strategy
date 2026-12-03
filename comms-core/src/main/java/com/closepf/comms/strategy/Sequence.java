package com.closepf.comms.strategy;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The ordered communications of one sequence, such as the 12 steps of MP_DIGI_REP, an email, an SMS and letters over days 0 to 24.
 * Its one job is to turn an anchor date (the unpaid date, the loan cancelled date) into dated communications.
 */
public record Sequence(List<Communication> communications) {

    public Sequence {
        communications = List.copyOf(communications);
        if (communications.isEmpty()) {
            throw new IllegalArgumentException("A sequence needs at least one communication");
        }
        requireUniqueCodes(communications);
        requireDaysNeverGoBack(communications);
    }

    /** Each communication falls on the date its day gives from the anchor, see {@link Communication#dueOn}. */
    public List<ScheduledCommunication> plan(LocalDate anchor) {
        return communications.stream()
                .map(c -> new ScheduledCommunication(c, c.dueOn(anchor)))
                .toList();
    }

    private static void requireUniqueCodes(List<Communication> communications) {
        List<String> codes = communications.stream().map(Communication::code).toList();
        if (codes.stream().distinct().count() != codes.size()) {
            throw new IllegalArgumentException("Communication codes must be unique: " + codes);
        }
    }

    /** Several communications may share a day (an email and an SMS); none may come before the one listed earlier. */
    private static void requireDaysNeverGoBack(List<Communication> communications) {
        IntStream.range(1, communications.size())
                .filter(i -> communications.get(i).day() < communications.get(i - 1).day())
                .findFirst()
                .ifPresent(i -> {
                    throw new IllegalArgumentException("Communication " + communications.get(i).code()
                            + " must not come on an earlier day than " + communications.get(i - 1).code());
                });
    }
}
