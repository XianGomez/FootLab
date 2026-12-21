package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Club;
import org.footlabxc.footlab.model.EstadoUsuario;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.ClubRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final ClubRepository clubRepository;
    private final UsuarioRepository usuarioRepository;

    public AdminController(ClubRepository clubRepository, UsuarioRepository usuarioRepository) {
        this.clubRepository = clubRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        if (!model.containsAttribute("club")) {
            model.addAttribute("club", new Club());
        }
        model.addAttribute("clubes", clubRepository.findAll());
        model.addAttribute("usuariosPendientes", usuarioRepository.findByEstadoOrderByIdDesc(EstadoUsuario.PENDIENTE));
        return "admin/panel";
    }

    @PostMapping("/clubes")
    public String crearClub(@ModelAttribute Club club, RedirectAttributes redirectAttributes) {
        String nombre = club.getNombre() == null ? "" : club.getNombre().trim();
        if (nombre.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "El nombre del club es obligatorio.");
            return "redirect:/admin/panel";
        }
        if (clubRepository.existsByNombreIgnoreCase(nombre)) {
            redirectAttributes.addFlashAttribute("error", "El club ya existe.");
            return "redirect:/admin/panel";
        }
        club.setNombre(nombre);
        clubRepository.save(club);
        redirectAttributes.addFlashAttribute("exito", "Club creado con éxito.");
        return "redirect:/admin/panel";

    }

    @PostMapping("/usuarios/{id}/aprobar")
    public String aprobarUsuario(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
        }

        usuario.setEstado(EstadoUsuario.ACEPTADO);
        usuarioRepository.save(usuario);
        redirectAttributes.addFlashAttribute("mensaje", "Usuario aceptado");
        return "redirect:/admin/panel";

    }

    @PostMapping("/usuarios/{id}/denegar")
    public String denegarUsuario(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "Uusuario no encontrado.");
        }

        usuario.setEstado(EstadoUsuario.RECHAZADO);
        usuarioRepository.save(usuario);
        redirectAttributes.addFlashAttribute("mensaje", "Usuario rechazado");
        return "redirect:/admin/panel";
    }
}
