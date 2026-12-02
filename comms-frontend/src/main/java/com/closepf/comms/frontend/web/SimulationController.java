package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.simulation.LoanForm;
import com.closepf.comms.frontend.simulation.Simulation;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The simulation page. The loans are a form the browser owns: add, remove and run each post the whole form, and the
 * answer is the part of the page that changed. Nothing is kept on the server.
 */
@Controller
class SimulationController {

    private final Simulation simulation;
    private final FrontendSettings settings;
    private final Clock clock;

    SimulationController(Simulation simulation, FrontendSettings settings, Clock clock) {
        this.simulation = simulation;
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
        List<String> problems = loanForm.problems();
        if (!problems.isEmpty()) {
            model.addAttribute("problems", problems);
            return "simulation :: problems";
        }
        model.addAttribute("result", simulation.run(loanForm.candidates(), LocalDate.now(clock)));
        return "simulation :: result";
    }
}
