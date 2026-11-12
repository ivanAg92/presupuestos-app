package com.presupuestos.transacciones.service;

import com.presupuestos.transacciones.dto.ActualizarTransaccionRequest;
import com.presupuestos.transacciones.dto.TransaccionRequest;
import com.presupuestos.transacciones.entity.TipoTransaccion;
import com.presupuestos.transacciones.entity.Transaccion;
import com.presupuestos.transacciones.exception.AccesoDenegadoException;
import com.presupuestos.transacciones.exception.TransaccionNoEncontradaException;
import com.presupuestos.transacciones.repository.TransaccionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransaccionService {

    private final TransaccionRepository transaccionRepository;

    public TransaccionService(TransaccionRepository transaccionRepository) {
        this.transaccionRepository = transaccionRepository;
    }

    @Transactional
    public Transaccion crear(Long usuarioId, TransaccionRequest request) {
        Transaccion transaccion = new Transaccion(
                usuarioId,
                request.getCategoria(),
                request.getTipo(),
                request.getMonto(),
                request.getDescripcion(),
                request.getFecha()
        );
        return transaccionRepository.save(transaccion);
    }

    public List<Transaccion> listar(Long usuarioId) {
        return transaccionRepository.findByUsuarioId(usuarioId);
    }

    /**
     * Suma solo las transacciones de tipo GASTO (las de tipo INGRESO no cuentan aca) para
     * el usuario, categoria, mes y anio dados. La suma se hace en la base de datos.
     */
    public BigDecimal calcularTotalGastado(Long usuarioId, String categoria, Integer mes, Integer anio) {
        return transaccionRepository.sumarMontoPorUsuarioCategoriaMesAnioYTipo(
                usuarioId, categoria, mes, anio, TipoTransaccion.GASTO
        );
    }

    @Transactional
    public Transaccion actualizar(Long id, Long usuarioId, ActualizarTransaccionRequest request) {
        Transaccion transaccion = obtenerVerificandoPertenencia(id, usuarioId);

        transaccion.setCategoria(request.getCategoria());
        transaccion.setTipo(request.getTipo());
        transaccion.setMonto(request.getMonto());
        transaccion.setDescripcion(request.getDescripcion());
        transaccion.setFecha(request.getFecha());
        // mes/anio se re-derivan solos en @PreUpdate a partir de la nueva fecha.

        return transaccionRepository.save(transaccion);
    }

    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        Transaccion transaccion = obtenerVerificandoPertenencia(id, usuarioId);
        transaccionRepository.delete(transaccion);
    }

    /**
     * Busca la transaccion por id (404 si no existe) y verifica que pertenezca al usuario
     * autenticado (403 si es de otro usuario).
     */
    private Transaccion obtenerVerificandoPertenencia(Long id, Long usuarioId) {
        Transaccion transaccion = transaccionRepository.findById(id)
                .orElseThrow(() -> new TransaccionNoEncontradaException(id));

        if (!transaccion.getUsuarioId().equals(usuarioId)) {
            throw new AccesoDenegadoException();
        }

        return transaccion;
    }
}
