package cl.dsoto.services.impl;


import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.repositories.SubcategoryRepository;
import cl.dsoto.services.SubcategoryService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Created by root on 13-10-22.
 */
@RequestScoped
public class DefaultSubcategoryService implements SubcategoryService {

    @Inject
    private SubcategoryRepository subcategoryRepository;

    @Override
    public List<Subcategory> getAllSubcategories() {
        return subcategoryRepository.findAll();
    }

    @Transactional
    @Override
    public Subcategory saveSubcategory(Subcategory subcategory) {

        Optional<Subcategory> optionalPrevious = subcategoryRepository.findById(subcategory.getId());

        if(optionalPrevious.isPresent()) {
            Subcategory previous = optionalPrevious.get();
            previous.setActive(subcategory.isActive());
            previous.setName(subcategory.getName());
            previous.setDescription(subcategory.getDescription());

            return subcategoryRepository.save(previous);
        }
        else {
            return subcategoryRepository.save(subcategory);
        }
    }

    @Transactional
    @Override
    public void deleteSubcategory(Long id) {
        subcategoryRepository.deleteById(id);
    }

    @Override
    public Optional<Subcategory> getSubcategory(Long id) {
        return subcategoryRepository.findById(id);
    }

}
