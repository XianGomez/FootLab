package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.RegistrosJugador;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.RegistrosJugadorRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;

@Controller
@RequestMapping("/jugador")
public class JugadorController {
    private final UsuarioRepository usuarioRepository;
    private final RegistrosJugadorRepository registrosJugadorRepository;

    public JugadorController(UsuarioRepository usuarioRepository,
                             RegistrosJugadorRepository registrosJugadorRepository) {
        this.usuarioRepository = usuarioRepository;
        this.registrosJugadorRepository = registrosJugadorRepository;
    }

    @GetMapping
    public String mostrarPanel() {
        return "jugador/jugador";
    }

    @PostMapping("/registro")
    public String registrar(@RequestParam String momento,
                            @RequestParam String estadoFisico,
                            @RequestParam String estadoAnimico,
                            @RequestParam(required = false) Integer borg,
                            @RequestParam String comentario,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        if ("POST".equals(momento) && (borg == null || borg < 0 || borg > 10)) {
            redirectAttributes.addFlashAttribute("error", "La escala de Borg debe estar entre 0 y 10.");
            return "redirect:/jugador";
        }
        Usuario jugador = usuarioRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado"));

        RegistrosJugador registro = new RegistrosJugador();
        registro.setJugador(jugador);
        registro.setMomento(momento);
        registro.setEstadoFisico(estadoFisico);
        registro.setEstadoAnimico(estadoAnimico);
        registro.setBorg(borg);
        registro.setComentario(comentario);
        registro.setFecha(Instant.now());

        registrosJugadorRepository.save(registro);

        return "redirect:/jugador";
    }


}

