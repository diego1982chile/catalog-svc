package cl.dsoto.services;


import cl.dsoto.data.entities.Category;

import java.util.List;
import java.util.Optional;

/**
 * Created by root on 13-10-22.
 */
public interface CategoryService {

    public List<Category> getAllCategories();

    public Category saveCategory(Category category);

    public void deleteCategory(Long id);

    public Optional<Category> getCategory(Long id);
}
