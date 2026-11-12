package com.presupuestos.presupuestos.service;

import com.presupuestos.presupuestos.client.TransaccionesClient;
import com.presupuestos.presupuestos.dto.ActualizarMontoRequest;
import com.presupuestos.presupuestos.dto.PresupuestoRequest;
import com.presupuestos.presupuestos.dto.ResumenPresupuestoResponse;
import com.presupuestos.presupuestos.entity.Presupuesto;
import com.presupuestos.presupuestos.exception.AccesoDenegadoException;
import com.presupuestos.presupuestos.exception.PresupuestoDuplicadoException;
import com.presupuestos.presupuestos.exception.PresupuestoNoEncontradoException;
import com.presupuestos.presupuestos.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PresupuestoService {

    private final PresupuestoRepository presupuestoRepository;
    private final TransaccionesClient transaccionesClient;

    public PresupuestoService(PresupuestoRepository presupuestoRepository, TransaccionesClient transaccionesClient) {
        this.presupuestoRepository = presupuestoRepository;
        this.transaccionesClient = transaccionesClient;
    }

    @Transactional
    public Presupuesto crear(Long usuarioId, PresupuestoRequest request) {
        boolean yaExiste = presupuestoRepository.existsByUsuarioIdAndNombreCategoriaAndMesAndAnio(
                usuarioId, request.getNombreCategoria(), request.getMes(), request.getAnio()
        );
        if (yaExiste) {
            throw new PresupuestoDuplicadoException(request.getNombreCategoria(), request.getMes(), request.getAnio());
        }

        Presupuesto presupuesto = new Presupuesto(
                usuarioId,
                request.getNombreCategoria(),
                request.getMontoLimiteMensual(),
                request.getMes(),
                request.getAnio()
        );
        return presupuestoRepository.save(presupuesto);
    }

    public List<Presupuesto> listar(Long usuarioId) {
        return presupuestoRepository.findByUsuarioId(usuarioId);
    }

    @Transactional
    public Presupuesto actualizarMonto(Long id, Long usuarioId, ActualizarMontoRequest request) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);
        presupuesto.setMontoLimiteMensual(request.getMontoLimiteMensual());
        return presupuestoRepository.save(presupuesto);
    }

    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);
        presupuestoRepository.delete(presupuesto);
    }

    /**
     * Compara el limite del presupuesto contra lo realmente gastado (consultado en
     * transacciones-service, con la categoria/mes/anio DEL PROPIO presupuesto). Misma regla
     * de pertenencia que actualizarMonto/eliminar (404/403). Si la llamada a
     * transacciones-service falla, el resumen se devuelve igual (200) con
     * calculoDisponible=false y los campos de monto en null.
     */
    public ResumenPresupuestoResponse obtenerResumen(Long id, Long usuarioId, String authorizationHeader) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);

        BigDecimal totalGastado = transaccionesClient.obtenerTotalGastado(
                presupuesto.getNombreCategoria(),
                presupuesto.getMes(),
                presupuesto.getAnio(),
                authorizationHeader
        );

        return ResumenPresupuestoResponse.desde(presupuesto, totalGastado);
    }

    /**
     * Busca el presupuesto por id (404 si no existe) y verifica que pertenezca al usuario
     * autenticado (403 si es de otro usuario).
     */
    private Presupuesto obtenerVerificandoPertenencia(Long id, Long usuarioId) {
        Presupuesto presupuesto = presupuestoRepository.findById(id)
                .orElseThrow(() -> new PresupuestoNoEncontradoException(id));

        if (!presupuesto.getUsuarioId().equals(usuarioId)) {
            throw new AccesoDenegadoException();
        }

        return presupuesto;
    }
}
