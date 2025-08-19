package cl.dsoto.services;


import cl.dsoto.data.entities.Subcategory;

import java.util.List;
import java.util.Optional;

/**
 * Created by root on 13-10-22.
 */
public interface SubcategoryService {

    public List<Subcategory> getAllSubcategories();

    public Subcategory saveSubcategory(Subcategory category);

    public void deleteSubcategory(Long id);

    public Optional<Subcategory> getSubcategory(Long id);
}
