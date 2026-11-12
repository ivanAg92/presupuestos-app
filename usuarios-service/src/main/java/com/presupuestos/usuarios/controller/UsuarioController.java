package com.presupuestos.usuarios.controller;

import com.presupuestos.usuarios.dto.UsuarioResponse;
import com.presupuestos.usuarios.entity.Usuario;
import com.presupuestos.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Datos del usuario autenticado")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(
            summary = "Obtener el usuario autenticado",
            description = "Devuelve los datos del usuario duenio del JWT enviado en el header Authorization. "
                    + "Requiere un Bearer token valido, obtenido en POST /api/auth/login.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Datos del usuario autenticado",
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
                    responseCode = "401",
                    description = "Falta el header Authorization, el token es invalido o expiro"
            )
    })
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> me() {
        Usuario usuario = usuarioService.obtenerUsuarioAutenticado();
        return ResponseEntity.ok(UsuarioResponse.desde(usuario));
    }
}
