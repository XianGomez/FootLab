package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.RegistroBorg;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.RegistroBorgRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/jugador/borg")
public class BorgController {
    private UsuarioRepository usuarioRepository;
    private RegistroBorgRepository registroBorgRepository;

    BorgController(UsuarioRepository usuarioRepository, RegistroBorgRepository registroBorgRepository) {
        this.usuarioRepository = usuarioRepository;
        this.registroBorgRepository = registroBorgRepository;
    }

    @GetMapping
    public String formulario() {
        return "jugador/borg";
    }

    @PostMapping
    public String guardar(@RequestParam int carga, @RequestParam boolean disponible,
                          Authentication auth,
                          RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        RegistroBorg registroBorg = new RegistroBorg(usuario, carga, disponible);
        registroBorgRepository.save(registroBorg);
        redirectAttributes.addFlashAttribute("mensaje","Registro guardado correctamente");

        return "redirect:/jugador/borg";
    }
}
