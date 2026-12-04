package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.simulation.LoanForm;
import com.closepf.comms.frontend.simulation.Simulation;
import com.closepf.comms.frontend.simulation.StrategiesToTry;
import com.closepf.comms.frontend.simulation.TypedStrategy;
import com.closepf.comms.frontend.view.StrategyCards;
import com.closepf.comms.strategy.StrategyBook;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The simulation page. The loans are a form the browser owns: add, remove and run each post the whole form, and the
 * answer is the part of the page that changed. The trial strategy is a form the same way. Nothing is kept on the
 * server; a run uses the configured strategies plus the trial one when it was typed.
 */
@Controller
class SimulationController {

    private final Simulation simulation;
    private final StrategyBook book;
    private final FrontendSettings settings;

    SimulationController(Simulation simulation, StrategyBook book, FrontendSettings settings) {
        this.simulation = simulation;
        this.book = book;
        this.settings = settings;
    }

    @GetMapping("/simulation")
    String page(Model model) {
        model.addAttribute("loanForm", LoanForm.from(settings.sampleLoans()));
        showTrial(TypedStrategy.blank(), model);
        return "simulation";
    }

    @PostMapping("/simulation/loans/add")
    String addLoan(LoanForm loanForm, Model model) {
        model.addAttribute("loanForm", loanForm.withBlankLoan());
        return "simulation :: loans";
    }

    @PostMapping("/simulation/loans/remove")
    String removeLoan(LoanForm loanForm, @RequestParam int index, Model model) {
        model.addAttribute("loanForm", loanForm.without(index));
        return "simulation :: loans";
    }

    @PostMapping("/simulation/trial/steps/add")
    String addTrialStep(TypedStrategy trial, Model model) {
        showTrial(trial.withBlankStep(), model);
        return "simulation :: trial";
    }

    @PostMapping("/simulation/trial/steps/remove")
    String removeTrialStep(TypedStrategy trial, @RequestParam int index, Model model) {
        showTrial(trial.withoutStep(index), model);
        return "simulation :: trial";
    }

    /** Answers a change to the trial strategy with how it would look, or what is still wrong with it. */
    @PostMapping("/simulation/trial/preview")
    String previewTrial(TypedStrategy trial, Model model) {
        showTrial(trial, model);
        return "simulation :: preview";
    }

    /** Answers the Run button: the result, or what is wrong with the loans or the trial strategy. */
    @PostMapping("/simulation/run")
    String run(LoanForm loanForm, TypedStrategy trial, Model model) {
        StrategiesToTry toTry = new StrategiesToTry(book, trial);
        List<String> problems = new ArrayList<>(loanForm.problems());
        toTry.problems().forEach(problem -> problems.add("Trial strategy: " + problem));
        if (!problems.isEmpty()) {
            model.addAttribute("problems", problems);
            return "simulation :: problems";
        }
        model.addAttribute("result", simulation.run(toTry.book(), loanForm.candidates()));
        return "simulation :: result";
    }

    private void showTrial(TypedStrategy trial, Model model) {
        StrategiesToTry toTry = new StrategiesToTry(book, trial);
        model.addAttribute("trial", trial);
        model.addAttribute("trialProblems", toTry.problems());
        model.addAttribute("trialCard", toTry.trialStrategy().map(StrategyCards::of).orElse(null));
    }
}
