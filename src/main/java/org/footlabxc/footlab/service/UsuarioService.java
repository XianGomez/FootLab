package org.footlabxc.footlab.service;

import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public String generarUsernameDisponible(String nombre, String apellidos, String club) {
        String nombreLimpio = limpiar(nombre);
        String apellidoLimpio = limpiar(apellidos);
        String clubLimpio = limpiar(club);

        String base = nombreLimpio + "." + apellidoLimpio + "." + clubLimpio;
        String candidato = base;
        int contador = 1;

        while (usuarioRepository.existsByUsername(candidato)) {
            candidato = base + contador;
            contador++;
        }

        return candidato;
    }

    public String limpiar(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim().toLowerCase()
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replace("ü", "u")
                .replace("ñ", "n");
        return limpio.split(" ")[0];
    }
}