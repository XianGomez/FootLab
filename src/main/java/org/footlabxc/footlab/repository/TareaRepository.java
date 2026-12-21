package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Sesion;
import org.footlabxc.footlab.model.Tarea;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TareaRepository extends JpaRepository<Tarea, Long> {

}
