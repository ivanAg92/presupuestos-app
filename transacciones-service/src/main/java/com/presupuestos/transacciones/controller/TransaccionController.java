package com.presupuestos.transacciones.controller;

import com.presupuestos.transacciones.dto.ActualizarTransaccionRequest;
import com.presupuestos.transacciones.dto.TotalGastadoResponse;
import com.presupuestos.transacciones.dto.TotalPorCategoriaResponse;
import com.presupuestos.transacciones.dto.TransaccionRequest;
import com.presupuestos.transacciones.dto.TransaccionResponse;
import com.presupuestos.transacciones.entity.TipoTransaccion;
import com.presupuestos.transacciones.entity.Transaccion;
import com.presupuestos.transacciones.service.TransaccionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transacciones")
@SecurityRequirement(name = "bearerAuth")
public class TransaccionController {

    private final TransaccionService transaccionService;

    public TransaccionController(TransaccionService transaccionService) {
        this.transaccionService = transaccionService;
    }

    @PostMapping
    public ResponseEntity<TransaccionResponse> crear(
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody TransaccionRequest request
    ) {
        Transaccion transaccion = transaccionService.crear(usuarioId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TransaccionResponse.desde(transaccion));
    }

    @GetMapping
    public ResponseEntity<List<TransaccionResponse>> listar(@AuthenticationPrincipal Long usuarioId) {
        List<TransaccionResponse> transacciones = transaccionService.listar(usuarioId).stream()
                .map(TransaccionResponse::desde)
                .toList();
        return ResponseEntity.ok(transacciones);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransaccionResponse> actualizar(
            @PathVariable Long id,
            @AuthenticationPrincipal Long usuarioId,
            @Valid @RequestBody ActualizarTransaccionRequest request
    ) {
        Transaccion transaccion = transaccionService.actualizar(id, usuarioId, request);
        return ResponseEntity.ok(TransaccionResponse.desde(transaccion));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        transaccionService.eliminar(id, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/total-gastado")
    public ResponseEntity<TotalGastadoResponse> totalGastado(
            @AuthenticationPrincipal Long usuarioId,
            @RequestParam String categoria,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) Integer anio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin
    ) {
        BigDecimal totalGastado = transaccionService.calcularTotalGastado(
                usuarioId, categoria, mes, anio, fechaInicio, fechaFin
        );
        return ResponseEntity.ok(new TotalGastadoResponse(totalGastado));
    }

    @GetMapping("/total-por-categoria")
    public ResponseEntity<TotalPorCategoriaResponse> totalPorCategoria(
            @AuthenticationPrincipal Long usuarioId,
            @RequestParam String categoria,
            @RequestParam TipoTransaccion tipo
    ) {
        BigDecimal total = transaccionService.calcularTotalPorCategoria(usuarioId, categoria, tipo);
        return ResponseEntity.ok(new TotalPorCategoriaResponse(total));
    }
}
