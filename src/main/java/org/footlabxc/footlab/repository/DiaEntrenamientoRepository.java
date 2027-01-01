package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.DiaEntrenamiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiaEntrenamientoRepository extends JpaRepository<DiaEntrenamiento, Long> {
    List<DiaEntrenamiento> findByClubId(Long clubId);

    Optional<DiaEntrenamiento> findByClubIdAndFecha(Long clubId, LocalDate fecha);

    boolean existsByEntrenadorId(Long entrenadorId);
}
