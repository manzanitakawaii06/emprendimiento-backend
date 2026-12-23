package com.example.demo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        // Preflight CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Swagger y archivos subidos publicos
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/uploads/**"
                        ).permitAll()

                        // Autenticacion y registro publicos
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/usuarios/login",
                                "/api/v1/usuarios/refresh",
                                "/api/v1/usuarios"
                        ).permitAll()

                        // Lectura publica del catalogo, categorias y noticias
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/productos/**",
                                "/api/v1/categorias/**",
                                "/api/v1/noticias/**"
                        ).permitAll()

                        // Crear, editar y eliminar productos, categorias, noticias e imagenes: solo ADMINISTRADOR
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/productos/**",
                                "/api/v1/categorias/**",
                                "/api/v1/noticias/**",
                                "/api/v1/archivos/**"
                        ).hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.PUT,
                                "/api/v1/productos/**",
                                "/api/v1/categorias/**",
                                "/api/v1/noticias/**"
                        ).hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/v1/productos/**",
                                "/api/v1/categorias/**",
                                "/api/v1/noticias/**"
                        ).hasRole("ADMINISTRADOR")

                        // Gestion de usuarios: listar y eliminar solo ADMINISTRADOR
                        .requestMatchers(HttpMethod.GET, "/api/v1/usuarios").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/usuarios/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/v1/usuarios/**").authenticated()

                        // Ordenes / Boletas: VENDEDOR y ADMINISTRADOR pueden ver; CLIENTE tambien consulta su boleta
                        .requestMatchers(HttpMethod.GET, "/api/v1/ordenes/**", "/api/ordenes/**")
                                .hasAnyRole("ADMINISTRADOR", "VENDEDOR", "CLIENTE")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/ordenes/**", "/api/ordenes/**")
                                .hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/ordenes/**", "/api/ordenes/**")
                                .hasRole("ADMINISTRADOR")

                        // Creacion de ordenes y retorno de pasarela Webpay
                        .requestMatchers("/api/v1/ordenes/**", "/api/ordenes/**", "/api/v1/pagos/**", "/api/pagos/**")
                                .permitAll()

                        // Carrito de compras: requiere sesion iniciada
                        .requestMatchers("/api/v1/carritos/**").authenticated()

                        // Cualquier otro endpoint requiere autenticacion
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}