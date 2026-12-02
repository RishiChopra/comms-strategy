package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.simulation.SampleLoan;
import com.closepf.comms.frontend.simulation.Simulation;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

/** The simulation page: the sample loans, and a Run button that shows what the eligibility run does with them. */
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
        model.addAttribute("notice", settings.notice());
        model.addAttribute("sampleLoans", settings.sampleLoans());
        model.addAttribute("today", LocalDate.now(clock));
        return "simulation";
    }

    /** Answers the Run button with just the result, which htmx puts into the page. */
    @PostMapping("/simulation/run")
    String run(Model model) {
        List<SampleLoan> loans = settings.sampleLoans();
        model.addAttribute("result", simulation.run(loans.stream().map(SampleLoan::toCandidate).toList(), LocalDate.now(clock)));
        return "simulation :: result";
    }
}
