package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Categoria;
import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.TareaRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.SesionService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
public class HolaController {

    private final UsuarioRepository usuarioRepository;
    private final SesionService sesionService;
    private final TareaRepository tareaRepository;

    public HolaController(UsuarioRepository usuarioRepository,
                          SesionService sesionService,
                          TareaRepository tareaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.sesionService = sesionService;
        this.tareaRepository = tareaRepository;
    }

    @GetMapping("/hola")
    @Transactional(readOnly = true)
    public String hola(Authentication auth, Model model) {
        boolean esEntrenador = false;
        List<Sesion> sesionesClub = new ArrayList<>();

        if (auth != null) {
            for (var authority : auth.getAuthorities()) {
                if ("ROLE_ENTRENADOR".equals(authority.getAuthority())) {
                    esEntrenador = true;
                    break;
                }
            }

            Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElse(null);
            if (esEntrenador && usuario != null && usuario.getClub() != null) {
                sesionesClub = sesionService.listarSesionesDeClub(usuario.getClub().getId());
                for (int i = 0; i < sesionesClub.size(); i++) {
                    sesionesClub.get(i).getTareas().size();
                }
            }
        }

        model.addAttribute("esEntrenador", esEntrenador);
        model.addAttribute("categorias", Categoria.values());
        model.addAttribute("sesionesClub", sesionesClub);
        model.addAttribute("tareasWorkshop", tareaRepository.findAll());

        return "hola";
    }
}