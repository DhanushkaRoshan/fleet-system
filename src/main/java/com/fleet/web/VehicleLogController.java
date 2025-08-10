package com.fleet.web;

import com.fleet.domain.VehicleLog;
import com.fleet.domain.VehicleLogType;
import com.fleet.dto.VehicleLogForm;
import com.fleet.service.EmployeeService;
import com.fleet.service.VehicleLogService;
import com.fleet.service.VehicleService;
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
@RequestMapping("/vehicle-logs")
public class VehicleLogController {

    private final VehicleLogService vehicleLogService;
    private final VehicleService vehicleService;
    private final EmployeeService employeeService;

    public VehicleLogController(VehicleLogService vehicleLogService,
                                VehicleService vehicleService,
                                EmployeeService employeeService) {
        this.vehicleLogService = vehicleLogService;
        this.vehicleService = vehicleService;
        this.employeeService = employeeService;
    }

    @ModelAttribute("active")
    String active() {
        return "logs";
    }

    @ModelAttribute("logTypes")
    VehicleLogType[] logTypes() {
        return VehicleLogType.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "loggedAt", direction = Sort.Direction.DESC) Pageable pageable,
                       Model model) {
        Page<VehicleLog> page = vehicleLogService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "logs/list";
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) Long vehicleId, Model model) {
        VehicleLogForm form = new VehicleLogForm();
        form.setVehicleId(vehicleId);
        model.addAttribute("form", form);
        addLookups(model);
        return "logs/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", VehicleLogForm.from(vehicleLogService.get(id)));
        addLookups(model);
        return "logs/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") VehicleLogForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            addLookups(model);
            return "logs/form";
        }
        vehicleLogService.save(form);
        flash.addFlashAttribute("successMessage", "Log entry saved");
        return "redirect:/vehicle-logs";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        vehicleLogService.delete(id);
        flash.addFlashAttribute("successMessage", "Log entry removed");
        return "redirect:/vehicle-logs";
    }

    private void addLookups(Model model) {
        model.addAttribute("vehicles", vehicleService.activeVehicles());
        model.addAttribute("drivers", employeeService.activeEmployees());
    }
}
