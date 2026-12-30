package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.EstadoImportacion;
import org.footlabxc.footlab.model.TareaLoteForm;
import org.footlabxc.footlab.model.TareaPdfDraft;
import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.Tarea;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.TareaRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.ImagenHelper;
import org.footlabxc.footlab.service.TareaPdfImportService;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/entrenador/tareas")
public class TareaController {

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TareaPdfImportService tareaPdfImportService;

    public TareaController(TareaRepository tareaRepository,
                           UsuarioRepository usuarioRepository,
                           TareaPdfImportService tareaPdfImportService) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tareaPdfImportService = tareaPdfImportService;
    }

    @GetMapping
    public String biblioteca(Authentication auth, Model model) {
        Usuario entrenador = obtenerUsuarioActual(auth);
        List<Tarea> tareas = tareaRepository.findByCreadorIdOrderByIdDesc(entrenador.getId());
        model.addAttribute("tareas", tareas);
        model.addAttribute("dificultades", Dificultad.values());
        return "entrenador/tareas";
    }

    @GetMapping("/nueva")
    public String nuevaTarea(Model model) {
        model.addAttribute("tarea", new Tarea());
        model.addAttribute("dificultades", Dificultad.values());
        return "entrenador/tarea-nueva";
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public String crearTarea(@ModelAttribute("tarea") Tarea tarea,
                             @RequestParam(value = "imagenArchivo", required = false) MultipartFile imagenArchivo,
                             Authentication auth,
                             RedirectAttributes redirectAttributes) throws IOException {
        Usuario creador = obtenerUsuarioActual(auth);
        tarea.setCreador(creador);
        tarea.setPublicada(false);

        if (imagenArchivo != null && !imagenArchivo.isEmpty()) {
            tarea.setImagen(ImagenHelper.comprimirJpg(imagenArchivo.getBytes()));
            tarea.setImagenContentType("image/jpeg");
        }

        tareaRepository.save(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea guardada en tu biblioteca.");
        return "redirect:/entrenador/tareas";
    }

    @GetMapping("/{id}/editar")
    public String editarTarea(@PathVariable("id") Long id, Authentication auth, Model model) {
        Usuario entrenador = obtenerUsuarioActual(auth);
        Tarea tarea = tareaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));

        if (!tarea.getCreador().getId().equals(entrenador.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para editar esta tarea");
        }

        model.addAttribute("tarea", tarea);
        model.addAttribute("dificultades", Dificultad.values());
        return "entrenador/editar-tarea";
    }

    @PostMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public String actualizarTarea(@PathVariable("id") Long id,
                                  @ModelAttribute("tarea") Tarea formTarea,
                                  @RequestParam(value = "imagenArchivo", required = false) MultipartFile imagenArchivo,
                                  Authentication auth,
                                  RedirectAttributes redirectAttributes) throws IOException {
        Usuario entrenador = obtenerUsuarioActual(auth);
        Tarea tarea = tareaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));

        if (!tarea.getCreador().getId().equals(entrenador.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para editar esta tarea");
        }

        tarea.setTitulo(formTarea.getTitulo());
        tarea.setJugadores(formTarea.getJugadores());
        tarea.setDificultad(formTarea.getDificultad());
        tarea.setObjectivos(formTarea.getObjectivos());
        tarea.setDescripcion(formTarea.getDescripcion());

        if (imagenArchivo != null && !imagenArchivo.isEmpty()) {
            tarea.setImagen(ImagenHelper.comprimirJpg(imagenArchivo.getBytes()));
            tarea.setImagenContentType("image/jpeg");
        }

        tareaRepository.save(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea actualizada.");
        return "redirect:/entrenador/tareas";
    }

    @PostMapping("/{id}/eliminar")
    @Transactional
    public String eliminarTarea(@PathVariable("id") Long id,
                                Authentication auth,
                                RedirectAttributes redirectAttributes) {
        Usuario entrenador = obtenerUsuarioActual(auth);
        Tarea tarea = tareaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));

        if (!tarea.getCreador().getId().equals(entrenador.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para eliminar esta tarea");
        }

        try {
            tareaRepository.delete(tarea);
            tareaRepository.flush();
            redirectAttributes.addFlashAttribute("mensaje", "Tarea eliminada.");
        } catch (ObjectOptimisticLockingFailureException | EmptyResultDataAccessException ex) {
            redirectAttributes.addFlashAttribute("mensaje", "La tarea ya había sido eliminada.");
        }
        return "redirect:/entrenador/tareas";
    }

    @PostMapping("/{id}/publicar")
    public String publicarTarea(@PathVariable("id") Long id, Authentication auth, RedirectAttributes redirectAttributes) {
        Usuario usuario = obtenerUsuarioActual(auth);
        Tarea tarea = tareaRepository.findById(id).orElseThrow();

        if (!tarea.getCreador().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (tarea.isImportada()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        tarea.setPublicada(true);
        tareaRepository.save(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea publicada con éxito.");
        return "redirect:/entrenador/tareas";
    }

    @PostMapping("/{id}/privatizar")
    public String privatizarTarea(@PathVariable("id") Long id, Authentication auth, RedirectAttributes redirectAttributes) {
        Usuario usuario = obtenerUsuarioActual(auth);
        Tarea tarea = tareaRepository.findById(id).orElseThrow();

        if(!tarea.getCreador().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (tarea.isImportada()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        tarea.setPublicada(false);
        tareaRepository.save(tarea);
        redirectAttributes.addFlashAttribute("mensaje", "Tarea privatizada con éxito.");
        return "redirect:/entrenador/tareas";
    }

    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> imagenTarea(@PathVariable("id") Long id) {
        Tarea tarea = tareaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));

        if (tarea.getImagen() == null || tarea.getImagen().length == 0) {
            return ResponseEntity.notFound().build();
        }

        MediaType mediaType = MediaType.IMAGE_PNG;
        if (tarea.getImagenContentType() != null && !tarea.getImagenContentType().isBlank()) {
            mediaType = MediaType.parseMediaType(tarea.getImagenContentType());
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .body(tarea.getImagen());
    }

    @GetMapping("/importar-pdf")
    public String mostrarImportarPdf(Model model) {
        model.addAttribute("dificultades", Dificultad.values());
        model.addAttribute("loteForm", new TareaLoteForm());
        return "entrenador/tarea-importar-pdf";
    }

    @PostMapping(value = "/importar-pdf/iniciar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> iniciarImportarPdf(
            @RequestParam("pdf") MultipartFile pdf,
            @RequestParam(value = "desdePagina", required = false) Integer desdePagina,
            @RequestParam(value = "hastaPagina", required = false) Integer hastaPagina,
            Authentication auth) throws IOException {
        if (pdf.isEmpty() || !esPdf(pdf)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Selecciona un archivo PDF válido."));
        }
        int desde = desdePagina != null ? Math.max(1, desdePagina) : 1;
        int hasta = hastaPagina != null ? hastaPagina : Integer.MAX_VALUE;
        if (desde > hasta) {
            return ResponseEntity.badRequest().body(Map.of("error", "El rango de páginas no es válido."));
        }
        String importId = tareaPdfImportService.iniciarImportacionAsincrona(pdf, desde, hasta, auth.getName());
        return ResponseEntity.accepted().body(Map.of("importId", importId));
    }

    @GetMapping("/importar-pdf/{importId}/progreso")
    public String progresoImportacion(@PathVariable("importId") String importId,
                                      Authentication auth,
                                      Model model) {
        obtenerImportacion(importId, auth);
        model.addAttribute("importId", importId);
        return "entrenador/importar-progreso";
    }

    @GetMapping("/importar-pdf/{importId}/estado")
    public ResponseEntity<EstadoImportacion.ProgresoDto> estadoImportacion(
            @PathVariable("importId") String importId, Authentication auth) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(obtenerImportacion(importId, auth).toDto());
    }

    @GetMapping("/importar-pdf/{importId}/revision")
    public String revisarImportacion(@PathVariable("importId") String importId,
                                     Authentication auth,
                                     Model model) {
        TareaPdfImportService.ResultadoAnalisis analisis =
                tareaPdfImportService.obtenerResultado(importId, auth.getName());
        if (analisis == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Importación no disponible");
        }
        model.addAttribute("dificultades", Dificultad.values());
        cargarRevision(analisis, model);
        return "entrenador/tarea-importar-pdf";
    }

    private EstadoImportacion obtenerImportacion(String importId, Authentication auth) {
        EstadoImportacion estado = tareaPdfImportService.obtenerEstado(importId, auth.getName());
        if (estado == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Importación no encontrada o caducada");
        }
        return estado;
    }

    private boolean esPdf(MultipartFile pdf) {
        String nombre = pdf.getOriginalFilename() != null
                ? pdf.getOriginalFilename().toLowerCase(Locale.ROOT)
                : "";
        return "application/pdf".equalsIgnoreCase(pdf.getContentType()) || nombre.endsWith(".pdf");
    }

    private void cargarRevision(TareaPdfImportService.ResultadoAnalisis analisis, Model model) {
        List<TareaLoteForm.Item> items = new ArrayList<>();
        for (TareaPdfDraft d : analisis.borradores()) {
            TareaLoteForm.Item item = new TareaLoteForm.Item();
            item.setSeleccionar(true);
            item.setPaginaOrigen(d.paginaOrigen());
            item.setTitulo(d.titulo());
            item.setJugadores(d.jugadores());
            item.setDificultad(d.dificultad());
            item.setObjectivos(d.objectivos());
            item.setDescripcion(d.descripcion());
            items.add(item);
        }

        TareaLoteForm loteForm = new TareaLoteForm();
        loteForm.setImportId(analisis.importId());
        loteForm.setItems(items);
        model.addAttribute("loteForm", loteForm);
        model.addAttribute("mensaje", "Se detectaron " + items.size() + " tareas con su imagen. Revísalas e impórtalas.");
        if (analisis.aviso() != null && !analisis.aviso().isBlank()) {
            model.addAttribute("aviso", analisis.aviso());
        }
    }

    @GetMapping("/importar-pdf/imagen/{importId}/{pagina}")
    public ResponseEntity<byte[]> previsualizarImagenPdf(@PathVariable("importId") String importId,
                                                         @PathVariable("pagina") int pagina,
                                                         @RequestParam(value = "indice", defaultValue = "0") int indice) {
        byte[] imagen = tareaPdfImportService.obtenerImagenTarea(importId, pagina, indice);
        if (imagen == null || imagen.length == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .body(imagen);
    }

    @PostMapping("/importar-pdf/guardar-lote")
    @Transactional
    public String guardarLotePdf(@ModelAttribute("loteForm") TareaLoteForm loteForm,
                                 Authentication auth,
                                 RedirectAttributes redirectAttributes) {
        Usuario creador = obtenerUsuarioActual(auth);

        if (loteForm == null || loteForm.getItems() == null || loteForm.getItems().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No hay tareas para importar.");
            return "redirect:/entrenador/tareas/importar-pdf";
        }

        String importId = loteForm.getImportId();
        int guardadas = 0;
        List<TareaLoteForm.Item> items = loteForm.getItems();

        if (tareaPdfImportService.obtenerImagenTarea(importId, items.get(0).getPaginaOrigen(), 0) == null) {
            redirectAttributes.addFlashAttribute("error",
                    "La importación ha caducado y sus imágenes se han perdido. Vuelve a subir el PDF.");
            return "redirect:/entrenador/tareas/importar-pdf";
        }

        for (int i = 0; i < items.size(); i++) {
            TareaLoteForm.Item item = items.get(i);
            if (!item.isSeleccionar()) {
                continue;
            }

            String titulo = item.getTitulo() != null ? item.getTitulo().trim() : "";
            String descripcion = item.getDescripcion() != null ? item.getDescripcion().trim() : "";
            if (titulo.isEmpty() || descripcion.isEmpty()) {
                continue;
            }

            int jugadores = item.getJugadores();
            if (jugadores < 1) {
                jugadores = 1;
            } else if (jugadores > 40) {
                jugadores = 40;
            }

            Tarea tarea = new Tarea();
            tarea.setTitulo(titulo);
            tarea.setJugadores(jugadores);
            tarea.setDificultad(item.getDificultad() != null ? item.getDificultad() : Dificultad.MEDIO);
            tarea.setObjectivos(item.getObjectivos() != null ? item.getObjectivos().trim() : "");
            tarea.setDescripcion(descripcion);
            tarea.setCreador(creador);
            tarea.setPublicada(false);

            byte[] imagenBytes = tareaPdfImportService.obtenerImagenTarea(importId, item.getPaginaOrigen(), i);
            if (imagenBytes != null && imagenBytes.length > 0) {
                tarea.setImagen(ImagenHelper.comprimirJpg(imagenBytes));
                tarea.setImagenContentType("image/jpeg");
            }

            tareaRepository.save(tarea);
            guardadas++;
        }

        tareaPdfImportService.limpiarImportacion(importId);

        if (guardadas == 0) {
            redirectAttributes.addFlashAttribute("error", "No se guardó ninguna tarea (revisa la selección y los campos obligatorios).");
            return "redirect:/entrenador/tareas/importar-pdf";
        }

        redirectAttributes.addFlashAttribute("mensaje", "Se importaron " + guardadas + " tareas con su imagen a tu biblioteca.");
        return "redirect:/entrenador/tareas";
    }

    private Usuario obtenerUsuarioActual(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida");
        }
        return usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }
}