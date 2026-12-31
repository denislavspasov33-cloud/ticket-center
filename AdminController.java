package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import bg.tu_varna.sit.ticket_center.model.dto.request.CreateClientForm;
import bg.tu_varna.sit.ticket_center.model.dto.request.ProfileForm;
import bg.tu_varna.sit.ticket_center.model.dto.response.ClientResponse;
import bg.tu_varna.sit.ticket_center.model.enums.Role;
import bg.tu_varna.sit.ticket_center.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("organizers", userService.findOrganizers());
        model.addAttribute("distributors", userService.findDistributors());
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String newUser(@RequestParam Role role, Model model) {
        CreateClientForm form = new CreateClientForm();
        form.setRole(role);
        model.addAttribute("form", form);
        return "admin/user-new";
    }

    @PostMapping("/users/new")
    public String createUser(@Valid @ModelAttribute("form") CreateClientForm form, BindingResult errors,
                             RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                ClientResponse created = userService.createClient(form);
                Flash.success(redirect, "Профилът „%s“ е създаден.".formatted(created.username()));
                return "redirect:/admin/users";
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        return "admin/user-new";
    }

    @GetMapping("/users/{id}")
    public String editUser(@PathVariable Long id, Model model) {
        ClientResponse client = userService.getClient(id);
        model.addAttribute("client", client);
        model.addAttribute("form", toForm(client));
        return "admin/user-edit";
    }

    @PostMapping("/users/{id}")
    public String updateUser(@PathVariable Long id, @Valid @ModelAttribute("form") ProfileForm form,
                             BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                userService.updateClient(id, form);
                Flash.success(redirect, "Промените са запазени.");
                return "redirect:/admin/users";
            } catch (BusinessRuleException e) {
                errors.reject("business", e.getMessage());
            }
        }
        model.addAttribute("client", userService.getClient(id));
        return "admin/user-edit";
    }

    @PostMapping("/users/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean value, RedirectAttributes redirect) {
        userService.setEnabled(id, value);
        Flash.success(redirect, value ? "Профилът е активиран." : "Профилът е деактивиран.");
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/users/{id}/password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword, RedirectAttributes redirect) {
        if (newPassword.length() < 8 || newPassword.length() > 72) {
            Flash.error(redirect, "Паролата е между 8 и 72 знака.");
        } else {
            userService.resetPassword(id, newPassword);
            Flash.success(redirect, "Паролата е сменена.");
        }
        return "redirect:/admin/users/" + id;
    }

    static ProfileForm toForm(ClientResponse client) {
        ProfileForm form = new ProfileForm();
        form.setFullName(client.fullName());
        form.setEmail(client.email());
        form.setPhone(client.phone());
        form.setCompanyName(client.companyName());
        form.setEik(client.eik());
        form.setCity(client.city());
        form.setDescription(client.description());
        form.setHonorariumPercent(client.honorariumPercent());
        return form;
    }
}
