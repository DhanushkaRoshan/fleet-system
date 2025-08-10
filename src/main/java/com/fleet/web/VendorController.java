package com.fleet.web;

import com.fleet.domain.Vendor;
import com.fleet.dto.VendorForm;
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
@RequestMapping("/vendors")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @ModelAttribute("active")
    String active() {
        return "vendors";
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
                       Model model) {
        Page<Vendor> page = vendorService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "vendors/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new VendorForm());
        return "vendors/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", VendorForm.from(vendorService.get(id)));
        return "vendors/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") VendorForm form,
                       BindingResult binding,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "vendors/form";
        }
        try {
            Vendor saved = vendorService.save(form);
            flash.addFlashAttribute("successMessage", saved.getName() + " saved");
            return "redirect:/vendors";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            return "vendors/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        vendorService.delete(id);
        flash.addFlashAttribute("successMessage", "Vendor removed");
        return "redirect:/vendors";
    }
}
