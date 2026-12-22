package com.navarro.tienda.repository;

import com.navarro.tienda.model.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @Override
    @EntityGraph(attributePaths = {"roles"})
    List<AppUser> findAll();

    @Override
    @EntityGraph(attributePaths = {"roles"})
    Optional<AppUser> findById(Long id);

    @EntityGraph(attributePaths = {"roles"})
    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
