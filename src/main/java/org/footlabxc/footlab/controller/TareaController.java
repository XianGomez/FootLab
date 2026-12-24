package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.Tarea;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.TareaRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/entrenador/tareas")
public class TareaController {

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;

    public TareaController(TareaRepository tareaRepository, UsuarioRepository usuarioRepository) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String miBiblioteca(Authentication auth, Model model) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        List<Tarea> misTareas = List.of();
        if (entrenador != null) {
            misTareas = tareaRepository.findByCreadorId(entrenador.getId());
        }

        model.addAttribute("tareas", misTareas);
        model.addAttribute("dificultades", Dificultad.values());
        return "entrenador/tareas";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("dificultades", Dificultad.values());
        return "entrenador/tarea-nueva";
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String crear(@RequestParam String titulo,
                        @RequestParam int jugadores,
                        @RequestParam String objectivos,
                        @RequestParam String descripcion,
                        @RequestParam Dificultad dificultad,
                        @RequestParam(value = "imagen", required = false) MultipartFile imagen,
                        Authentication auth,
                        RedirectAttributes redirectAttributes) {
        Usuario creador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        if (creador == null) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado.");
            return "redirect:/entrenador/tareas/nueva";
        }

        Tarea tarea = new Tarea();
        tarea.setTitulo(titulo.trim());
        tarea.setJugadores(jugadores);
        tarea.setObjectivos(objectivos.trim());
        tarea.setDescripcion(descripcion.trim());
        tarea.setDificultad(dificultad);
        tarea.setCreador(creador);
        tarea.setPublicada(false);

        if (imagen != null && !imagen.isEmpty()) {
            String contentType = imagen.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                redirectAttributes.addFlashAttribute("error", "El archivo debe ser una imagen.");
                return "redirect:/entrenador/tareas/nueva";
            }
            try {
                tarea.setImagen(imagen.getBytes());
                tarea.setImagenContentType(contentType);
            } catch (IOException ex) {
                redirectAttributes.addFlashAttribute("error", "No se pudo leer la imagen.");
                return "redirect:/entrenador/tareas/nueva";
            }
        }

        tareaRepository.save(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea guardada en tu biblioteca privada.");
        return "redirect:/entrenador/tareas";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           Authentication auth,
                           RedirectAttributes redirectAttributes) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        Tarea tarea = tareaRepository.findById(id).orElse(null);

        if (tarea == null) {
            redirectAttributes.addFlashAttribute("error", "La tarea no existe.");
            return "redirect:/entrenador/tareas";
        }

        if (entrenador == null || tarea.getCreador() == null
                || !tarea.getCreador().getId().equals(entrenador.getId())) {
            redirectAttributes.addFlashAttribute("error", "No puedes eliminar una tarea que no es tuya.");
            return "redirect:/entrenador/tareas";
        }

        tareaRepository.delete(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea eliminada de tu biblioteca privada.");
        return "redirect:/entrenador/tareas";
    }

    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> verImagen(@PathVariable Long id, Authentication auth) {
        Usuario entrenador = usuarioRepository.findByUsername(auth.getName()).orElse(null);
        Tarea tarea = tareaRepository.findById(id).orElse(null);

        if (tarea == null || entrenador == null || tarea.getCreador() == null
                || !tarea.getCreador().getId().equals(entrenador.getId())
                || tarea.getImagen() == null || tarea.getImagen().length == 0) {
            return ResponseEntity.notFound().build();
        }

        String contentType = tarea.getImagenContentType();
        MediaType mediaType = (contentType != null && !contentType.isBlank())
                ? MediaType.parseMediaType(contentType)
                : MediaType.APPLICATION_OCTET_STREAM;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(tarea.getImagen());
    }
}