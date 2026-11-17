package com.presupuestos.transacciones.repository;

import com.presupuestos.transacciones.entity.Transaccion;
import com.presupuestos.transacciones.entity.TipoTransaccion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {

    List<Transaccion> findByUsuarioId(Long usuarioId);

    List<Transaccion> findByUsuarioIdAndCategoriaAndMesAndAnio(
            Long usuarioId, String categoria, Integer mes, Integer anio
    );

    /**
     * Suma "monto" directo en la base de datos (no trae la lista completa a Java).
     * COALESCE(...,0) evita que devuelva null cuando no hay transacciones que cumplan el filtro.
     */
    @Query("SELECT COALESCE(SUM(t.monto), 0) FROM Transaccion t " +
            "WHERE t.usuarioId = :usuarioId AND t.categoria = :categoria " +
            "AND t.mes = :mes AND t.anio = :anio AND t.tipo = :tipo")
    BigDecimal sumarMontoPorUsuarioCategoriaMesAnioYTipo(
            @Param("usuarioId") Long usuarioId,
            @Param("categoria") String categoria,
            @Param("mes") Integer mes,
            @Param("anio") Integer anio,
            @Param("tipo") TipoTransaccion tipo
    );

    /**
     * Igual que sumarMontoPorUsuarioCategoriaMesAnioYTipo, pero para presupuestos con
     * periodicidad no mensual (QUINCENAL/PERSONALIZADO): filtra por rango de fecha en vez
     * de mes/anio.
     */
    @Query("SELECT COALESCE(SUM(t.monto), 0) FROM Transaccion t " +
            "WHERE t.usuarioId = :usuarioId AND t.categoria = :categoria " +
            "AND t.fecha BETWEEN :fechaInicio AND :fechaFin AND t.tipo = :tipo")
    BigDecimal sumarMontoPorUsuarioCategoriaRangoYTipo(
            @Param("usuarioId") Long usuarioId,
            @Param("categoria") String categoria,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin,
            @Param("tipo") TipoTransaccion tipo
    );

    /**
     * Sin filtro de periodo: para el acumulado de una meta de ahorro, que suma siempre
     * (no esta atada a un mes/anio/rango en particular).
     */
    @Query("SELECT COALESCE(SUM(t.monto), 0) FROM Transaccion t " +
            "WHERE t.usuarioId = :usuarioId AND t.categoria = :categoria AND t.tipo = :tipo")
    BigDecimal sumarMontoPorUsuarioCategoriaYTipo(
            @Param("usuarioId") Long usuarioId,
            @Param("categoria") String categoria,
            @Param("tipo") TipoTransaccion tipo
    );

}
