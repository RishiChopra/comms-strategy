package com.closepf.comms.frontend.simulation;

import com.closepf.comms.plan.Candidate;
import java.util.ArrayList;
import java.util.List;

/** The loans on the simulation page, in the order shown. Adding or removing gives a new form; nothing is kept on the server. */
public record LoanForm(List<LoanEntry> loans) {

    public LoanForm {
        loans = loans == null ? List.of() : List.copyOf(loans);
    }

    public static LoanForm from(List<SampleLoan> sampleLoans) {
        return new LoanForm(sampleLoans.stream().map(LoanEntry::from).toList());
    }

    public LoanForm withBlankLoan() {
        List<LoanEntry> all = new ArrayList<>(loans);
        all.add(LoanEntry.blank());
        return new LoanForm(all);
    }

    /** Removes the loan at this position (starting at 0); a position that does not exist changes nothing. */
    public LoanForm without(int index) {
        if (index < 0 || index >= loans.size()) return this;
        List<LoanEntry> remaining = new ArrayList<>(loans);
        remaining.remove(index);
        return new LoanForm(remaining);
    }

    /** What stops the run, with the row numbers the presenter sees (starting at 1); empty when it can run. */
    public List<String> problems() {
        if (loans.isEmpty()) return List.of("Add at least one loan.");
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < loans.size(); i++) {
            int row = i + 1;
            loans.get(i).problems().forEach(problem -> problems.add("Row " + row + ": " + problem));
        }
        return problems;
    }

    /** Only for a form with no {@link #problems()}. */
    public List<Candidate> candidates() {
        return loans.stream().map(LoanEntry::toCandidate).toList();
    }
}
