package com.navarro.tienda.config;

import com.navarro.tienda.model.AppUser;
import com.navarro.tienda.repository.AppUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(AppUserRepository userRepository) {
        return username -> {
            AppUser appUser = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));

            var authorities = appUser.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                    .toList();

            return User.builder()
                    .username(appUser.getUsername())
                    .password(appUser.getPassword())
                    .disabled(!appUser.isEnabled())
                    .authorities(authorities)
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // En /api/** ignoramos CSRF para que Postman pueda recibir 405 (Method Not Allowed) en vez de 403
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))

            .authorizeHttpRequests(auth -> auth
                // 1. Recursos estáticos y páginas públicas
                .requestMatchers("/", "/login", "/registro", "/acceso-denegado",
                        "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()

                // 2. API REST pública (solo GET existirá en los controladores; el resto devolverá 405)
                .requestMatchers("/api/**").permitAll()

                // 3. Listados públicos del catálogo (solo lectura)
                .requestMatchers(HttpMethod.GET, "/products", "/categories", "/brands", "/tags").permitAll()

                // 4. Eliminar en catálogos: solo ADMIN
                .requestMatchers(HttpMethod.POST,
                        "/products/eliminar/**",
                        "/categories/eliminar/**",
                        "/brands/eliminar/**",
                        "/tags/eliminar/**").hasRole("ADMIN")

                // 5. Crear y editar en catálogos: GESTOR y ADMIN
                .requestMatchers(
                        "/products/nuevo", "/products/editar/**", "/products/guardar",
                        "/categories/nuevo", "/categories/editar/**", "/categories/guardar",
                        "/brands/nuevo", "/brands/editar/**", "/brands/guardar",
                        "/tags/nuevo", "/tags/editar/**", "/tags/guardar").hasAnyRole("GESTOR", "ADMIN")

                // 6. Pedidos exclusivos de CLIENTE
                .requestMatchers("/pedidos/nuevo", "/pedidos/guardar", "/pedidos/mis").hasRole("CLIENTE")

                // 7. Gestión de todos los pedidos y cambio de estado: GESTOR y ADMIN
                .requestMatchers(HttpMethod.GET, "/pedidos").hasAnyRole("GESTOR", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/pedidos/*/estado").hasAnyRole("GESTOR", "ADMIN")

                // 8. Ver detalle y cancelar pedido: autenticado (la propiedad se comprueba en el servicio/controlador)
                .requestMatchers(HttpMethod.GET, "/pedidos/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/pedidos/*/cancelar").authenticated()

                // 9. Administración de usuarios: solo ADMIN
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Cualquier otra ruta requiere haber iniciado sesión
                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )

            .exceptionHandling(ex -> ex
                .accessDeniedPage("/acceso-denegado")
            );

        return http.build();
    }
}
