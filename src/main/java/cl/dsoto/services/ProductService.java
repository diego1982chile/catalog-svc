package cl.dsoto.services;


import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.model.ProductImportDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Created by root on 13-10-22.
 */
public interface ProductService {

    public List<Product> getAllProducts();

    public Product saveProduct(Product product);

    public Product createProduct();

    public void deleteProduct(String id);

    public void clear();

    public Optional<Product> getProduct(String id);

    public List<Product> getProducts(ProductFilter filter, int page, int size);

    public Page<Product> getProductsPaginated(ProductFilter filter, int page, int size);

    Stream<String> findSkus(PageRequest pageRequest, String filter);

    int countSkus(String filter);

    Stream<String> findNames(PageRequest pageRequest, String filter);

    int countNames(String filter);

    Product map(ProductImportDTO productImportDTO);
}
