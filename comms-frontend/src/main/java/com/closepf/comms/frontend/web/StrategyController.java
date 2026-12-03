package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.view.StrategyCards;
import com.closepf.comms.strategy.StrategyBook;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The strategy page: every strategy of the process with its communications and a timeline. Read only: it shows the configuration. */
@Controller
class StrategyController {

    private final StrategyBook book;
    private final FrontendSettings settings;

    StrategyController(StrategyBook book, FrontendSettings settings) {
        this.book = book;
        this.settings = settings;
    }

    @GetMapping({"/", "/strategies"})
    String strategies(Model model) {
        model.addAttribute("notice", settings.notice());
        model.addAttribute("cards", StrategyCards.from(book));
        return "strategies";
    }
}
