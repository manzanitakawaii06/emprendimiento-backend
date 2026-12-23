package com.example.demo.controller;

import com.example.demo.model.Usuario;
import com.example.demo.security.JwtService;
import com.example.demo.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    public UsuarioController(UsuarioService usuarioService, JwtService jwtService) {
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
    }

    // Consultar todos los usuarios (solo administrador)
    @GetMapping
    public List<Usuario> findAll() {
        return usuarioService.findAll();
    }

    // Consultar un usuario por ID
    @GetMapping("/{id}")
    public ResponseEntity<Usuario> findById(@PathVariable Long id) {
        return ResponseEntity.of(usuarioService.findById(id));
    }

    // Buscar usuario por correo
    @GetMapping("/email/{email}")
    public ResponseEntity<Usuario> findByEmail(@PathVariable String email) {
        return ResponseEntity.of(usuarioService.findByEmail(email));
    }

    // Registrar un usuario (si no es admin autenticado, siempre se crea como "cliente")
    @PostMapping
    public ResponseEntity<Usuario> create(@RequestBody Usuario usuario) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean esAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));

        if (!esAdmin || usuario.getRol() == null || usuario.getRol().isBlank()) {
            usuario.setRol("cliente");
        } else {
            usuario.setRol(usuario.getRol().toLowerCase());
        }

        Usuario creado = usuarioService.create(usuario);

        return ResponseEntity
                .created(URI.create("/api/v1/usuarios/" + creado.getId()))
                .body(creado);
    }

    // Iniciar sesion y emitir Access Token + Refresh Token JWT
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest datos) {
        Usuario usuario = usuarioService.login(
                datos.getEmail(),
                datos.getPassword()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Correo o contraseña incorrectos."
        ));

        String token = jwtService.generateAccessToken(usuario);
        String refreshToken = jwtService.generateRefreshToken(usuario);

        return ResponseEntity.ok(new AuthResponse(token, refreshToken, usuario));
    }

    // Renovar Access Token usando el Refresh Token
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestBody RefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        if (refreshToken == null || !jwtService.isRefreshTokenValid(refreshToken)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token inválido o expirado."
            );
        }

        String email = jwtService.extractEmail(refreshToken);
        Usuario usuario = usuarioService.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario no encontrado."
                ));

        String nuevoToken = jwtService.generateAccessToken(usuario);
        String nuevoRefreshToken = jwtService.generateRefreshToken(usuario);

        return ResponseEntity.ok(new AuthResponse(nuevoToken, nuevoRefreshToken, usuario));
    }

    // Actualizar un usuario
    @PutMapping("/{id}")
    public ResponseEntity<Usuario> update(
            @PathVariable Long id,
            @RequestBody Usuario usuario) {

        return ResponseEntity.of(usuarioService.update(id, usuario));
    }

    // Eliminar un usuario
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return usuarioService.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    public static class LoginRequest {
        private String email;
        private String password;

        public LoginRequest() {
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class RefreshRequest {
        private String refreshToken;

        public RefreshRequest() {
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public void setRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class AuthResponse {
        private String token;
        private String refreshToken;
        private Usuario usuario;

        public AuthResponse(String token, String refreshToken, Usuario usuario) {
            this.token = token;
            this.refreshToken = refreshToken;
            this.usuario = usuario;
        }

        public String getToken() {
            return token;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public Usuario getUsuario() {
            return usuario;
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleValidationError(
            IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(error.getMessage());
    }
}