package com.fleet.web;

import com.fleet.domain.Accessory;
import com.fleet.dto.AccessoryForm;
import com.fleet.service.AccessoryService;
import com.fleet.service.LookupService;
import com.fleet.service.VendorService;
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
@RequestMapping("/accessories")
public class AccessoryController {

    private final AccessoryService accessoryService;
    private final LookupService lookupService;
    private final VendorService vendorService;

    public AccessoryController(AccessoryService accessoryService,
                               LookupService lookupService,
                               VendorService vendorService) {
        this.accessoryService = accessoryService;
        this.lookupService = lookupService;
        this.vendorService = vendorService;
    }

    @ModelAttribute("active")
    String active() {
        return "accessories";
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
                       Model model) {
        Page<Accessory> page = accessoryService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "accessories/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new AccessoryForm());
        addLookups(model);
        return "accessories/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", AccessoryForm.from(accessoryService.getWithVendors(id)));
        model.addAttribute("history", accessoryService.priceHistory(id));
        addLookups(model);
        return "accessories/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") AccessoryForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            addLookups(model);
            return "accessories/form";
        }
        try {
            Accessory saved = accessoryService.save(form);
            flash.addFlashAttribute("successMessage", saved.getName() + " saved");
            return "redirect:/accessories";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            addLookups(model);
            return "accessories/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        accessoryService.delete(id);
        flash.addFlashAttribute("successMessage", "Accessory removed");
        return "redirect:/accessories";
    }

    private void addLookups(Model model) {
        model.addAttribute("brands", lookupService.activeBrands());
        model.addAttribute("categories", lookupService.activeCategories());
        model.addAttribute("vendors", vendorService.activeVendors());
    }
}
