package com.presupuestos.transacciones.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Solo valida JWT emitidos por usuarios-service (mismo JWT_SECRET compartido por variable de
 * entorno). transacciones-service nunca genera tokens: no hay login/register aqui.
 */
@Service
public class JwtService {

    private final SecretKey secretKey;

    public JwtService(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Valida la firma y expiracion del token y devuelve el id de usuario (subject).
     * Lanza JwtException (token invalido/expirado) o NumberFormatException (subject no numerico).
     */
    public Long validarYExtraerUsuarioId(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.parseLong(claims.getSubject());
    }
}
