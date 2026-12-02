package com.closepf.comms.frontend.edit;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The next name after one that ends in a number: REP-2 becomes REP-3, and a name without a number gets a -2. */
public final class NextInSeries {

    private static final Pattern ENDS_IN_NUMBER = Pattern.compile("^(.*?)(\\d+)$");

    private NextInSeries() {
    }

    /** Zero padding is kept (REP-09 becomes REP-10), and a name with no number at the end (FINAL) becomes FINAL-2. */
    public static String of(String name) {
        Matcher matcher = ENDS_IN_NUMBER.matcher(name);
        if (!matcher.matches()) {
            return name + "-2";
        }
        String digits = matcher.group(2);
        return matcher.group(1) + String.format("%0" + digits.length() + "d", Long.parseLong(digits) + 1);
    }
}
