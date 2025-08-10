package com.fleet.web;

import com.fleet.config.FleetUserDetails;
import com.fleet.dto.LookupForm;
import com.fleet.dto.OrganizationForm;
import com.fleet.dto.PasswordChangeForm;
import com.fleet.service.ActivityLogService;
import com.fleet.service.LookupService;
import com.fleet.service.SettingsService;
import com.fleet.support.BusinessRuleException;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final SettingsService settingsService;
    private final LookupService lookupService;
    private final ActivityLogService activityLogService;

    public SettingsController(SettingsService settingsService,
                              LookupService lookupService,
                              ActivityLogService activityLogService) {
        this.settingsService = settingsService;
        this.lookupService = lookupService;
        this.activityLogService = activityLogService;
    }

    @ModelAttribute("active")
    String active() {
        return "settings";
    }

    @GetMapping
    public String organization(Model model) {
        model.addAttribute("form", OrganizationForm.from(settingsService.organization()));
        return "settings/organization";
    }

    @PostMapping("/organization")
    public String saveOrganization(@Valid @ModelAttribute("form") OrganizationForm form,
                                   BindingResult binding,
                                   RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "settings/organization";
        }
        settingsService.saveOrganization(form);
        flash.addFlashAttribute("successMessage", "Company details updated");
        return "redirect:/settings";
    }

    @GetMapping("/reference-data")
    public String referenceData(Model model) {
        model.addAttribute("categories", lookupService.allCategories());
        model.addAttribute("brands", lookupService.allBrands());
        model.addAttribute("categoryForm", new LookupForm());
        model.addAttribute("brandForm", new LookupForm());
        return "settings/reference-data";
    }

    @PostMapping("/categories")
    public String saveCategory(@Valid @ModelAttribute("categoryForm") LookupForm form,
                               BindingResult binding,
                               RedirectAttributes flash) {
        return saveLookup(binding, flash, () -> lookupService.saveCategory(form), "Category saved");
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes flash) {
        lookupService.deleteCategory(id);
        flash.addFlashAttribute("successMessage", "Category removed");
        return "redirect:/settings/reference-data";
    }

    @PostMapping("/brands")
    public String saveBrand(@Valid @ModelAttribute("brandForm") LookupForm form,
                            BindingResult binding,
                            RedirectAttributes flash) {
        return saveLookup(binding, flash, () -> lookupService.saveBrand(form), "Brand saved");
    }

    @PostMapping("/brands/{id}/delete")
    public String deleteBrand(@PathVariable Long id, RedirectAttributes flash) {
        lookupService.deleteBrand(id);
        flash.addFlashAttribute("successMessage", "Brand removed");
        return "redirect:/settings/reference-data";
    }

    @GetMapping("/password")
    public String passwordForm(Model model) {
        model.addAttribute("form", new PasswordChangeForm());
        return "settings/password";
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("form") PasswordChangeForm form,
                                 BindingResult binding,
                                 @AuthenticationPrincipal FleetUserDetails user,
                                 RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "settings/password";
        }
        try {
            settingsService.changePassword(user.getUsername(), form);
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            return "settings/password";
        }
        flash.addFlashAttribute("successMessage", "Password changed");
        return "redirect:/settings/password";
    }

    @GetMapping("/activity")
    public String activity(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("entries", activityLogService.recent(PageRequest.of(page, 30)));
        return "settings/activity";
    }

    private String saveLookup(BindingResult binding, RedirectAttributes flash,
                              Runnable action, String message) {
        if (binding.hasErrors()) {
            flash.addFlashAttribute("errorMessage", "Name is required");
            return "redirect:/settings/reference-data";
        }
        try {
            action.run();
            flash.addFlashAttribute("successMessage", message);
        } catch (BusinessRuleException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/settings/reference-data";
    }
}
