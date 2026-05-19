package cl.dsoto.services.impl;

import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.repositories.CategoryRepository;
import cl.dsoto.repositories.ProductRepository;
import cl.dsoto.repositories.SubcategoryRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultProductServiceTest {

    @Test
    void saveProductGeneratesFixedWidthSkuFromFirstFourLetters() throws Exception {
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        SubcategoryRepository subcategoryRepository = mock(SubcategoryRepository.class);

        Category category = Category.builder().id(1L).name("peripherals").build();
        Subcategory subcategory = Subcategory.builder().id(2L).name("keyboards").build();
        Product product = Product.builder()
                .name("café racer keyboard")
                .category(category)
                .subcategory(subcategory)
                .prices(new ArrayList<>(java.util.List.of(Price.builder().build())))
                .thumbnails(new ArrayList<>(java.util.List.of(Thumbnail.builder().build())))
                .build();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(subcategoryRepository.findById(2L)).thenReturn(Optional.of(subcategory));
        when(productRepository.findById(null)).thenReturn(Optional.empty());
        when(productRepository.existsById("010203010605")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DefaultProductService service = service(productRepository, categoryRepository, subcategoryRepository);

        Product saved = service.saveProduct(product);

        assertEquals("010203010605", saved.getSku());
    }

    @Test
    void saveProductPadsShortNamesWithZeros() throws Exception {
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        SubcategoryRepository subcategoryRepository = mock(SubcategoryRepository.class);

        Category category = Category.builder().id(1L).build();
        Subcategory subcategory = Subcategory.builder().id(2L).build();
        Product product = Product.builder()
                .name("TV")
                .category(category)
                .subcategory(subcategory)
                .prices(new ArrayList<>())
                .thumbnails(new ArrayList<>())
                .build();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(subcategoryRepository.findById(2L)).thenReturn(Optional.of(subcategory));
        when(productRepository.findById(null)).thenReturn(Optional.empty());
        when(productRepository.existsById("010220220000")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DefaultProductService service = service(productRepository, categoryRepository, subcategoryRepository);

        Product saved = service.saveProduct(product);

        assertEquals("010220220000", saved.getSku());
    }

    @Test
    void saveProductUsesSuffixVariantWhenBaseSkuExists() throws Exception {
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        SubcategoryRepository subcategoryRepository = mock(SubcategoryRepository.class);

        Category category = Category.builder().id(1L).build();
        Subcategory subcategory = Subcategory.builder().id(2L).build();
        Product product = Product.builder()
                .name("mouse")
                .category(category)
                .subcategory(subcategory)
                .prices(new ArrayList<>())
                .thumbnails(new ArrayList<>())
                .build();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(subcategoryRepository.findById(2L)).thenReturn(Optional.of(subcategory));
        when(productRepository.findById(null)).thenReturn(Optional.empty());
        when(productRepository.existsById("010213152119")).thenReturn(true);
        when(productRepository.existsById("010213152101")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DefaultProductService service = service(productRepository, categoryRepository, subcategoryRepository);

        Product saved = service.saveProduct(product);

        assertEquals("010213152101", saved.getSku());
    }

    private DefaultProductService service(ProductRepository productRepository,
                                          CategoryRepository categoryRepository,
                                          SubcategoryRepository subcategoryRepository) throws Exception {
        DefaultProductService service = new DefaultProductService();
        setField(service, "productRepository", productRepository);
        setField(service, "categoryRepository", categoryRepository);
        setField(service, "subcategoryRepository", subcategoryRepository);
        return service;
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
