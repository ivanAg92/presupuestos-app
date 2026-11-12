package com.presupuestos.usuarios.controller;

import com.presupuestos.usuarios.dto.AuthResponse;
import com.presupuestos.usuarios.dto.LoginRequest;
import com.presupuestos.usuarios.dto.RegisterRequest;
import com.presupuestos.usuarios.dto.UsuarioResponse;
import com.presupuestos.usuarios.entity.Usuario;
import com.presupuestos.usuarios.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Registro y login de usuarios")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(
            summary = "Registrar un nuevo usuario",
            description = "Crea un usuario con nombre, email y password en texto plano. "
                    + "El password se hashea con BCrypt antes de guardarse; el email debe ser unico."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Usuario creado correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UsuarioResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "id": 1,
                                      "nombre": "Ivan Test",
                                      "email": "ivan.test@example.com",
                                      "fechaCreacion": "2026-08-29T13:55:06.452901672"
                                    }""")
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos invalidos (nombre/email/password faltantes o mal formados)",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "timestamp": "2026-08-29T13:55:06.452901672",
                              "status": 400,
                              "error": "Datos invalidos",
                              "detalles": { "email": "El email no tiene un formato valido" }
                            }"""))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Ya existe un usuario registrado con ese email",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "timestamp": "2026-08-29T13:55:06.452901672",
                              "status": 409,
                              "error": "Ya existe un usuario registrado con el email: ivan.test@example.com"
                            }"""))
            )
    })
    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> register(@Valid @RequestBody RegisterRequest request) {
        Usuario usuario = authService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.desde(usuario));
    }

    @Operation(
            summary = "Iniciar sesion",
            description = "Valida el email y password contra el hash guardado y, si son correctos, "
                    + "devuelve un JWT firmado para usar en el header Authorization de los endpoints protegidos."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Login exitoso, devuelve el JWT",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AuthResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "token": "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJpdmFuLnRlc3RAZXhhbXBsZS5jb20i..."
                                    }""")
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos invalidos (email/password faltantes o mal formados)"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Email o password invalidos",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "timestamp": "2026-08-29T13:55:06.452901672",
                              "status": 401,
                              "error": "Email o password invalidos"
                            }"""))
            )
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        String token = authService.login(request);
        return ResponseEntity.ok(new AuthResponse(token));
    }
}
