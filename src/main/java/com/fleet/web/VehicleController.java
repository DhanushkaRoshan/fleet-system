package com.fleet.web;

import com.fleet.domain.DocumentOwnerType;
import com.fleet.domain.Vehicle;
import com.fleet.dto.VehicleForm;
import com.fleet.service.DocumentService;
import com.fleet.service.FuelTypeService;
import com.fleet.service.LookupService;
import com.fleet.service.MaintenanceService;
import com.fleet.service.VehicleLogService;
import com.fleet.service.VehicleService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;
    private final LookupService lookupService;
    private final FuelTypeService fuelTypeService;
    private final MaintenanceService maintenanceService;
    private final VehicleLogService vehicleLogService;
    private final DocumentService documentService;

    public VehicleController(VehicleService vehicleService,
                             LookupService lookupService,
                             FuelTypeService fuelTypeService,
                             MaintenanceService maintenanceService,
                             VehicleLogService vehicleLogService,
                             DocumentService documentService) {
        this.vehicleService = vehicleService;
        this.lookupService = lookupService;
        this.fuelTypeService = fuelTypeService;
        this.maintenanceService = maintenanceService;
        this.vehicleLogService = vehicleLogService;
        this.documentService = documentService;
    }

    @ModelAttribute("active")
    String active() {
        return "vehicles";
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "registrationNumber", direction = Sort.Direction.ASC)
                       Pageable pageable,
                       Model model) {
        Page<Vehicle> page = vehicleService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "vehicles/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new VehicleForm());
        addLookups(model);
        return "vehicles/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", VehicleForm.from(vehicleService.get(id)));
        addLookups(model);
        return "vehicles/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") VehicleForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            addLookups(model);
            return "vehicles/form";
        }
        try {
            Vehicle saved = vehicleService.save(form);
            flash.addFlashAttribute("successMessage", "Vehicle " + saved.getRegistrationNumber() + " saved");
            return "redirect:/vehicles/" + saved.getId();
        } catch (BusinessRuleException e) {
            rejectOrGlobal(binding, e);
            addLookups(model);
            return "vehicles/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Vehicle vehicle = vehicleService.getForDetail(id);
        model.addAttribute("vehicle", vehicle);
        model.addAttribute("maintenance", maintenanceService.forVehicle(id));
        model.addAttribute("logs", vehicleLogService.forVehicle(id));
        model.addAttribute("documents", documentService.forOwner(DocumentOwnerType.VEHICLE, id));
        return "vehicles/detail";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        vehicleService.delete(id);
        flash.addFlashAttribute("successMessage", "Vehicle removed");
        return "redirect:/vehicles";
    }

    @PostMapping("/{id}/documents")
    public String uploadDocument(@PathVariable Long id,
                                 @RequestParam("file") MultipartFile file,
                                 RedirectAttributes flash) {
        documentService.upload(DocumentOwnerType.VEHICLE, id, file);
        flash.addFlashAttribute("successMessage", "Document uploaded");
        return "redirect:/vehicles/" + id;
    }

    private void addLookups(Model model) {
        model.addAttribute("categories", lookupService.activeCategories());
        model.addAttribute("fuelTypes", fuelTypeService.activeFuelTypes());
    }

    static void rejectOrGlobal(BindingResult binding, BusinessRuleException e) {
        if (e.hasField()) {
            binding.rejectValue(e.getField(), "invalid", e.getMessage());
        } else {
            binding.reject("invalid", e.getMessage());
        }
    }
}
