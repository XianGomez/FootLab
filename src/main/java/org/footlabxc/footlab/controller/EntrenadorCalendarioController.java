package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Categoria;
import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.SesionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/entrenador/calendario")
public class EntrenadorCalendarioController {

    private final UsuarioRepository usuarioRepository;
    private final SesionService sesionService;

    public EntrenadorCalendarioController(UsuarioRepository usuarioRepository,
                                          SesionService sesionService) {
        this.usuarioRepository = usuarioRepository;
        this.sesionService = sesionService;
    }

    public record EventoCalendarioDto(
            Long id,
            String title,
            String start,
            String color
    ) {
    }

    @GetMapping("/eventos")
    @ResponseBody
    public List<EventoCalendarioDto> eventos(Authentication auth) {
        List<EventoCalendarioDto> events = new ArrayList<>();
        if (auth == null) {
            return events;
        }

        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            return events;
        }

        List<Sesion> sesiones = sesionService.listarSesionesDeClub(entrenador.getClub().getId());
        for (int i = 0; i < sesiones.size(); i++) {
            Sesion sesion = sesiones.get(i);
            String title = sesion.getTitulo() + " (" + sesion.getTareas().size() + " tareas)";
            String start = sesion.getDiaEntrenamiento().getFecha().toString();
            if (sesion.getHoraInicio() != null) {
                start = start + "T" + sesion.getHoraInicio().toString();
            }
            events.add(new EventoCalendarioDto(sesion.getId(), title, start, "#0f766e"));
        }
        return events;
    }

    @PostMapping("/sesiones")
    public String crearSesion(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
                              @RequestParam Categoria categoria,
                              @RequestParam String titulo,
                              @RequestParam(required = false) String notas,
                              Authentication auth,
                              RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        sesionService.crearSesionEnFecha(
                entrenador.getClub(),
                entrenador,
                fecha,
                horaInicio,
                categoria,
                titulo,
                notas
        );
        redirectAttributes.addFlashAttribute("mensaje", "Sesion guardada para el " + fecha);
        return "redirect:/hola";
    }

    @PostMapping("/sesiones/{sesionId}/tareas")
    public String asignarTarea(@PathVariable Long sesionId,
                               @RequestParam Long tareaId,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        try {
            sesionService.asignarTarea(sesionId, tareaId, entrenador.getClub().getId());
            redirectAttributes.addFlashAttribute("mensaje", "Tarea anadida a la sesion.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/hola";
    }

    @PostMapping("/sesiones/{sesionId}/tareas/{tareaId}/quitar")
    public String quitarTarea(@PathVariable Long sesionId,
                              @PathVariable Long tareaId,
                              Authentication auth,
                              RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        try {
            sesionService.quitarTarea(sesionId, tareaId, entrenador.getClub().getId());
            redirectAttributes.addFlashAttribute("mensaje", "Tarea quitada de la sesion.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/hola";
    }
}