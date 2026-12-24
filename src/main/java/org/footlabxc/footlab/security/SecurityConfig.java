package org.footlabxc.footlab.security;

import org.footlabxc.footlab.model.EstadoUsuario;
import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        try {
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/login", "/register", "/css/**", "/js/**").permitAll()
                    .requestMatchers("/entrenador/**").hasRole("ENTRENADOR")
                    .requestMatchers("/jugador", "/jugador/**").hasRole("JUGADOR")
                    .requestMatchers("/admin/**").hasRole("ADMIN")
                    .requestMatchers("/hola").hasAnyRole("ENTRENADOR", "JUGADOR", "ADMIN")
                    .requestMatchers("/entrenamientos/**").hasRole("ENTRENADOR")
                    .anyRequest().authenticated()
            ).formLogin(form -> form
                    .loginPage("/login")
                    .successHandler(authenticationSuccessHandler())
                    .failureHandler(authenticationFailureHandler())
                    .permitAll()
            ).logout(logout -> logout
                    .logoutSuccessUrl("/login?logout=true")
                    .invalidateHttpSession(true)
                    .permitAll()
            );

            return http.build();
        } catch (Exception e) {
            throw new IllegalStateException("Error configurando SecurityFilterChain", e);
        }
    }

    private AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            if (exception instanceof org.springframework.security.authentication.DisabledException) {
                response.sendRedirect("/login?pending=true");
            } else if (exception instanceof org.springframework.security.authentication.LockedException) {
                response.sendRedirect("/login?rejected=true");
            } else {
                response.sendRedirect("/login?error=true");
            }
        };
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            boolean esAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            boolean esEntrenador = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ENTRENADOR"));
            boolean esJugador = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_JUGADOR"));

            if (esAdmin) {
                response.sendRedirect("/admin/panel");
            } else if (esEntrenador) {
                response.sendRedirect("/hola");
            } else if (esJugador) {
                response.sendRedirect("/jugador");
            } else {
                response.sendRedirect("/hola");
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return username -> usuarioRepository.findByUsername(username)
                .map(u -> User.withUsername(u.getUsername())
                        .password(u.getPassword())
                        .roles(u.getRol().name())
                        .disabled(u.getEstado() == EstadoUsuario.PENDIENTE)
                        .accountLocked(u.getEstado() == EstadoUsuario.RECHAZADO)
                        .build())
                .orElseThrow(()-> new UsernameNotFoundException("Usuario no encontrado: " + username));

    }
}
