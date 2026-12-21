package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Club;
import org.footlabxc.footlab.model.EstadoUsuario;
import org.footlabxc.footlab.model.Rol;
import org.footlabxc.footlab.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);

    List<Usuario> findByClubAndRol(Club club, Rol rol);

    List<Usuario> findByEstadoOrderByIdDesc(EstadoUsuario estado);
}
