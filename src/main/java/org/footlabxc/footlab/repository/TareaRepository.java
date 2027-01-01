package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.Tarea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long> {

    interface TareaResumenView {
        Long getId();
        String getTitulo();
        int getJugadores();
        String getObjectivos();
        Dificultad getDificultad();
        String getImagenContentType();
    }

    @Query("""
           SELECT t.id AS id,
                  t.titulo AS titulo,
                  t.jugadores AS jugadores,
                  t.objectivos AS objectivos,
                  t.dificultad AS dificultad,
                  t.imagenContentType AS imagenContentType
           FROM Tarea t
           WHERE t.creador.id = :creadorId OR t.publicada = true
           """)
    List<TareaResumenView> findResumenDisponibles(@Param("creadorId") Long creadorId);

    @Query("""
           SELECT t.id AS id,
                  t.titulo AS titulo,
                  t.jugadores AS jugadores,
                  t.objectivos AS objectivos,
                  t.dificultad AS dificultad,
                  t.imagenContentType AS imagenContentType
           FROM Tarea t
           WHERE t.publicada = true
           """)
    List<TareaResumenView> findResumenPublicadas();

    List<Tarea> findByDificultad(Dificultad dificultad);

    List<Tarea> findByJugadores(int jugadores);

    List<Tarea> findByJugadoresBetween(int minJugadores, int maxJugadores);

    List<Tarea> findByCreadorId(Long creadorId);

    List<Tarea> findByPublicadaTrue();

    List<Tarea> findByCreadorIdOrderByIdDesc(Long id);

    Optional<Tarea> findById(Long id);

    boolean existsByCreadorIdAndTareaOrigenId(Long creadorId, Long tareaOrigenId);

    boolean existsByCreadorId(Long creadorId);

}