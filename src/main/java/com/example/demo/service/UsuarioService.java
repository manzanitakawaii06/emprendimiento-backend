
package com.example.demo.service;

import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public List<Usuario> findAll() {
        return usuarioRepository.findAll();
    }

    public Optional<Usuario> findById(Long id) {
        return usuarioRepository.findById(id);
    }

    public Optional<Usuario> findByEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    public Usuario create(Usuario usuario) {
        validarDatos(usuario);

        String email = usuario.getEmail().trim();

        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Ya existe una cuenta registrada con ese correo."
            );
        }

        validarPassword(usuario.getPassword());

        usuario.setId(null);
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));

        // Todo registro público comienza con rol cliente.
        usuario.setRol("cliente");

        return usuarioRepository.save(usuario);
    }

    public Optional<Usuario> update(Long id, Usuario datos) {
        return usuarioRepository.findById(id).map(usuario -> {
            validarDatos(datos);

            String email = datos.getEmail().trim();

            if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
                throw new IllegalArgumentException(
                        "Ese correo ya está registrado por otro usuario."
                );
            }

            usuario.setNombre(datos.getNombre().trim());
            usuario.setApellido(datos.getApellido());
            usuario.setEmail(email);

            if (datos.getPassword() != null
                    && !datos.getPassword().isBlank()) {
                validarPassword(datos.getPassword());
                usuario.setPassword(
                        passwordEncoder.encode(datos.getPassword())
                );
            }

            if (datos.getRol() != null && !datos.getRol().isBlank()) {
                validarRol(datos.getRol());
                usuario.setRol(datos.getRol());
            }

            return usuarioRepository.save(usuario);
        });
    }

    public boolean delete(Long id) {
        if (!usuarioRepository.existsById(id)) {
            return false;
        }

        usuarioRepository.deleteById(id);
        return true;
    }

    // Comprobar las credenciales durante el inicio de sesión.
    public Optional<Usuario> login(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }

        return usuarioRepository.findByEmail(email.trim())
                .filter(usuario ->
                        passwordEncoder.matches(password, usuario.getPassword())
                );
    }

    private void validarDatos(Usuario usuario) {
        if (usuario.getNombre() == null
                || usuario.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }

        if (usuario.getEmail() == null
                || usuario.getEmail().isBlank()
                || !usuario.getEmail().contains("@")) {
            throw new IllegalArgumentException("Debes ingresar un correo válido.");
        }
    }

    private void validarPassword(String password) {
        if (password == null || password.length() < 10) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 10 caracteres."
            );
        }
    }

    private void validarRol(String rol) {
        if (!rol.equals("cliente") && !rol.equals("administrador")) {
            throw new IllegalArgumentException(
                    "El rol debe ser cliente o administrador."
            );
        }
    }
}
