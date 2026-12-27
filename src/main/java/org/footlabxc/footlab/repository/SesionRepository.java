package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SesionRepository extends JpaRepository<Sesion, Long> {
    List<Sesion> findByDiaEntrenamientoId(Long diaId);

}
