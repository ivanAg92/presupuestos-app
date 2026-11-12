package com.presupuestos.usuarios.service;

import com.presupuestos.usuarios.entity.Usuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService {

    /**
     * Devuelve el Usuario autenticado en la peticion actual.
     * El JwtAuthenticationFilter deja el Usuario como principal en el SecurityContext.
     */
    public Usuario obtenerUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof Usuario usuario)) {
            throw new IllegalStateException("No hay un usuario autenticado en el contexto de seguridad");
        }

        return usuario;
    }
}
