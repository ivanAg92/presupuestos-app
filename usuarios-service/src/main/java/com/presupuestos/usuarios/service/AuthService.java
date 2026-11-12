package com.presupuestos.usuarios.service;

import com.presupuestos.usuarios.dto.LoginRequest;
import com.presupuestos.usuarios.dto.RegisterRequest;
import com.presupuestos.usuarios.entity.Usuario;
import com.presupuestos.usuarios.exception.CredencialesInvalidasException;
import com.presupuestos.usuarios.exception.EmailYaExisteException;
import com.presupuestos.usuarios.repository.UsuarioRepository;
import com.presupuestos.usuarios.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public Usuario registrar(RegisterRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new EmailYaExisteException(request.getEmail());
        }

        String hash = passwordEncoder.encode(request.getPassword());
        Usuario usuario = new Usuario(request.getNombre(), request.getEmail(), hash);
        return usuarioRepository.save(usuario);
    }

    public String login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(CredencialesInvalidasException::new);

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            throw new CredencialesInvalidasException();
        }

        return jwtService.generarToken(usuario.getId());
    }
}
