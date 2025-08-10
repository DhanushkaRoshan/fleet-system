package com.fleet.web;

import com.fleet.domain.Schedule;
import com.fleet.domain.ScheduleStatus;
import com.fleet.dto.ScheduleForm;
import com.fleet.service.EmployeeService;
import com.fleet.service.ScheduleService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/schedules")
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final VehicleService vehicleService;
    private final EmployeeService employeeService;

    public ScheduleController(ScheduleService scheduleService,
                              VehicleService vehicleService,
                              EmployeeService employeeService) {
        this.scheduleService = scheduleService;
        this.vehicleService = vehicleService;
        this.employeeService = employeeService;
    }

    @ModelAttribute("active")
    String active() {
        return "schedules";
    }

    @ModelAttribute("statuses")
    ScheduleStatus[] statuses() {
        return ScheduleStatus.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) ScheduleStatus status,
                       @PageableDefault(size = 12, sort = "startAt", direction = Sort.Direction.DESC) Pageable pageable,
                       Model model) {
        Page<Schedule> page = scheduleService.search(q, status, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        return "schedules/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ScheduleForm());
        addLookups(model);
        return "schedules/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", ScheduleForm.from(scheduleService.get(id)));
        addLookups(model);
        return "schedules/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") ScheduleForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            addLookups(model);
            return "schedules/form";
        }
        try {
            Schedule saved = scheduleService.save(form);
            flash.addFlashAttribute("successMessage", "Schedule \"" + saved.getTitle() + "\" saved");
            return "redirect:/schedules";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            addLookups(model);
            return "schedules/form";
        }
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ScheduleStatus status,
                               RedirectAttributes flash) {
        scheduleService.updateStatus(id, status);
        flash.addFlashAttribute("successMessage", "Schedule marked " + status.getLabel().toLowerCase());
        return "redirect:/schedules";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        scheduleService.delete(id);
        flash.addFlashAttribute("successMessage", "Schedule removed");
        return "redirect:/schedules";
    }

    private void addLookups(Model model) {
        model.addAttribute("vehicles", vehicleService.activeVehicles());
        model.addAttribute("drivers", employeeService.activeDrivers());
    }
}
