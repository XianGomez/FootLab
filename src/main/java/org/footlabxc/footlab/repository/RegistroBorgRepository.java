package org.footlabxc.footlab.repository;


import org.footlabxc.footlab.model.RegistroBorg;
import org.footlabxc.footlab.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RegistroBorgRepository extends JpaRepository<RegistroBorg, Long> {
    Optional<RegistroBorg> findFirstByUsuarioOrderByFechaHoraDesc(Usuario usuario);

    void deleteByUsuario(Usuario usuario);

}
