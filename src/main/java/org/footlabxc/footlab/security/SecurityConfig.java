package org.footlabxc.footlab.security;

import org.footlabxc.footlab.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        try {
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/login", "/register", "/css/**", "/js/**").permitAll()
                    .requestMatchers("/entrenador/**").hasRole("ENTRENADOR")
                    .requestMatchers("/jugador/**").hasRole("JUGADOR")
                    .requestMatchers("/hola", "/**").hasAnyRole("ENTRENADOR", "JUGADOR")
                    .anyRequest().authenticated()
            ).formLogin(form -> form
                    .loginPage("/login")
                    .defaultSuccessUrl("/hola", true)
                    .failureUrl("/login?error=true")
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
                        .build())
                .orElseThrow(()-> new UsernameNotFoundException("Usuario no encontrado: " + username));

    }
}
