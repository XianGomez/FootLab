package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Tarea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long> {
    List<Tarea> findByDificultad(Dificultad dificultad);

    List<Tarea> findByJugadores(int jugadores);

    List<Tarea> findByJugadoresBetween(int minJugadores, int maxJugadores);

    List<Tarea> findByCreadorId(Long creadorId);

    List<Tarea> findByPublicadaTrue();

    List<Tarea> findByCreadorIdOrderByIdDesc(Long id);
}
