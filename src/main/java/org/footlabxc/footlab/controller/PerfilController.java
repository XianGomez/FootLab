package org.footlabxc.footlab.controller;

import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.footlabxc.footlab.service.UsuarioService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/perfil")
public class PerfilController {
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;

    PerfilController(UsuarioRepository usuarioRepository, UsuarioService usuarioService, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String verPerfil(Authentication auth, Model model) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        model.addAttribute("usuario", usuario);
        return "perfil";
    }

    @PostMapping
    public String actualizarPerfil(@RequestParam String nombre,
                                   @RequestParam String apellidos,
                                   Authentication auth) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuarioRepository.save(usuario);
        return "redirect:/perfil";
    }

    @PostMapping("/password")
    public String cambiarPassword(@RequestParam String actual,
                                  @RequestParam String nueva,
                                  @RequestParam String repetida,
                                  Authentication auth,
                                  RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();

        if (!passwordEncoder.matches(actual, usuario.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "La contraseña actual no es correcta.");
        } else if (!nueva.equals(repetida)) {
            redirectAttributes.addFlashAttribute("error", "Las contraseñas no coinciden.");
        } else if (passwordEncoder.matches(nueva, usuario.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "No puedes usar la misma contraseña.");
        } else {
            usuario.setPassword(passwordEncoder.encode(nueva));
            usuarioRepository.save(usuario);
            redirectAttributes.addFlashAttribute("mensaje", "Contraseña cambiada.");
        }

        return "redirect:/perfil";
    }

    @PostMapping("/foto")
    public String subirFoto(@RequestParam("archivo") MultipartFile archivo,
                            Authentication auth,
                            RedirectAttributes redirectAttributes) throws IOException {
        String tipo = archivo.getContentType();

        if (archivo.isEmpty() || !("image/png".equals(tipo) || "image/jpeg".equals(tipo))) {
            redirectAttributes.addFlashAttribute("error", "Sube una imagen PNG o JPG.");
            return "redirect:/perfil";
        }

        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();
        usuario.setFoto(archivo.getBytes());
        usuario.setImagenContentType(tipo);
        usuarioRepository.save(usuario);
        redirectAttributes.addFlashAttribute("mensaje", "Foto actualizada.");
        return "redirect:/perfil";
    }

    @GetMapping("/foto")
    public ResponseEntity<byte[]> verFoto(Authentication auth) {
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()).orElseThrow();

        if (usuario.getFoto() == null) {
            return ResponseEntity.notFound().build();   // no hay nada que devolver
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(usuario.getImagenContentType()))
                .body(usuario.getFoto());
    }
}
