package cl.dsoto.services.impl;


import cl.dsoto.data.entities.Category;
import cl.dsoto.repositories.CategoryRepository;
import cl.dsoto.services.CategoryService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Created by root on 13-10-22.
 */
@RequestScoped
public class DefaultCategoryService implements CategoryService {

    @Inject
    private CategoryRepository categoryRepository;

    @Override
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    @Override
    public Category saveCategory(Category category) {

        Optional<Category> optionalPrevious = categoryRepository.findById(category.getId());

        if(optionalPrevious.isPresent()) {
            Category previous = optionalPrevious.get();
            previous.setActive(category.isActive());
            previous.setName(category.getName());
            previous.setDescription(category.getDescription());

            return categoryRepository.save(previous);
        }
        else {
            return categoryRepository.save(category);
        }
    }

    @Transactional
    @Override
    public void deleteCategory(Long id) {
        categoryRepository.deleteById(id);
    }

    @Override
    public Optional<Category> getCategory(Long id) {
        return categoryRepository.findById(id);
    }

}
