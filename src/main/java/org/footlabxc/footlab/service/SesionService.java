package org.footlabxc.footlab.service;

import org.footlabxc.footlab.model.Categoria;
import org.footlabxc.footlab.model.Club;
import org.footlabxc.footlab.model.DiaEntrenamiento;
import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Tarea;
import org.footlabxc.footlab.model.Usuario;
import org.footlabxc.footlab.repository.DiaEntrenamientoRepository;
import org.footlabxc.footlab.repository.SesionRepository;
import org.footlabxc.footlab.repository.TareaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SesionService {

    private final DiaEntrenamientoRepository diaRepository;
    private final SesionRepository sesionRepository;
    private final TareaRepository tareaRepository;

    public SesionService(DiaEntrenamientoRepository diaRepository,
                         SesionRepository sesionRepository,
                         TareaRepository tareaRepository) {
        this.diaRepository = diaRepository;
        this.sesionRepository = sesionRepository;
        this.tareaRepository = tareaRepository;
    }

    @Transactional(readOnly = true)
    public List<Sesion> listarSesionesDeClub(Long clubId) {
        List<DiaEntrenamiento> dias = diaRepository.findByClubId(clubId);
        List<Sesion> resultado = new ArrayList<>();

        for (int i = 0; i < dias.size(); i++) {
            DiaEntrenamiento dia = dias.get(i);
            List<Sesion> sesiones = sesionRepository.findByDiaEntrenamientoId(dia.getId());
            for (int j = 0; j < sesiones.size(); j++) {
                resultado.add(sesiones.get(j));
            }
        }
        return resultado;
    }

    @Transactional
    public Sesion crearSesionEnFecha(Club club,
                                     Usuario entrenador,
                                     LocalDate fecha,
                                     LocalTime horaInicio,
                                     Categoria categoria,
                                     String titulo,
                                     String notas) {
        DiaEntrenamiento dia = diaRepository.findByClubIdAndFecha(club.getId(), fecha).orElse(null);
        if (dia == null) {
            dia = new DiaEntrenamiento();
            dia.setClub(club);
            dia.setEntrenador(entrenador);
            dia.setFecha(fecha);
            dia.setHoraInicio(horaInicio != null ? horaInicio : LocalTime.of(18, 0));
            dia.setCategoria(categoria);
            dia = diaRepository.save(dia);
        }

        Sesion sesion = new Sesion();
        sesion.setDiaEntrenamiento(dia);
        sesion.setTitulo(titulo);
        sesion.setHoraInicio(horaInicio);
        sesion.setNotas(notas);
        return sesionRepository.save(sesion);
    }

    @Transactional
    public void asignarTarea(Long sesionId, Long tareaId, Long clubId) {
        Sesion sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesion no encontrada"));

        Club clubSesion = sesion.getDiaEntrenamiento().getClub();
        if (clubSesion == null || !clubSesion.getId().equals(clubId)) {
            throw new SecurityException("La sesion no pertenece a tu club");
        }

        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new IllegalArgumentException("Tarea no encontrada"));

        List<Tarea> tareas = sesion.getTareas();
        boolean yaAsignada = false;
        for (int i = 0; i < tareas.size(); i++) {
            Tarea actual = tareas.get(i);
            if (actual.getId() != null && actual.getId().equals(tarea.getId())) {
                yaAsignada = true;
                break;
            }
        }

        if (!yaAsignada) {
            tareas.add(tarea);
            sesionRepository.save(sesion);
        }
    }

    @Transactional
    public void quitarTarea(Long sesionId, Long tareaId, Long clubId) {
        Sesion sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesion no encontrada"));

        Club clubSesion = sesion.getDiaEntrenamiento().getClub();
        if (clubSesion == null || !clubSesion.getId().equals(clubId)) {
            throw new SecurityException("La sesion no pertenece a tu club");
        }

        List<Tarea> tareas = sesion.getTareas();
        for (int i = tareas.size() - 1; i >= 0; i--) {
            Tarea actual = tareas.get(i);
            if (actual.getId() != null && actual.getId().equals(tareaId)) {
                tareas.remove(i);
            }
        }
        sesionRepository.save(sesion);
    }
}