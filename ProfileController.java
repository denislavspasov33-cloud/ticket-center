package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.component.AppUserPrincipal;
import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.PasswordForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.ProfileForm;
import bg.tu_varna.sit.ticket_center.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String show(@AuthenticationPrincipal AppUserPrincipal actor, Model model) {
        if (!actor.isAdmin()) {
            model.addAttribute("form", AdminController.toForm(userService.getClient(actor.getId())));
        }
        return showPage(actor, model);
    }

    @PostMapping
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult errors,
                         @AuthenticationPrincipal AppUserPrincipal actor, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                userService.updateOwnProfile(form, actor);
                Flash.success(redirect, "Профилът е запазен.");
                return "redirect:/profile";
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        return showPage(actor, model);
    }

    @PostMapping("/password")
    public String changePassword(@Valid PasswordForm form, BindingResult errors,
                                 @AuthenticationPrincipal AppUserPrincipal actor, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            Flash.error(redirect, errors.getAllErrors().getFirst().getDefaultMessage());
        } else {
            Flash.run(redirect, "Паролата е сменена.", () -> userService.changeOwnPassword(form, actor));
        }
        return "redirect:/profile";
    }

    private String showPage(AppUserPrincipal actor, Model model) {
        if (actor.isDistributor()) {
            model.addAttribute("rating", userService.getDistributor(actor.getId()).rating());
            model.addAttribute("ratings", userService.findRatings(actor.getId()));
        }
        return "profile";
    }
}
