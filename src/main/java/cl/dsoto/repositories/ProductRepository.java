package cl.dsoto.repositories;

import cl.dsoto.data.entities.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, String> {

    @Query(
            value = "SELECT p.sku FROM Product p WHERE p.active = true AND lower(p.sku) LIKE lower(CONCAT('%', :filter, '%')) ORDER BY p.sku",
            countQuery = "SELECT COUNT(p) FROM Product p WHERE p.active = true AND lower(p.sku) LIKE lower(CONCAT('%', :filter, '%'))"
    )
    Page<String> findSkus(Pageable pageable, @Param("filter") String filter);

    @Query("select count(p.sku) FROM Product p where p.active = true and (:filter IS NULL OR :filter = '' OR lower(p.sku) LIKE lower(:filter))")
    Long countSkus(@Param("filter") String filter);

    @Query(
            value = "SELECT distinct p.name FROM Product p WHERE p.active = true AND lower(p.name) LIKE lower(CONCAT('%', :filter, '%')) ORDER BY p.name",
            countQuery = "SELECT COUNT(p) FROM Product p WHERE p.active = true AND lower(p.name) LIKE lower(CONCAT('%', :filter, '%'))"
    )
    Page<String> findNames(Pageable pageable, @Param("filter") String filter);

    @Query("select count(p.name) FROM Product p where p.active = true and (:filter IS NULL OR :filter = '' OR lower(p.name) LIKE lower(:filter))")
    Long countNames(@Param("filter") String filter);

    @Query("select count(p.sku) FROM Product p where p.active = true and p.category.id = :category and p.subcategory.id = :subcategory")
    Long countSkusBySubcategory(@Param("category") long category, @Param("subcategory") long subcategory);
}
