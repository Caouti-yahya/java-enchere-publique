package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant une catégorie d'items
 */
public class Category {
    private Integer id;
    private String name;
    private String description;
    private LocalDateTime createdAt;

    // Constructeur par défaut
    public Category() {
    }

    // Constructeur avec paramètres
    public Category(String name, String description) {
        this.name = name;
        this.description = description;
    }

    // Constructeur complet
    public Category(Integer id, String name, String description, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return name;
    }
}



