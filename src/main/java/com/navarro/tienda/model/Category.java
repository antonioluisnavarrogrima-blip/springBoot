package com.navarro.tienda.model;
//Imports de paquetes necesarios de tipo utiles y de tipo bd

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

//Definimos con Lombok lo típico (getters setters y constructor)
@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Category {
    //Definición de campos con sus atributos y validaciones (incluyendo mensajes de error)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) //IDENTITY significa autoincremental
    private Long id;

    @NotBlank(message = "El nombre de la categoría es obligatorio")
    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 500)
    private String description;

    @OneToMany(mappedBy = "category", fetch = FetchType.LAZY)
    private List<Product> products = new ArrayList<>();

    public Category(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
