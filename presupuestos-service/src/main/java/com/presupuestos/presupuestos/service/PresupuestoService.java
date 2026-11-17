package com.presupuestos.presupuestos.service;

import com.presupuestos.presupuestos.client.TransaccionesClient;
import com.presupuestos.presupuestos.dto.ActualizarPresupuestoRequest;
import com.presupuestos.presupuestos.dto.PresupuestoRequest;
import com.presupuestos.presupuestos.dto.ResumenPresupuestoResponse;
import com.presupuestos.presupuestos.entity.Periodicidad;
import com.presupuestos.presupuestos.entity.Presupuesto;
import com.presupuestos.presupuestos.exception.AccesoDenegadoException;
import com.presupuestos.presupuestos.exception.DatosPresupuestoInvalidosException;
import com.presupuestos.presupuestos.exception.NombreEnConflictoException;
import com.presupuestos.presupuestos.exception.PresupuestoDuplicadoException;
import com.presupuestos.presupuestos.exception.PresupuestoNoEncontradoException;
import com.presupuestos.presupuestos.periodo.CalculadoraPeriodo;
import com.presupuestos.presupuestos.periodo.RangoFechas;
import com.presupuestos.presupuestos.repository.MetaAhorroRepository;
import com.presupuestos.presupuestos.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class PresupuestoService {

    private final PresupuestoRepository presupuestoRepository;
    private final MetaAhorroRepository metaAhorroRepository;
    private final TransaccionesClient transaccionesClient;
    // CalculadoraPeriodo es una clase pura (sin dependencias de Spring, ver su propio
    // Javadoc): se instancia directo, no hace falta registrarla como bean.
    private final CalculadoraPeriodo calculadoraPeriodo = new CalculadoraPeriodo();

    public PresupuestoService(
            PresupuestoRepository presupuestoRepository,
            MetaAhorroRepository metaAhorroRepository,
            TransaccionesClient transaccionesClient
    ) {
        this.presupuestoRepository = presupuestoRepository;
        this.metaAhorroRepository = metaAhorroRepository;
        this.transaccionesClient = transaccionesClient;
    }

    @Transactional
    public Presupuesto crear(Long usuarioId, PresupuestoRequest request) {
        // No puede llamarse igual (sin distinguir mayusculas) que una meta de ahorro ya
        // existente del mismo usuario. El chequeo inverso (en MetaAhorroService.crear) usa
        // la misma logica contra este repositorio. actualizar() no necesita este chequeo:
        // nombreCategoria es inmutable ahi, nunca se puede introducir una colision nueva.
        if (metaAhorroRepository.existsByUsuarioIdAndNombreIgnoreCase(usuarioId, request.getNombreCategoria())) {
            throw new NombreEnConflictoException(
                    "Ya existe una meta de ahorro llamada '" + request.getNombreCategoria()
                            + "'; no se puede usar el mismo nombre para un presupuesto"
            );
        }

        // Compatibilidad: si el cliente no manda periodicidad, se trata como MENSUAL.
        Periodicidad periodicidad = request.getPeriodicidad() != null
                ? request.getPeriodicidad()
                : Periodicidad.MENSUAL;

        RangoFechas rango = calcularRango(
                periodicidad, request.getMes(), request.getAnio(), request.getQuincena(),
                request.getFechaInicio(), request.getFechaFin()
        );

        validarSinTraslape(usuarioId, request.getNombreCategoria(), rango, null);

        Presupuesto presupuesto = new Presupuesto();
        presupuesto.setUsuarioId(usuarioId);
        presupuesto.setNombreCategoria(request.getNombreCategoria());
        presupuesto.setMontoLimiteMensual(request.getMontoLimiteMensual());
        presupuesto.setPeriodicidad(periodicidad);
        presupuesto.setFechaInicio(rango.inicio());
        presupuesto.setFechaFin(rango.fin());
        if (periodicidad == Periodicidad.MENSUAL) {
            presupuesto.setMes(request.getMes());
            presupuesto.setAnio(request.getAnio());
        }

        return presupuestoRepository.save(presupuesto);
    }

    public List<Presupuesto> listar(Long usuarioId) {
        return presupuestoRepository.findByUsuarioId(usuarioId);
    }

    @Transactional
    public Presupuesto actualizar(Long id, Long usuarioId, ActualizarPresupuestoRequest request) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);

        presupuesto.setMontoLimiteMensual(request.getMontoLimiteMensual());

        // Si el request no trae periodicidad, el periodo existente NO se toca (solo se
        // actualiza el monto, igual que antes). Esto es a proposito: el frontend actual
        // solo manda {montoLimiteMensual}, y tratar la ausencia de periodicidad como
        // "MENSUAL por defecto" aca (como SI hacemos en crear()) convertiria
        // silenciosamente cualquier presupuesto QUINCENAL/PERSONALIZADO en MENSUAL en
        // cuanto alguien editara el monto desde la UI actual.
        if (request.getPeriodicidad() != null) {
            RangoFechas rango = calcularRango(
                    request.getPeriodicidad(), request.getMes(), request.getAnio(), request.getQuincena(),
                    request.getFechaInicio(), request.getFechaFin()
            );

            validarSinTraslape(usuarioId, presupuesto.getNombreCategoria(), rango, id);

            presupuesto.setPeriodicidad(request.getPeriodicidad());
            presupuesto.setFechaInicio(rango.inicio());
            presupuesto.setFechaFin(rango.fin());
            if (request.getPeriodicidad() == Periodicidad.MENSUAL) {
                presupuesto.setMes(request.getMes());
                presupuesto.setAnio(request.getAnio());
            } else {
                presupuesto.setMes(null);
                presupuesto.setAnio(null);
            }
        }

        return presupuestoRepository.save(presupuesto);
    }

    @Transactional
    public void eliminar(Long id, Long usuarioId) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);
        presupuestoRepository.delete(presupuesto);
    }

    /**
     * Compara el limite del presupuesto contra lo realmente gastado. MENSUAL consulta
     * transacciones-service con mes/anio (igual que siempre); QUINCENAL/PERSONALIZADO
     * consultan con fechaInicio/fechaFin (el rango real del presupuesto). Misma regla de
     * pertenencia que actualizar/eliminar (404/403). Si la llamada a transacciones-service
     * falla, el resumen se devuelve igual (200) con calculoDisponible=false y los campos
     * de monto en null.
     */
    public ResumenPresupuestoResponse obtenerResumen(Long id, Long usuarioId, String authorizationHeader) {
        Presupuesto presupuesto = obtenerVerificandoPertenencia(id, usuarioId);

        BigDecimal totalGastado = presupuesto.getPeriodicidad() == Periodicidad.MENSUAL
                ? transaccionesClient.obtenerTotalGastado(
                        presupuesto.getNombreCategoria(), presupuesto.getMes(), presupuesto.getAnio(),
                        authorizationHeader
                )
                : transaccionesClient.obtenerTotalGastadoPorRango(
                        presupuesto.getNombreCategoria(), presupuesto.getFechaInicio(), presupuesto.getFechaFin(),
                        authorizationHeader
                );

        return ResumenPresupuestoResponse.desde(presupuesto, totalGastado);
    }

    /**
     * Valida que vengan los campos necesarios segun la periodicidad y delega el calculo
     * del rango en CalculadoraPeriodo. Cualquier IllegalArgumentException de ahi (quincena
     * invalida, fechaFin anterior a fechaInicio) se envuelve en
     * DatosPresupuestoInvalidosException para que el GlobalExceptionHandler la traduzca a 400.
     */
    private RangoFechas calcularRango(
            Periodicidad periodicidad, Integer mes, Integer anio, Integer quincena,
            LocalDate fechaInicio, LocalDate fechaFin
    ) {
        try {
            return switch (periodicidad) {
                case MENSUAL -> {
                    if (mes == null || anio == null) {
                        throw new DatosPresupuestoInvalidosException(
                                "Para periodicidad MENSUAL, mes y anio son obligatorios"
                        );
                    }
                    yield calculadoraPeriodo.calcularRangoMensual(anio, mes);
                }
                case QUINCENAL -> {
                    if (mes == null || anio == null || quincena == null) {
                        throw new DatosPresupuestoInvalidosException(
                                "Para periodicidad QUINCENAL, mes, anio y quincena son obligatorios"
                        );
                    }
                    yield calculadoraPeriodo.calcularRangoQuincenal(anio, mes, quincena);
                }
                case PERSONALIZADO -> {
                    if (fechaInicio == null || fechaFin == null) {
                        throw new DatosPresupuestoInvalidosException(
                                "Para periodicidad PERSONALIZADO, fechaInicio y fechaFin son obligatorios"
                        );
                    }
                    yield calculadoraPeriodo.crearRangoPersonalizado(fechaInicio, fechaFin);
                }
            };
        } catch (IllegalArgumentException ex) {
            throw new DatosPresupuestoInvalidosException(ex.getMessage());
        }
    }

    /**
     * Rechaza (409) si el nuevo rango se solapa con el de otro presupuesto existente de la
     * misma categoria/usuario. La comparacion es generica por fechas: un MENSUAL y un
     * QUINCENAL del mismo mes se chequean igual que dos QUINCENAL entre si.
     */
    private void validarSinTraslape(Long usuarioId, String nombreCategoria, RangoFechas nuevoRango, Long idAExcluir) {
        List<Presupuesto> existentes = presupuestoRepository.findByUsuarioIdAndNombreCategoria(
                usuarioId, nombreCategoria
        );

        for (Presupuesto existente : existentes) {
            if (idAExcluir != null && existente.getId().equals(idAExcluir)) {
                continue;
            }

            RangoFechas rangoExistente = new RangoFechas(existente.getFechaInicio(), existente.getFechaFin());
            if (calculadoraPeriodo.seSolapan(nuevoRango, rangoExistente)) {
                throw new PresupuestoDuplicadoException(nombreCategoria, nuevoRango.inicio(), nuevoRango.fin());
            }
        }
    }

    /**
     * Busca el presupuesto por id (404 si no existe) y verifica que pertenezca al usuario
     * autenticado (403 si es de otro usuario).
     */
    private Presupuesto obtenerVerificandoPertenencia(Long id, Long usuarioId) {
        Presupuesto presupuesto = presupuestoRepository.findById(id)
                .orElseThrow(() -> new PresupuestoNoEncontradoException(id));

        if (!presupuesto.getUsuarioId().equals(usuarioId)) {
            throw new AccesoDenegadoException("El presupuesto no pertenece al usuario autenticado");
        }

        return presupuesto;
    }
}
