package com.fleet.web;

import com.fleet.domain.Maintenance;
import com.fleet.domain.MaintenanceType;
import com.fleet.dto.MaintenanceForm;
import com.fleet.service.AccessoryService;
import com.fleet.service.MaintenanceService;
import com.fleet.service.VehicleService;
import com.fleet.service.VendorService;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.PageSupport;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/maintenance")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;
    private final AccessoryService accessoryService;
    private final VendorService vendorService;

    public MaintenanceController(MaintenanceService maintenanceService,
                                 VehicleService vehicleService,
                                 AccessoryService accessoryService,
                                 VendorService vendorService) {
        this.maintenanceService = maintenanceService;
        this.vehicleService = vehicleService;
        this.accessoryService = accessoryService;
        this.vendorService = vendorService;
    }

    @ModelAttribute("active")
    String active() {
        return "maintenance";
    }

    @ModelAttribute("types")
    MaintenanceType[] types() {
        return MaintenanceType.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) MaintenanceType type,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @PageableDefault(size = 12, sort = "performedOn", direction = Sort.Direction.DESC)
                       Pageable pageable,
                       Model model) {
        Page<Maintenance> page = maintenanceService.search(q, type, from, to, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "maintenance/list";
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) MaintenanceType type,
                             @RequestParam(required = false) Long vehicleId,
                             Model model) {
        MaintenanceForm form = new MaintenanceForm();
        if (type != null) {
            form.setType(type);
        }
        form.setVehicleId(vehicleId);
        model.addAttribute("form", form);
        addLookups(model);
        return "maintenance/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", MaintenanceForm.from(maintenanceService.get(id)));
        addLookups(model);
        return "maintenance/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") MaintenanceForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            addLookups(model);
            return "maintenance/form";
        }
        try {
            Maintenance saved = maintenanceService.save(form);
            flash.addFlashAttribute("successMessage",
                    saved.getType().getLabel() + " record saved for " + saved.getVehicle().getRegistrationNumber());
            return "redirect:/maintenance";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            addLookups(model);
            return "maintenance/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        maintenanceService.delete(id);
        flash.addFlashAttribute("successMessage", "Record removed");
        return "redirect:/maintenance";
    }

    private void addLookups(Model model) {
        model.addAttribute("vehicles", vehicleService.activeVehicles());
        model.addAttribute("accessories", accessoryService.activeAccessories());
        model.addAttribute("vendors", vendorService.activeVendors());
    }
}
