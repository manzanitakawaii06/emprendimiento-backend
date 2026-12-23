
package com.example.demo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.demo.model.Category;
import com.example.demo.repository.CategoryRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // Obtener todas las categorias
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    // Buscar categoria por ID
    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    // Crear categoria
    public Category create(Category category) {
        category.setId(null);
        return categoryRepository.save(category);
    }

    // Actualizar categoria
    public Optional<Category> update(Long id, Category category) {
        return categoryRepository.findById(id).map(existing -> {
            existing.setName(category.getName());
            return categoryRepository.save(existing);
        });
    }

    // Eliminar categoria
    public boolean delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            return false;
        }

        categoryRepository.deleteById(id);
        return true;
    }

    // Comprobar si existe una categoria por su nombre
    public boolean existsByName(String name) {
        return categoryRepository.existsByNameIgnoreCase(name);
    }
}
