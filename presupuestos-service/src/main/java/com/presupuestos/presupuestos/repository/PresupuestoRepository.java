package com.presupuestos.presupuestos.repository;

import com.presupuestos.presupuestos.entity.Presupuesto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {

    List<Presupuesto> findByUsuarioId(Long usuarioId);

    /**
     * Candidatos para el chequeo de traslape: todos los presupuestos de esa categoria para
     * ese usuario, sin importar la periodicidad (la comparacion de rangos es generica).
     */
    List<Presupuesto> findByUsuarioIdAndNombreCategoria(Long usuarioId, String nombreCategoria);

    /**
     * Para el chequeo cruzado de nombres con MetaAhorro (una meta no puede llamarse igual,
     * sin distinguir mayusculas, que una categoria de presupuesto del mismo usuario).
     */
    boolean existsByUsuarioIdAndNombreCategoriaIgnoreCase(Long usuarioId, String nombreCategoria);

}
