package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.UsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegisterController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioService usuarioService;

    public RegisterController(UsuarioRepository usuarioRepository,
                              PasswordEncoder passwordEncoder,
                              UsuarioService usuarioService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/register")
    public String mostrarFormularioRegistro(Model model) {
        model.addAttribute("usuario", new Usuario());
        return "register";
    }

    @GetMapping("/register/generar-username")
    @ResponseBody
    public String generarUsername(@RequestParam(defaultValue = "") String nombre,
                                  @RequestParam(defaultValue = "") String apellidos,
                                  @RequestParam(defaultValue = "") String club) {
        return usuarioService.generarUsernameDisponible(nombre, apellidos, club);
    }

    @PostMapping("/register")
    public String procesarRegistro(@ModelAttribute Usuario usuario,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        String usernameGenerado = usuarioService.generarUsernameDisponible(
                usuario.getNombre(),
                usuario.getApellidos(),
                usuario.getClub()
        );

        usuario.setUsername(usernameGenerado);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("usernameGenerado", usernameGenerado);
        return "redirect:/login?registered=true";
    }
}