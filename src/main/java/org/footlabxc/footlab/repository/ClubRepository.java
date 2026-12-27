package org.footlabxc.footlab.repository;

import org.footlabxc.footlab.model.Club;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClubRepository extends JpaRepository<Club, Long> {

    boolean existsByNombreIgnoreCase(String nombre);
}