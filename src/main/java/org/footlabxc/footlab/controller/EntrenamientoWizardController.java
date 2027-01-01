package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.*;
import org.footlabxc.footlab.repository.RegistroBorgRepository;
import org.footlabxc.footlab.repository.TareaRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.SesionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
@RequestMapping("/entrenamientos/nuevo")
@SessionAttributes("sesionWizard")
public class EntrenamientoWizardController {

    private final UsuarioRepository usuarioRepository;
    private final TareaRepository tareaRepository;
    private final SesionService sesionService;
    private final RegistroBorgRepository registroBorgRepository;

    public EntrenamientoWizardController(UsuarioRepository usuarioRepository,
                                         TareaRepository tareaRepository,
                                         SesionService sesionService, RegistroBorgRepository registroBorgRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tareaRepository = tareaRepository;
        this.sesionService = sesionService;
        this.registroBorgRepository = registroBorgRepository;
    }

    @ModelAttribute("sesionWizard")
    public SesionWizardDTO crearWizard() {
        return new SesionWizardDTO();
    }

    @GetMapping
    public String iniciar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                          @ModelAttribute("sesionWizard") SesionWizardDTO wizard,
                          Authentication auth) {
        Usuario entrenador = buscarEntrenador(auth);
        if (entrenador != null) {
            wizard.setEntrenadorNombre(entrenador.getNombre() + " " + entrenador.getApellidos());
            if (entrenador.getClub() != null) {
                wizard.setClub(entrenador.getClub().getNombre());
            }
        }

        LocalDate fechaBase = fecha != null
                ? fecha
                : (wizard.getDiaEntrenamiento() != null ? wizard.getDiaEntrenamiento() : LocalDate.now());
        wizard.setDiaEntrenamiento(fechaBase);
        wizard.setFechaCreacion(LocalDate.now());

        if (fecha != null || wizard.getTemporada() == null || wizard.getTemporada().isBlank()) {
            wizard.setTemporada(SesionWizardDTO.calcularTemporadaDesdeFecha(fechaBase));
        }

        return "redirect:/entrenamientos/nuevo/estado-jugadores";
    }

    @GetMapping("/estado-jugadores")
    public String fase1(@ModelAttribute("sesionWizard") SesionWizardDTO wizard,
                        Authentication auth,
                        Model model) {
        List<Categoria> categoriasEntrenador = obtenerCategoriasEntrenador(auth);
        model.addAttribute("categorias", categoriasEntrenador);

        if (wizard.getCategoria() == null && !categoriasEntrenador.isEmpty()) {
            wizard.setCategoria(categoriasEntrenador.get(0));
        }

        Usuario entrenador = buscarEntrenador(auth);
        List<Usuario> jugadores = usuarioRepository.findByClubAndRol(entrenador.getClub(), Rol.JUGADOR);

        Map<Long, RegistroBorg> registros = new HashMap<>();
        for (Usuario usuario : jugadores) {
            registroBorgRepository.findFirstByUsuarioOrderByFechaHoraDesc(usuario)
                    .ifPresent(registro -> registros.put(usuario.getId(), registro));
        }

        model.addAttribute("jugadores", jugadores);
        model.addAttribute("registros", registros);
        return "entrenamientos/fase1-estado-jugadores";
    }

    @PostMapping("/estado-jugadores")
    public String guardarFase1(@RequestParam(required = false) Categoria categoria,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate diaEntrenamiento,
                               @RequestParam(required = false) String auxiliar,
                               @RequestParam(required = false) String temporada,
                               @RequestParam(required = false) List<Long> jugadoresDisponiblesIds,
                               @ModelAttribute("sesionWizard") SesionWizardDTO wizard,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        List<Categoria> permitidas = obtenerCategoriasEntrenador(auth);
        if (categoria == null || !permitidas.contains(categoria)) {
            redirectAttributes.addFlashAttribute("error", "Categoría no asignada a tu usuario.");
            return "redirect:/entrenamientos/nuevo/estado-jugadores";
        }

        LocalDate fechaEfectiva = diaEntrenamiento != null ? diaEntrenamiento : wizard.getDiaEntrenamiento();
        if (fechaEfectiva == null) {
            fechaEfectiva = LocalDate.now();
        }
        boolean cambioFecha = wizard.getDiaEntrenamiento() != null && !wizard.getDiaEntrenamiento().equals(fechaEfectiva);
        wizard.setDiaEntrenamiento(fechaEfectiva);

        wizard.setCategoria(categoria);
        if (auxiliar != null && !auxiliar.isBlank()) {
            wizard.setAuxiliar(auxiliar.trim());
        }

        if (temporada == null || temporada.isBlank() || cambioFecha) {
            wizard.setTemporada(SesionWizardDTO.calcularTemporadaDesdeFecha(fechaEfectiva));
        } else {
            wizard.setTemporada(temporada.trim());
        }

        wizard.setJugadoresDisponiblesIds(jugadoresDisponiblesIds != null ? jugadoresDisponiblesIds : new ArrayList<>());
        return "redirect:/entrenamientos/nuevo/construccion";
    }

    @GetMapping("/construccion")
    public String fase2(@ModelAttribute("sesionWizard") SesionWizardDTO wizard,
                        Authentication auth,
                        Model model) {
        Map<Long, TareaRepository.TareaResumenView> mapa = new LinkedHashMap<>();
        Usuario entrenador = buscarEntrenador(auth);

        if (entrenador != null) {
            for (TareaRepository.TareaResumenView t : tareaRepository.findResumenDisponibles(entrenador.getId())) {
                mapa.putIfAbsent(t.getId(), t);
            }
        } else {
            for (TareaRepository.TareaResumenView t : tareaRepository.findResumenPublicadas()) {
                mapa.putIfAbsent(t.getId(), t);
            }
        }

        model.addAttribute("tareasDisponibles", new ArrayList<>(mapa.values()));
        return "entrenamientos/fase2-creacion";
    }

    @PostMapping("/construccion")
    public String guardarFase2(@RequestParam(defaultValue = "false") boolean incluirCalentamiento,
                               @RequestParam(defaultValue = "false") boolean incluirVueltaCalma,
                               @RequestParam(required = false) List<Long> calentamientoIds,
                               @RequestParam(required = false) List<Long> partePrincipalIds,
                               @RequestParam(required = false) List<Long> vueltaCalmaIds,
                               @ModelAttribute("sesionWizard") SesionWizardDTO wizard) {
        wizard.setIncluirCalentamiento(incluirCalentamiento);
        wizard.setIncluirVueltaCalma(incluirVueltaCalma);
        wizard.setCalentamientoIds(calentamientoIds != null ? calentamientoIds : new ArrayList<>());
        wizard.setPartePrincipalIds(partePrincipalIds != null ? partePrincipalIds : new ArrayList<>());
        wizard.setVueltaCalmaIds(vueltaCalmaIds != null ? vueltaCalmaIds : new ArrayList<>());
        return "redirect:/entrenamientos/nuevo/ficha-tecnica";
    }

    @GetMapping("/ficha-tecnica")
    public String fase3(@ModelAttribute("sesionWizard") SesionWizardDTO wizard, Model model) {
        model.addAttribute("calentamientoTareas", buscarTareasPorIds(wizard.getCalentamientoIds()));
        model.addAttribute("principalTareas", buscarTareasPorIds(wizard.getPartePrincipalIds()));
        model.addAttribute("vueltaCalmaTareas", buscarTareasPorIds(wizard.getVueltaCalmaIds()));
        return "entrenamientos/fase3-ficha-tecnica";
    }

    @GetMapping("/confirmar")
    public String confirmarGet() {
        return "redirect:/entrenamientos/nuevo/ficha-tecnica";
    }

    @PostMapping("/confirmar")
    public String confirmar(@ModelAttribute("sesionWizard") SesionWizardDTO wizard,
                            Authentication auth,
                            SessionStatus status,
                            RedirectAttributes redirectAttributes) {
        Usuario entrenador = buscarEntrenador(auth);
        if (entrenador == null || entrenador.getClub() == null) {
            redirectAttributes.addFlashAttribute("error", "No tienes un club asignado.");
            return "redirect:/hola";
        }

        String tituloSesion = "Sesión " + wizard.getCategoria() + " (" + wizard.getDiaEntrenamiento() + ")";
        var sesionGuardada = sesionService.crearSesionEnFecha(
                entrenador.getClub(),
                entrenador,
                wizard.getDiaEntrenamiento(),
                wizard.getHoraInicio(),
                wizard.getCategoria(),
                tituloSesion,
                "Wizard - Auxiliar: " + wizard.getAuxiliar() + " | Tiempo: " + wizard.calcularTiempoTotal() + " min"
        );

        List<Long> todasIds = new ArrayList<>();
        if (wizard.isIncluirCalentamiento()) {
            todasIds.addAll(wizard.getCalentamientoIds());
        }
        todasIds.addAll(wizard.getPartePrincipalIds());
        if (wizard.isIncluirVueltaCalma()) {
            todasIds.addAll(wizard.getVueltaCalmaIds());
        }

        for (int i = 0; i < todasIds.size(); i++) {
            sesionService.asignarTarea(sesionGuardada.getId(), todasIds.get(i), entrenador.getClub().getId());
        }

        sesionService.guardarBloques(
                sesionGuardada.getId(),
                wizard.isIncluirCalentamiento() ? wizard.getCalentamientoIds() : List.of(),
                wizard.isIncluirVueltaCalma() ? wizard.getVueltaCalmaIds() : List.of());

        status.setComplete();
        redirectAttributes.addFlashAttribute("mensaje", "Sesión guardada desde el wizard.");
        return "redirect:/hola";
    }

    private Usuario buscarEntrenador(Authentication auth) {
        if (auth == null) {
            return null;
        }
        return usuarioRepository.findByUsername(auth.getName()).orElse(null);
    }

    private List<Categoria> obtenerCategoriasEntrenador(Authentication auth) {
        Usuario entrenador = buscarEntrenador(auth);
        if (entrenador == null || entrenador.getCategorias() == null) {
            return List.of();
        }

        List<Categoria> resultado = new ArrayList<>();
        for (int i = 0; i < entrenador.getCategorias().size(); i++) {
            Categoria c = entrenador.getCategorias().get(i);
            if (c != null && !resultado.contains(c)) {
                resultado.add(c);
            }
        }
        return resultado;
    }

    private List<Tarea> buscarTareasPorIds(List<Long> ids) {
        List<Tarea> resultado = new ArrayList<>();
        if (ids == null) {
            return resultado;
        }
        for (int i = 0; i < ids.size(); i++) {
            tareaRepository.findById(ids.get(i)).ifPresent(resultado::add);
        }
        return resultado;
    }
}