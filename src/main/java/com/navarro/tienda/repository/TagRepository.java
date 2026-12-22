package com.navarro.tienda.repository;

import com.navarro.tienda.model.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {
}
