package com.navarro.tienda.model;
//Imports de paquetes necesarios de tipo utiles y de tipo bd

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

//Definimos con Lombok lo típico (getters setters y constructor)
@Entity
@Table(name = "tags")
@Getter
@Setter
@NoArgsConstructor
public class Tag {
    //Definición de campos con sus atributos y validaciones (incluyendo mensajes de error)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) //IDENTITY significa autoincremental
    private Long id;

    @NotBlank(message = "El nombre de la etiqueta es obligatorio")
    @Column(nullable = false, unique = true)
    private String name;

    @ManyToMany(mappedBy = "tags", fetch = FetchType.LAZY)
    private Set<Product> products = new HashSet<>(); //Evita duplicados mediante un conjunto sin índice

    public Tag(String name) {
        this.name = name;
    }
}
