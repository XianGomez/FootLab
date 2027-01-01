package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Categoria;
import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Tarea;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.SesionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    public record TareaResumenDto(
            Long id,
            String titulo,
            String dificultad,
            int jugadores,
            String bloque
    ) {
    }



    public record DetalleSesionDto(
            Long id,
            String titulo,
            String fecha,
            String horaInicio,
            String categoria,
            String notas,
            List<TareaResumenDto> tareas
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

    @GetMapping("/sesiones/{sesionId}/detalle")
    @ResponseBody
    @Transactional(readOnly = true)
    public DetalleSesionDto detalleJson(@PathVariable Long sesionId, Authentication auth) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Sesion sesion = sesionService.obtenerSesionDelClub(sesionId, entrenador.getClub().getId());

        List<TareaResumenDto> tareas = new ArrayList<>();
        List<Tarea> asignadas = sesion.getTareas();
        for (int i = 0; i < asignadas.size(); i++) {
            Tarea t = asignadas.get(i);
            tareas.add(new TareaResumenDto(
                    t.getId(),
                    t.getTitulo(),
                    t.getDificultad() != null ? t.getDificultad().name() : "",
                    t.getJugadores(),
                    sesion.getBloque(t)
            ));
        }

        return new DetalleSesionDto(
                sesion.getId(),
                sesion.getTitulo(),
                sesion.getDiaEntrenamiento().getFecha().toString(),
                sesion.getHoraInicio() != null ? sesion.getHoraInicio().toString() : "",
                sesion.getDiaEntrenamiento().getCategoria().name(),
                sesion.getNotas(),
                tareas
        );
    }

    @GetMapping("/sesiones/{sesionId}")
    @Transactional(readOnly = true)
    public String verFichaSesion(@PathVariable Long sesionId, Authentication auth, Model model) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Sesion sesion = sesionService.obtenerSesionDelClub(sesionId, entrenador.getClub().getId());
        model.addAttribute("sesion", sesion);
        model.addAttribute("entrenador", entrenador);
        return "entrenamientos/detalle-sesion";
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
        redirectAttributes.addFlashAttribute("mensaje", "Sesión guardada para el " + fecha + ".");
        return "redirect:/hola";
    }

    @PostMapping("/sesiones/{sesionId}/duplicar")
    public String duplicarSesion(@PathVariable Long sesionId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDestino,
                                 Authentication auth,
                                 RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        try {
            sesionService.duplicarSesionEnFecha(sesionId, entrenador.getClub().getId(), entrenador, fechaDestino);
            redirectAttributes.addFlashAttribute("mensaje", "Sesión duplicada para el " + fechaDestino + ".");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/hola";
    }

    @PostMapping("/sesiones/{sesionId}/eliminar")
    public String eliminarSesion(@PathVariable Long sesionId,
                                 Authentication auth,
                                 RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        try {
            sesionService.eliminarSesion(sesionId, entrenador.getClub().getId());
            redirectAttributes.addFlashAttribute("mensaje", "Sesión eliminada.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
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
            redirectAttributes.addFlashAttribute("mensaje", "Tarea añadida a la sesión.");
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
            redirectAttributes.addFlashAttribute("mensaje", "Tarea quitada de la sesión.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/hola";
    }

    @PostMapping("/sesiones/{sesionId}/editar")
    public String editarSesion(@PathVariable Long sesionId,
                               @RequestParam String titulo,
                               @RequestParam(required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
                               @RequestParam(required = false) String notas,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        try {
            sesionService.actualizarSesion(sesionId, entrenador.getClub().getId(),
                    titulo, horaInicio, notas);
            redirectAttributes.addFlashAttribute("mensaje", "Sesión actualizada.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/entrenador/calendario/sesiones/" + sesionId;
    }
}