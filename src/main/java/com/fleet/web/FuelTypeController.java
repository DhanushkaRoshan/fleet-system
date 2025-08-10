package com.fleet.web;

import com.fleet.domain.FuelType;
import com.fleet.dto.FuelTypeForm;
import com.fleet.service.FuelTypeService;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.PageSupport;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/fuel-types")
public class FuelTypeController {

    private final FuelTypeService fuelTypeService;

    public FuelTypeController(FuelTypeService fuelTypeService) {
        this.fuelTypeService = fuelTypeService;
    }

    @ModelAttribute("active")
    String active() {
        return "fuel";
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
                       Model model) {
        Page<FuelType> page = fuelTypeService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "fuel/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new FuelTypeForm());
        return "fuel/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", FuelTypeForm.from(fuelTypeService.get(id)));
        model.addAttribute("history", fuelTypeService.priceHistory(id));
        return "fuel/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") FuelTypeForm form,
                       BindingResult binding,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "fuel/form";
        }
        try {
            FuelType saved = fuelTypeService.save(form);
            flash.addFlashAttribute("successMessage", saved.getName() + " saved");
            return "redirect:/fuel-types";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            return "fuel/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        fuelTypeService.delete(id);
        flash.addFlashAttribute("successMessage", "Fuel type removed");
        return "redirect:/fuel-types";
    }
}
