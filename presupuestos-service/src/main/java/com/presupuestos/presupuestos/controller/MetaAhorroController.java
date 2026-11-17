package com.presupuestos.presupuestos.controller;

import com.presupuestos.presupuestos.dto.MetaAhorroRequest;
import com.presupuestos.presupuestos.dto.MetaAhorroResponse;
import com.presupuestos.presupuestos.dto.ResumenMetaAhorroResponse;
import com.presupuestos.presupuestos.dto.RetiroRequest;
import com.presupuestos.presupuestos.entity.MetaAhorro;
import com.presupuestos.presupuestos.service.MetaAhorroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/metas")
@Tag(name = "Metas de ahorro", description = "Apartados/metas de ahorro del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class MetaAhorroController {

    private final MetaAhorroService metaAhorroService;

    public MetaAhorroController(MetaAhorroService metaAhorroService) {
        this.metaAhorroService = metaAhorroService;
    }

    @Operation(
            summary = "Crear una meta de ahorro",
            description = "El nombre no puede repetirse (sin distinguir mayusculas) con otra meta ni con una "
                    + "categoria de presupuesto del mismo usuario. El nombre es inmutable despues de creada."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Meta creada"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "409", description = "Ya existe una meta o un presupuesto con ese nombre")
    })
    @PostMapping
    public ResponseEntity<MetaAhorroResponse> crear(
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody MetaAhorroRequest request
    ) {
        MetaAhorro meta = metaAhorroService.crear(usuarioId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(MetaAhorroResponse.desde(meta));
    }

    @Operation(summary = "Listar mis metas de ahorro")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = MetaAhorroResponse.class)))
            ),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro")
    })
    @GetMapping
    public ResponseEntity<List<MetaAhorroResponse>> listar(@AuthenticationPrincipal Long usuarioId) {
        List<MetaAhorroResponse> metas = metaAhorroService.listar(usuarioId).stream()
                .map(MetaAhorroResponse::desde)
                .toList();
        return ResponseEntity.ok(metas);
    }

    @Operation(
            summary = "Actualizar una meta de ahorro",
            description = "Solo cambia montoObjetivo y fechaObjetivo. El nombre es inmutable: si el request trae "
                    + "un nombre distinto al guardado, se rechaza con 400."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Meta actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o intento de cambiar el nombre"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "La meta existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe una meta con ese id")
    })
    @PutMapping("/{id}")
    public ResponseEntity<MetaAhorroResponse> actualizar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody MetaAhorroRequest request
    ) {
        MetaAhorro meta = metaAhorroService.actualizar(id, usuarioId, request);
        return ResponseEntity.ok(MetaAhorroResponse.desde(meta));
    }

    @Operation(
            summary = "Eliminar una meta de ahorro",
            description = "Solo se puede eliminar si el saldo acumulado es exactamente 0. Si no se puede calcular "
                    + "el saldo, se rechaza con 503 en vez de borrar a ciegas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Meta eliminada"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "La meta existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe una meta con ese id"),
            @ApiResponse(responseCode = "409", description = "La meta todavia tiene saldo acumulado"),
            @ApiResponse(responseCode = "503", description = "No se pudo calcular el saldo acumulado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        metaAhorroService.eliminar(id, usuarioId, authorizationHeader);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Resumen de la meta (acumulado vs. objetivo)",
            description = "acumulado = INGRESOS - GASTOS de la categoria == nombre de la meta. Si la llamada a "
                    + "transacciones-service falla, igual responde 200 con calculoDisponible=false."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen de la meta"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "La meta existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe una meta con ese id")
    })
    @GetMapping("/{id}/resumen")
    public ResponseEntity<ResumenMetaAhorroResponse> resumen(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        ResumenMetaAhorroResponse resumen = metaAhorroService.obtenerResumen(id, usuarioId, authorizationHeader);
        return ResponseEntity.ok(resumen);
    }

    @Operation(
            summary = "Retirar (parcial o total) el acumulado de una meta",
            description = "Valida monto > 0 y monto <= saldo acumulado actual. Si no se puede calcular el saldo, "
                    + "503 (no retirar a ciegas). Si el monto supera el saldo, 409. Si la escritura en "
                    + "transacciones-service falla, 502 (el mensaje distingue 'no se realizo' de 'resultado "
                    + "incierto, revisa el saldo')."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Retiro aplicado; devuelve el resumen actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos"),
            @ApiResponse(responseCode = "401", description = "Falta el JWT o es invalido/expiro"),
            @ApiResponse(responseCode = "403", description = "La meta existe pero pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "No existe una meta con ese id"),
            @ApiResponse(responseCode = "409", description = "El monto supera el saldo acumulado"),
            @ApiResponse(responseCode = "502", description = "Fallo la escritura en transacciones-service"),
            @ApiResponse(responseCode = "503", description = "No se pudo calcular el saldo acumulado")
    })
    @PostMapping("/{id}/retiros")
    public ResponseEntity<ResumenMetaAhorroResponse> retirar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody RetiroRequest request,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        ResumenMetaAhorroResponse resumen = metaAhorroService.retirar(id, usuarioId, request, authorizationHeader);
        return ResponseEntity.ok(resumen);
    }
}
