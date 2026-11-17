package com.presupuestos.presupuestos.service;

import com.presupuestos.presupuestos.client.TransaccionesClient;
import com.presupuestos.presupuestos.dto.MetaAhorroRequest;
import com.presupuestos.presupuestos.dto.ResumenMetaAhorroResponse;
import com.presupuestos.presupuestos.dto.RetiroRequest;
import com.presupuestos.presupuestos.entity.MetaAhorro;
import com.presupuestos.presupuestos.exception.AccesoDenegadoException;
import com.presupuestos.presupuestos.exception.DatosMetaInvalidaException;
import com.presupuestos.presupuestos.exception.MetaConSaldoException;
import com.presupuestos.presupuestos.exception.MetaDuplicadaException;
import com.presupuestos.presupuestos.exception.MetaNoEncontradaException;
import com.presupuestos.presupuestos.exception.NombreEnConflictoException;
import com.presupuestos.presupuestos.exception.SaldoInsuficienteException;
import com.presupuestos.presupuestos.exception.SaldoNoDisponibleException;
import com.presupuestos.presupuestos.repository.MetaAhorroRepository;
import com.presupuestos.presupuestos.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MetaAhorroService {

    private final MetaAhorroRepository metaAhorroRepository;
    private final PresupuestoRepository presupuestoRepository;
    private final TransaccionesClient transaccionesClient;

    public MetaAhorroService(
            MetaAhorroRepository metaAhorroRepository,
            PresupuestoRepository presupuestoRepository,
            TransaccionesClient transaccionesClient
    ) {
        this.metaAhorroRepository = metaAhorroRepository;
        this.presupuestoRepository = presupuestoRepository;
        this.transaccionesClient = transaccionesClient;
    }

    @Transactional
    public MetaAhorro crear(Long usuarioId, MetaAhorroRequest request) {
        validarNombreDisponible(usuarioId, request.getNombre());

        MetaAhorro meta = new MetaAhorro();
        meta.setUsuarioId(usuarioId);
        meta.setNombre(request.getNombre());
        meta.setMontoObjetivo(request.getMontoObjetivo());
        meta.setFechaObjetivo(request.getFechaObjetivo());

        return metaAhorroRepository.save(meta);
    }

    public List<MetaAhorro> listar(Long usuarioId) {
        return metaAhorroRepository.findByUsuarioId(usuarioId);
    }

    /**
     * El nombre de una meta es inmutable despues de creada: el PUT solo cambia
     * montoObjetivo/fechaObjetivo. Si el request trae un nombre distinto al guardado
     * (comparacion exacta, no case-insensitive) se rechaza como 400 en vez de ignorarlo
     * silenciosamente.
     */
    @Transactional
    public MetaAhorro actualizar(Long id, Long usuarioId, MetaAhorroRequest request) {
        MetaAhorro meta = obtenerVerificandoPertenencia(id, usuarioId);

        if (!meta.getNombre().equals(request.getNombre())) {
            throw new DatosMetaInvalidaException(
                    "El nombre de una meta no se puede editar despues de creada"
            );
        }

        meta.setMontoObjetivo(request.getMontoObjetivo());
        meta.setFechaObjetivo(request.getFechaObjetivo());

        return metaAhorroRepository.save(meta);
    }

    /**
     * Solo se puede eliminar con saldo exactamente 0. Si no se puede calcular el saldo
     * (transacciones-service no respondio) se rechaza con 503 en vez de asumir que esta
     * en 0 -- no se borra a ciegas. Las transacciones ya registradas en transacciones-
     * service NO se tocan (son de una base de datos completamente separada: no hay ningun
     * borrado en cascada posible ni necesario).
     */
    @Transactional
    public void eliminar(Long id, Long usuarioId, String authorizationHeader) {
        MetaAhorro meta = obtenerVerificandoPertenencia(id, usuarioId);

        BigDecimal acumulado = transaccionesClient.obtenerAcumulado(meta.getNombre(), authorizationHeader);
        if (acumulado == null) {
            throw new SaldoNoDisponibleException(
                    "No se pudo calcular el saldo acumulado; no es seguro eliminar la meta en este momento"
            );
        }

        if (acumulado.compareTo(BigDecimal.ZERO) != 0) {
            throw new MetaConSaldoException(acumulado);
        }

        metaAhorroRepository.delete(meta);
    }

    public ResumenMetaAhorroResponse obtenerResumen(Long id, Long usuarioId, String authorizationHeader) {
        MetaAhorro meta = obtenerVerificandoPertenencia(id, usuarioId);
        BigDecimal acumulado = transaccionesClient.obtenerAcumulado(meta.getNombre(), authorizationHeader);
        return ResumenMetaAhorroResponse.desde(meta, acumulado);
    }

    /**
     * Retiro parcial o total del acumulado de una meta. Antes de escribir nada, pide el
     * saldo actual: si no se puede calcular -> 503 (no retirar a ciegas); si el monto
     * pedido supera el saldo -> 409. Recien ahi llama a transacciones-service para crear
     * el GASTO (la primera escritura entre servicios de este proyecto -- ver
     * RetiroFallidoException para la distincion entre "no se realizo" y "resultado
     * incierto"). La respuesta se construye sin una tercera llamada:
     * acumuladoNuevo = acumuladoActual - monto.
     */
    public ResumenMetaAhorroResponse retirar(
            Long id, Long usuarioId, RetiroRequest request, String authorizationHeader
    ) {
        MetaAhorro meta = obtenerVerificandoPertenencia(id, usuarioId);

        BigDecimal acumuladoActual = transaccionesClient.obtenerAcumulado(meta.getNombre(), authorizationHeader);
        if (acumuladoActual == null) {
            throw new SaldoNoDisponibleException(
                    "No se pudo calcular el saldo acumulado; no es seguro procesar el retiro en este momento"
            );
        }

        if (request.getMonto().compareTo(acumuladoActual) > 0) {
            throw new SaldoInsuficienteException(request.getMonto(), acumuladoActual);
        }

        transaccionesClient.crearGastoDeRetiro(
                meta.getNombre(), request.getMonto(), request.getDescripcion(), authorizationHeader
        );

        BigDecimal acumuladoNuevo = acumuladoActual.subtract(request.getMonto());
        return ResumenMetaAhorroResponse.desde(meta, acumuladoNuevo);
    }

    /**
     * Un nombre de meta no puede coincidir (sin distinguir mayusculas) ni con otra meta
     * del mismo usuario ni con una categoria de presupuesto del mismo usuario.
     */
    private void validarNombreDisponible(Long usuarioId, String nombre) {
        if (metaAhorroRepository.existsByUsuarioIdAndNombreIgnoreCase(usuarioId, nombre)) {
            throw new MetaDuplicadaException(nombre);
        }
        if (presupuestoRepository.existsByUsuarioIdAndNombreCategoriaIgnoreCase(usuarioId, nombre)) {
            throw new NombreEnConflictoException(
                    "Ya existe un presupuesto con la categoria '" + nombre
                            + "'; no se puede usar el mismo nombre para una meta de ahorro"
            );
        }
    }

    /**
     * Busca la meta por id (404 si no existe) y verifica que pertenezca al usuario
     * autenticado (403 si es de otro usuario).
     */
    private MetaAhorro obtenerVerificandoPertenencia(Long id, Long usuarioId) {
        MetaAhorro meta = metaAhorroRepository.findById(id)
                .orElseThrow(() -> new MetaNoEncontradaException(id));

        if (!meta.getUsuarioId().equals(usuarioId)) {
            throw new AccesoDenegadoException("La meta de ahorro no pertenece al usuario autenticado");
        }

        return meta;
    }
}
