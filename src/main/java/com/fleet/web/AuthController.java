package com.fleet.web;

import com.fleet.dto.ForgotPasswordForm;
import com.fleet.dto.ResetPasswordForm;
import com.fleet.service.PasswordResetService;
import com.fleet.support.BusinessRuleException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final PasswordResetService passwordResetService;

    public AuthController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordForm(Model model) {
        model.addAttribute("form", new ForgotPasswordForm());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String requestReset(@Valid @ModelAttribute("form") ForgotPasswordForm form,
                               BindingResult binding,
                               HttpServletRequest request,
                               RedirectAttributes flash) {
        if (binding.hasErrors()) {
            return "auth/forgot-password";
        }
        passwordResetService.requestReset(form.getIdentifier().trim(), baseUrl(request));
        // Deliberately the same message whether or not the account exists.
        flash.addFlashAttribute("successMessage",
                "If that account exists and has an email address on file, a reset link is on its way.");
        return "redirect:/login";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam String token, Model model) {
        if (!passwordResetService.isTokenValid(token)) {
            model.addAttribute("status", 400);
            model.addAttribute("title", "Reset link is no longer valid");
            model.addAttribute("message", "Request a new link from the sign-in page.");
            return "error/generic";
        }
        ResetPasswordForm form = new ResetPasswordForm();
        form.setToken(token);
        model.addAttribute("form", form);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String completeReset(@Valid @ModelAttribute("form") ResetPasswordForm form,
                                BindingResult binding,
                                RedirectAttributes flash) {
        if (!form.passwordsMatch()) {
            binding.rejectValue("confirmPassword", "mismatch", "The two passwords do not match");
        }
        if (binding.hasErrors()) {
            return "auth/reset-password";
        }
        try {
            passwordResetService.completeReset(form.getToken(), form.getNewPassword());
        } catch (BusinessRuleException e) {
            binding.rejectValue("token", "invalid", e.getMessage());
            return "auth/reset-password";
        }
        flash.addFlashAttribute("successMessage", "Your password has been changed. Sign in with it now.");
        return "redirect:/login";
    }

    private static String baseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        return scheme + "://" + host + (defaultPort ? "" : ":" + port) + request.getContextPath();
    }
}
