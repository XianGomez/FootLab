package org.footlabxc.footlab.security;

import org.footlabxc.footlab.model.Club;
import org.footlabxc.footlab.model.EstadoUsuario;
import org.footlabxc.footlab.model.Rol;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.ClubRepository;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initAdmin(UsuarioRepository usuarioRepository,
                                ClubRepository clubRepository,
                                PasswordEncoder passwordEncoder) {
        return args -> {
            Club clubSistema = clubRepository.findAll().stream()
                    .filter(c -> c.getNombre().equalsIgnoreCase("Sistema"))
                    .findFirst()
                    .orElseGet(() -> {
                        Club c = new Club();
                        c.setNombre("Sistema");
                        return clubRepository.save(c);
                    });

            if (usuarioRepository.findByUsername("admin").isEmpty()) {
                Usuario admin = new Usuario();
                admin.setNombre("Admin");
                admin.setApellidos("FootLab");
                admin.setClub(clubSistema);
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin1234"));
                admin.setRol(Rol.ADMIN);
                admin.setEstado(EstadoUsuario.ACEPTADO);
                usuarioRepository.save(admin);
            }
        };
    }
}
