package com.fleet.web;

import com.fleet.domain.Employee;
import com.fleet.domain.Gender;
import com.fleet.domain.UserRole;
import com.fleet.dto.EmployeeForm;
import com.fleet.service.EmployeeService;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.PageSupport;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.Duration;

@Controller
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @ModelAttribute("active")
    String active() {
        return "employees";
    }

    @ModelAttribute("roles")
    UserRole[] roles() {
        return UserRole.values();
    }

    @ModelAttribute("genders")
    Gender[] genders() {
        return Gender.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @PageableDefault(size = 12, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
                       Model model) {
        Page<Employee> page = employeeService.search(q, pageable);
        model.addAttribute("page", page);
        model.addAttribute("pageWindow", PageSupport.windowFor(page, 7));
        model.addAttribute("q", q);
        return "employees/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new EmployeeForm());
        return "employees/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", EmployeeForm.from(employeeService.get(id)));
        model.addAttribute("employeeId", id);
        return "employees/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") EmployeeForm form,
                       BindingResult binding,
                       @RequestParam(value = "photo", required = false) MultipartFile photo,
                       RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "employees/form";
        }
        try {
            Employee saved = employeeService.save(form, photo);
            flash.addFlashAttribute("successMessage", saved.getName() + " saved");
            return "redirect:/employees";
        } catch (BusinessRuleException e) {
            VehicleController.rejectOrGlobal(binding, e);
            return "employees/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            employeeService.delete(id);
            flash.addFlashAttribute("successMessage", "Employee removed");
        } catch (BusinessRuleException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/employees";
    }

    @GetMapping("/{id}/photo")
    @ResponseBody
    public ResponseEntity<byte[]> photo(@PathVariable Long id) {
        Employee employee = employeeService.get(id);
        byte[] data = employee.getPhoto();
        if (data == null || data.length == 0) {
            return ResponseEntity.notFound().build();
        }
        MediaType type = employee.getPhotoContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(employee.getPhotoContentType());
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .body(data);
    }
}
