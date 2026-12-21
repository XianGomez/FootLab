package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Club;
import org.footlabxc.footlab.model.EstadoUsuario;
import org.footlabxc.footlab.model.Rol;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.ClubRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.UsuarioService;
import org.springframework.data.domain.Example;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class RegisterController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioService usuarioService;
    private final ClubRepository clubRepository;

    public RegisterController(UsuarioRepository usuarioRepository,
                              PasswordEncoder passwordEncoder,
                              UsuarioService usuarioService,
                              ClubRepository clubRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioService = usuarioService;
        this.clubRepository = clubRepository;
    }

    @GetMapping("/register")
    public String mostrarFormularioRegistro(Model model) {
        List<Club> clubesRegistro = clubRepository.findAll().stream()
                        .filter(c -> !"Sistema".equalsIgnoreCase(c.getNombre()))
                        .toList();

        model.addAttribute("usuario", new Usuario());
        model.addAttribute("clubes", clubesRegistro);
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
                                   @RequestParam Long clubId,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {


        Club club = clubRepository.findById(clubId).orElse(null);
        if (club == null) {
            model.addAttribute("error", "Selecciona un club válido");
            model.addAttribute("clubes", clubRepository.findAll());
            return "register";
        }

        String usernameGenerado = usuarioService.generarUsernameDisponible(
                usuario.getNombre(),
                usuario.getApellidos(),
                club.getNombre()
        );

        usuario.setUsername(usernameGenerado);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        usuario.setClub(club);
        usuario.setEstado(EstadoUsuario.PENDIENTE);
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("usernameGenerado", usernameGenerado);
        return "redirect:/login?registered=true";
    }
}