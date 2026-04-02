package cl.dsoto.services.impl;


import cl.dsoto.criteria.ProductCriteria;
import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.model.ProductImportDTO;
import cl.dsoto.repositories.CategoryRepository;
import cl.dsoto.repositories.ProductRepository;
import cl.dsoto.repositories.SubcategoryRepository;
import cl.dsoto.services.ImageService;
import cl.dsoto.services.ProductService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Created by root on 13-10-22.
 */
@RequestScoped
public class DefaultProductService implements ProductService {

    @Inject
    private ProductRepository productRepository;

    @Inject
    private CategoryRepository categoryRepository;

    @Inject
    private SubcategoryRepository subcategoryRepository;

    @Inject
    private ImageService imageService;

    @Inject
    private ProductCriteria productCriteria;

    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll().subList(0, 10);
    }

    @Override
    @Transactional
    public Product saveProduct(Product product) {
        // Asegurar que usamos entidades "managed" desde los repositorios
        Category managedCategory = categoryRepository.findById(product.getCategory().getId())
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));

        Subcategory managedSubcategory = subcategoryRepository.findById(product.getSubcategory().getId())
                .orElseThrow(() -> new IllegalArgumentException("Subcategoría no encontrada"));

        product.setCategory(managedCategory);
        product.setSubcategory(managedSubcategory);

        Optional<Product> optionalPrevious = productRepository.findById(product.getSku());

        if (optionalPrevious.isPresent()) {
            Product previous = optionalPrevious.get();

            previous.setThumbnails(product.getThumbnails());
            previous.setPrices(product.getPrices());
            previous.setSku(product.getSku());
            previous.setCategory(managedCategory);
            previous.setSubcategory(managedSubcategory);
            previous.setName(product.getName());
            previous.setDescription(product.getDescription());

            return productRepository.save(previous);
        } else {
            String sku = String.format("%02d", managedCategory.getId());
            sku = sku + String.format("%02d", managedSubcategory.getId());
            Long countSkus = productRepository.countSkusBySubcategory(managedCategory.getId(), managedSubcategory.getId());
            countSkus++;
            sku = sku + String.format("%03d", countSkus);

            product.setSku(sku);
            product.setActive(true);

            for (Price price : product.getPrices()) {
                price.setId(null);
            }
            for (Thumbnail thumbnail : product.getThumbnails()) {
                thumbnail.setId(null);
            }

            return productRepository.save(product);
        }
    }


    @Override
    public Product createProduct() {

        return Product.builder().prices(new ArrayList<>()).thumbnails(new ArrayList<>()).build();

    }

    public Product map(ProductImportDTO productImportDTO) {
        String categoryName = productImportDTO.getCategory();
        Optional<Category> category = categoryRepository.findByName(categoryName);

        String subcategoryName = productImportDTO.getSubcategory();
        Optional<Subcategory> subcategory = subcategoryRepository.findByName(subcategoryName);
        Product p = new Product();
        p.setCategory(category.orElseGet(() -> categoryRepository.save(Category.fromName(categoryName))));
        p.setSubcategory(subcategory.orElseGet(() -> subcategoryRepository.save(Subcategory.fromName(subcategoryName))));
        p.setName(productImportDTO.getName());
        p.setDescription(productImportDTO.getDescription());

        byte[] image = imageService.findImage(productImportDTO.getName());

        p.setThumbnails(Collections.singletonList(Thumbnail.builder()
                .name(productImportDTO.getName().replace(" ", "_").concat("_1"))
                .image(image)
                .build()));
        p.setPrices(Collections.singletonList(Price.builder()
                .subtotal(productImportDTO.getPrice())
                .tax(productImportDTO.getPrice().multiply(BigDecimal.valueOf(0.1)))
                .total(productImportDTO.getPrice().multiply(BigDecimal.valueOf(1.1)))
                .valid(true)
                .build()));

        String sku = String.format("%02d", categoryRepository.findByName(categoryName).get().getId());
        sku = sku + String.format("%02d", subcategoryRepository.findByName(subcategoryName).get().getId());
        Long countSkus = productRepository.countSkusBySubcategory(categoryRepository.findByName(categoryName).get().getId(),
                subcategoryRepository.findByName(subcategoryName).get().getId());
        countSkus++;
        sku = sku + String.format("%03d", countSkus);

        p.setSku(sku);

        return p;
    }

    @Transactional
    @Override
    public void deleteProduct(String id) {
        productRepository.deleteById(id);
    }

    @Transactional
    @Override
    public void clear() {
        productRepository.deleteAll();
    }

    @Override
    public Optional<Product> getProduct(String sku) {
        return productRepository.findById(sku);
    }


    @Transactional
    @Override
    public List<Product> getProducts(ProductFilter filter, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());

        // Retrieve page of entries (sku, date, name) based on filter criteria
        return productCriteria.retrieveProducts(filter, pageable).getContent();
    }

    @Transactional
    @Override
    public Page<Product> getProductsPaginated(ProductFilter filter, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());

        // Retrieve page of entries (sku, date, name) based on filter criteria
        return productCriteria.retrieveProducts(filter, pageable);
    }

    @Override
    public Stream<String> findSkus(PageRequest pageRequest, String filter) {
        return productRepository.findSkus(pageRequest, filter).getContent().stream();
    }

    @Override
    public int countSkus(String filter) {
        return productRepository.countSkus(filter).intValue();
    }

    @Override
    public Stream<String> findNames(PageRequest pageRequest, String filter) {
        return productRepository.findNames(pageRequest, filter).getContent().stream();
    }

    @Override
    public int countNames(String filter) {
        return productRepository.countNames(filter).intValue();
    }
}
