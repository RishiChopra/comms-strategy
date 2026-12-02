package com.closepf.comms.frontend.web;

import com.closepf.comms.frontend.config.FrontendSettings;
import com.closepf.comms.frontend.edit.EditedStrategies;
import com.closepf.comms.frontend.edit.StrategyDraft;
import com.closepf.comms.frontend.edit.StrategyEdits;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.StrategyBook;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * The strategy page: every strategy of the process with its timeline, and the day, channel and template of each
 * communication can be edited. Every change posts the form and the answer is the redrawn list, checked by the real rules.
 */
@Controller
class StrategyController {

    private final StrategyBook book;
    private final StrategyDraft draft;
    private final FrontendSettings settings;

    StrategyController(StrategyBook book, StrategyDraft draft, FrontendSettings settings) {
        this.book = book;
        this.draft = draft;
        this.settings = settings;
    }

    @GetMapping({"/", "/strategies"})
    String strategies(Model model) {
        model.addAttribute("notice", settings.notice());
        showStrategies(model);
        return "strategies";
    }

    @PostMapping("/strategies/edit")
    String edit(StrategyEdits edits, Model model) {
        draft.replace(edits);
        showStrategies(model);
        return "strategies :: list";
    }

    /** The plus button of a card: keeps what was typed and adds the next communication to that strategy (positions start at 0). */
    @PostMapping("/strategies/{strategy}/communications/add")
    String addCommunication(@PathVariable int strategy, StrategyEdits edits, Model model) {
        draft.addCommunication(book, edits, strategy);
        showStrategies(model);
        return "strategies :: list";
    }

    /** The minus button of a row: keeps what was typed and removes that communication (both positions start at 0). */
    @PostMapping("/strategies/{strategy}/communications/{step}/remove")
    String removeCommunication(@PathVariable int strategy, @PathVariable int step, StrategyEdits edits, Model model) {
        draft.removeCommunication(book, edits, strategy, step);
        showStrategies(model);
        return "strategies :: list";
    }

    @PostMapping("/strategies/reset")
    String reset(Model model) {
        draft.reset();
        showStrategies(model);
        return "strategies :: list";
    }

    private void showStrategies(Model model) {
        EditedStrategies current = draft.current(book);
        model.addAttribute("strategies", current.strategies());
        model.addAttribute("changed", current.changed());
        model.addAttribute("channels", Channel.values());
    }
}
