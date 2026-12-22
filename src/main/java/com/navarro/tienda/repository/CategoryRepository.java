package com.navarro.tienda.repository;

import com.navarro.tienda.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
