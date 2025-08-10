package com.fleet.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Container-level errors (404s on unmapped URLs, 403s) rendered in the app's own shell. */
@Controller
public class AppErrorController implements ErrorController {

    @RequestMapping("/error")
    public String error(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int code = status == null ? 500 : Integer.parseInt(status.toString());
        model.addAttribute("status", code);
        model.addAttribute("title", switch (code) {
            case 400 -> "Bad request";
            case 403 -> "You do not have access to that";
            case 404 -> "Page not found";
            default -> "Something went wrong";
        });
        model.addAttribute("message", code == 404
                ? "The page you asked for does not exist."
                : "Try again, or head back to the dashboard.");
        return "error/generic";
    }

    @GetMapping("/error/403")
    public String forbidden(Model model) {
        model.addAttribute("status", 403);
        model.addAttribute("title", "You do not have access to that");
        model.addAttribute("message", "Ask an administrator if you need this area.");
        return "error/generic";
    }
}
