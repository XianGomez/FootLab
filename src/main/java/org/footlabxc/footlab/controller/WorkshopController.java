package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Tarea;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.TareaRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/entrenador/workshop")
public class WorkshopController {

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;

    public WorkshopController(TareaRepository tareaRepository, UsuarioRepository usuarioRepository) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String workShop(Authentication auth, Model model) {
        List<Tarea> tareasPublicadas = tareaRepository.findByPublicadaTrue();
        model.addAttribute("tareasPublicadas", tareasPublicadas);
        model.addAttribute("usuarioId", usuarioRepository.findByUsername(auth.getName()).orElseThrow().getId());
        return "entrenador/workshop";
    }

    @PostMapping("/{id}/importar")
    public String importar(@PathVariable("id") Long id,
                           Authentication auth,
                           RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        Tarea original = tareaRepository.findById(id).orElseThrow();

        if (!original.isPublicada() || original.getCreador().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if(tareaRepository.existsByCreadorIdAndTareaOrigenId(usuario.getId(), id)) {
            redirectAttributes.addFlashAttribute("mensaje", "Ya tienes esta tarea en tu biblioteca!");
            return "redirect:/entrenador/tareas";
        }

        Tarea copia = new Tarea();
        copia.setTitulo(original.getTitulo());
        copia.setJugadores(original.getJugadores());
        copia.setObjectivos(original.getObjectivos());
        copia.setDescripcion(original.getDescripcion());
        copia.setDificultad(original.getDificultad());
        copia.setImagen(original.getImagen());
        copia.setImagenContentType(original.getImagenContentType());
        copia.setCreador(usuario);
        copia.setTareaOrigenId(original.getId());
        tareaRepository.save(copia);

        redirectAttributes.addFlashAttribute("mensaje", "Tarea importada.");
        return "redirect:/entrenador/tareas";


    }
}
