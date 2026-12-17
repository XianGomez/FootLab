package org.footlabxc.footlab.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        try {
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/login", "/css/**").permitAll()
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
    public UserDetailsService userDetailsService() {
        UserDetails entrenador = User.withUsername("entrenador")
                .password("{noop}1234")
                .roles("ENTRENADOR")
                .build();

        UserDetails jugador = User.withUsername("jugador")
                .password("{noop}1234")
                .roles("JUGADOR")
                .build();

        return new InMemoryUserDetailsManager(entrenador, jugador);
    }
}
