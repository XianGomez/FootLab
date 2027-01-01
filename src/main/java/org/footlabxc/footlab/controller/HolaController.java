package org.footlabxc.footlab.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HolaController {

    @GetMapping("/hola")
    public String hola(Authentication auth, Model model) {
        boolean esEntrenador = false;
        
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            return "redirect:/admin/panel";
        }

        if (auth != null) {
            for (var authority : auth.getAuthorities()) {
                if ("ROLE_ENTRENADOR".equals(authority.getAuthority())) {
                    esEntrenador = true;
                    break;
                }
            }
        }

        model.addAttribute("esEntrenador", esEntrenador);
        return "hola";
    }
}