package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.simulation.LoanForm;
import com.closepf.comms.frontend.simulation.Simulation;
import com.closepf.comms.strategy.StrategyBook;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The simulation page. The loans are a form the browser owns: add, remove and run each post the whole form, and the
 * answer is the part of the page that changed. Nothing about the loans is kept on the server; the strategies to run
 * are the configured ones.
 */
@Controller
class SimulationController {

    private final Simulation simulation;
    private final StrategyBook book;
    private final FrontendSettings settings;
    private final Clock clock;

    SimulationController(Simulation simulation, StrategyBook book, FrontendSettings settings, Clock clock) {
        this.simulation = simulation;
        this.book = book;
        this.settings = settings;
        this.clock = clock;
    }

    @GetMapping("/simulation")
    String page(Model model) {
        model.addAttribute("loanForm", LoanForm.from(settings.sampleLoans()));
        model.addAttribute("today", LocalDate.now(clock));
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

    /** Answers the Run button: the result, or what is wrong with the loans. */
    @PostMapping("/simulation/run")
    String run(LoanForm loanForm, Model model) {
        if (!loanForm.problems().isEmpty()) {
            model.addAttribute("problems", loanForm.problems());
            return "simulation :: problems";
        }
        model.addAttribute("result", simulation.run(book, loanForm.candidates(), LocalDate.now(clock)));
        return "simulation :: result";
    }
}
