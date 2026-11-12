package com.presupuestos.presupuestos.repository;

import com.presupuestos.presupuestos.entity.Presupuesto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {

    List<Presupuesto> findByUsuarioId(Long usuarioId);

    boolean existsByUsuarioIdAndNombreCategoriaAndMesAndAnio(
            Long usuarioId, String nombreCategoria, Integer mes, Integer anio
    );

}
