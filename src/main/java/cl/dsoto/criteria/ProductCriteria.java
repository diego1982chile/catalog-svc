package cl.dsoto.criteria;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Category_;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Product_;
import cl.dsoto.data.entities.Subcategory_;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RequestScoped
public class ProductCriteria {

    @PersistenceContext
    EntityManager entityManager;

    public Page<Product> retrieveProducts(ProductFilter filter, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Product> query = cb.createQuery(Product.class);
        Root<Product> root = query.from(Product.class);
        List<Predicate> predicates = buildPredicatesFromFilter(filter, root, cb);
        query.where(predicates.toArray(new Predicate[predicates.size()]));

        // This query fetches the entries as per the Page Limit
        List<Product> result = entityManager.createQuery(query)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize()).getResultList();

        // Crear consulta de conteo
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Product> countRoot = countQuery.from(Product.class);
        countQuery.select(cb.countDistinct(countRoot));
        List<Predicate> countPredicates = buildPredicatesFromFilter(filter, countRoot, cb);
        countQuery.where(countPredicates.toArray(new Predicate[predicates.size()]));

        // Obtener el total de elementos
        Long totalCount = entityManager.createQuery(countQuery).getSingleResult();

        // Crear y devolver una página
        return new PageImpl<>(result, pageable, totalCount);
    }

    private List<Predicate> buildPredicatesFromFilter(ProductFilter filter, Root<Product> root, CriteriaBuilder cb) {
        List<Predicate> predicates = new ArrayList<>();
        // build sse specific predicate from filter
        if (filter != null ) {
            addSkusPredicate(root, cb, predicates, filter.getSkus());
            addNamePredicate(root, cb, predicates, filter.getName());
            addCategoriesPredicate(root, cb, predicates, filter.getCategories());
            addSubcategoriesPredicate(root, cb, predicates, filter.getSubcategories());
            addActivePredicate(root, cb, predicates, filter.getActive());
        }

        return predicates;
    }

    private void addSkusPredicate(Root<Product> root, CriteriaBuilder cb, List<Predicate> predicates, Set<String> skus) {
        if (CollectionUtils.isNotEmpty(skus)) {
            Predicate skusPredicate = root.get(Product_.SKU).in(skus);
            predicates.add(skusPredicate);
        }
    }

    private void addNamePredicate(Root<Product> root, CriteriaBuilder cb, List<Predicate> predicates, String name) {
        if (name != null && !name.isBlank()) {
            Predicate namePredicate = cb.like(cb.lower(root.get(Product_.NAME)), String.format("%%%s%%", name.toLowerCase()));
            predicates.add(namePredicate);
        }
    }

    private void addCategoriesPredicate(Root<Product> root, CriteriaBuilder cb, List<Predicate> predicates, Set<String> categories) {
        if (CollectionUtils.isNotEmpty(categories)) {
            Predicate categoriesPredicate = root.get(Product_.CATEGORY).get(Category_.NAME).in(categories);
            predicates.add(categoriesPredicate);
        }
    }

    private void addSubcategoriesPredicate(Root<Product> root, CriteriaBuilder cb, List<Predicate> predicates, Set<String> subcategories) {
        if (CollectionUtils.isNotEmpty(subcategories)) {
            Predicate skusPredicate = root.get(Product_.SUBCATEGORY).get(Subcategory_.NAME).in(subcategories);
            predicates.add(skusPredicate);
        }
    }

    private void addActivePredicate(Root<Product> root, CriteriaBuilder cb, List<Predicate> predicates, Boolean active) {
        if (active != null) {
            predicates.add(cb.equal(root.get(Product_.ACTIVE), active));
        }
    }

}
