package com.closepf.comms.frontend.simulation;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One loan on the simulation page, as the presenter typed it. Nothing is checked until {@link #problems()} is asked. */
public record TypedLoan(String loanNumber, String loanSuffix, String anchorDate, String origin,
                        String context, String scenario, String customerType, String loanStatus) {

    /** The attribute the strategies test for a digital or non-digital customer (DIGITAL or NON_DIGITAL). */
    static final String CUSTOMER_TYPE = "customer-type";

    public TypedLoan {
        loanNumber = clean(loanNumber);
        loanSuffix = clean(loanSuffix);
        anchorDate = clean(anchorDate);
        origin = clean(origin);
        context = clean(context);
        scenario = clean(scenario);
        customerType = clean(customerType);
        loanStatus = clean(loanStatus);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    public static TypedLoan blank() {
        return new TypedLoan("", "", "", "", "", "", "", "");
    }

    public static TypedLoan from(SampleLoan loan) {
        Map<String, String> attributes = loan.attributes();
        return new TypedLoan(loan.loanNumber(), loan.loanSuffix(), String.valueOf(loan.anchorDate()), loan.origin(),
                attributes.get("context"), attributes.get("scenario"), attributes.get(CUSTOMER_TYPE),
                attributes.get(PaidOffLoanRule.STATUS_ATTRIBUTE));
    }

    /** What is wrong with this loan, in plain words; empty when it can be run. */
    public List<String> problems() {
        List<String> problems = new ArrayList<>();
        if (loanNumber.isEmpty()) problems.add("loan number is required");
        if (loanSuffix.isEmpty()) problems.add("loan suffix is required");
        if (!isDate(anchorDate)) problems.add("anchor date must be a date such as 2026-12-01");
        if (origin.isEmpty()) problems.add("origin is required");
        if (context.isEmpty()) problems.add("context is required");
        if (scenario.isEmpty()) problems.add("scenario is required");
        if (customerType.isEmpty()) problems.add("customer type is required");
        return problems;
    }

    private static boolean isDate(String text) {
        try {
            LocalDate.parse(text);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    /** Only for a loan with no {@link #problems()}. The loan status is an attribute only when it was filled in. */
    public Candidate toCandidate() {
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("context", context);
        attributes.put("scenario", scenario);
        attributes.put(CUSTOMER_TYPE, customerType);
        if (!loanStatus.isEmpty()) attributes.put(PaidOffLoanRule.STATUS_ATTRIBUTE, loanStatus);
        return new Candidate(new LoanReference(loanNumber, loanSuffix), LocalDate.parse(anchorDate), origin, attributes);
    }
}
