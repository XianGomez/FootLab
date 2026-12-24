package org.footlabxc.footlab.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/jugador")
public class JugadorController {

    @GetMapping
    public String mostrarPanel() {
        return "jugador/jugador";
    }

    @PostMapping("/registro")
    public String registrar(
            @RequestParam String momento,
            @RequestParam String estadoFisico,
            @RequestParam String estadoAnimico,
            @RequestParam(required = false) Integer borg,
            @RequestParam String comentario ) {
        return "redirect:/jugador";
    }
}

