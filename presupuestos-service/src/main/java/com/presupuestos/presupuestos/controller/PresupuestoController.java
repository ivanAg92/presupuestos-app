package com.presupuestos.presupuestos.controller;

import com.presupuestos.presupuestos.dto.ActualizarPresupuestoRequest;
import com.presupuestos.presupuestos.dto.PresupuestoRequest;
import com.presupuestos.presupuestos.dto.PresupuestoResponse;
import com.presupuestos.presupuestos.dto.ResumenPresupuestoResponse;
import com.presupuestos.presupuestos.entity.Presupuesto;
import com.presupuestos.presupuestos.service.PresupuestoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/presupuestos")
@Tag(name = "Presupuestos", description = "Presupuestos por categoria, mes y anio del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class PresupuestoController {

    private final PresupuestoService presupuestoService;

    public PresupuestoController(PresupuestoService presupuestoService) {
        this.presupuestoService = presupuestoService;
    }

    @Operation(
            summary = "Crear un presupuesto",
            description = "Crea una categoria de presupuesto para el usuario autenticado (extraido del JWT). "
                    + "Periodicidad MENSUAL (default si se omite), QUINCENAL o PERSONALIZADO -- el rango de "
                    + "fechas se calcula en el servidor. Falla si el periodo se superpone con otro presupuesto "
                    + "existente de la misma categoria para ese usuario."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Presupuesto creado",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = PresupuestoResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "id": 1,
                                      "usuarioId": 1,
                                      "nombreCategoria": "Supermercado",
                                      "montoLimiteMensual": 500.00,
                                      "periodicidad": "MENSUAL",
                                      "fechaInicio": "2026-09-01",
                                      "fechaFin": "2026-09-30",
                                      "mes": 9,
                                      "anio": 2026,
                                      "fechaCreacion": "2026-08-30T10:00:00"
                                    }""")
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o incompletos para la periodicidad elegida"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "409", description = "El periodo se superpone con otro presupuesto existente de esa categoria")
    })
    @PostMapping
    public ResponseEntity<PresupuestoResponse> crear(
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody PresupuestoRequest request
    ) {
        Presupuesto presupuesto = presupuestoService.crear(usuarioId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PresupuestoResponse.desde(presupuesto));
    }

    @Operation(
            summary = "Listar mis presupuestos",
            description = "Devuelve unicamente los presupuestos del usuario autenticado, nunca de otros usuarios."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de presupuestos del usuario autenticado",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = PresupuestoResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro")
    })
    @GetMapping
    public ResponseEntity<List<PresupuestoResponse>> listar(@AuthenticationPrincipal Long usuarioId) {
        List<PresupuestoResponse> presupuestos = presupuestoService.listar(usuarioId).stream()
                .map(PresupuestoResponse::desde)
                .toList();
        return ResponseEntity.ok(presupuestos);
    }

    @Operation(
            summary = "Actualizar un presupuesto",
            description = "Actualiza el monto limite de un presupuesto existente. Si el request tambien trae "
                    + "periodicidad, recalcula el periodo completo (mismas reglas que crear). Si NO trae "
                    + "periodicidad, el periodo existente no se toca -- solo cambia el monto. Solo el dueno del "
                    + "presupuesto puede modificarlo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Presupuesto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "El presupuesto existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe un presupuesto con ese id"),
            @ApiResponse(responseCode = "409", description = "El nuevo periodo se superpone con otro presupuesto existente")
    })
    @PutMapping("/{id}")
    public ResponseEntity<PresupuestoResponse> actualizar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody ActualizarPresupuestoRequest request
    ) {
        Presupuesto presupuesto = presupuestoService.actualizar(id, usuarioId, request);
        return ResponseEntity.ok(PresupuestoResponse.desde(presupuesto));
    }

    @Operation(
            summary = "Eliminar un presupuesto",
            description = "Elimina un presupuesto existente. Solo el dueno del presupuesto puede eliminarlo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Presupuesto eliminado"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "El presupuesto existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe un presupuesto con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        presupuestoService.eliminar(id, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Resumen del presupuesto (limite vs. gastado)",
            description = "Compara montoLimiteMensual contra lo realmente gastado, consultando transacciones-service "
                    + "con la categoria/mes/anio del propio presupuesto. Si esa llamada falla (timeout, conexion "
                    + "rechazada, respuesta no-2xx), igual responde 200 con calculoDisponible=false y "
                    + "totalGastado/disponible/excedido en null (no en 0/false)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Resumen del presupuesto",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ResumenPresupuestoResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "presupuestoId": 1,
                                      "nombreCategoria": "Supermercado",
                                      "mes": 9,
                                      "anio": 2026,
                                      "montoLimiteMensual": 500.00,
                                      "totalGastado": 150.50,
                                      "disponible": 349.50,
                                      "excedido": false,
                                      "calculoDisponible": true
                                    }""")
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "El presupuesto existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe un presupuesto con ese id")
    })
    @GetMapping("/{id}/resumen")
    public ResponseEntity<ResumenPresupuestoResponse> resumen(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        ResumenPresupuestoResponse resumen = presupuestoService.obtenerResumen(id, usuarioId, authorizationHeader);
        return ResponseEntity.ok(resumen);
    }
}
