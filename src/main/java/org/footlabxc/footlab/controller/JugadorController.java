package org.footlabxc.footlab.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/jugador")
public class JugadorController {

    @GetMapping
    public String mostrarPanel() {
        return "jugador/jugador";
    }
}

