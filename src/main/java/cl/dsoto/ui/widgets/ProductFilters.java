package cl.dsoto.ui.widgets;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import com.vaadin.quarkus.annotation.UIScoped;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.provider.SortDirection;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.stream.Collectors;

@UIScoped
public class ProductFilters extends FormLayout {

    @Inject
    private CategoryService categoryService;

    @Inject
    private SubcategoryService subcategoryService;

    @Inject
    private ProductService productService;

    @Inject
    private InfiniteScroller infiniteScroller;

    private ProductFilter productFilter;

    @PostConstruct
    public void init() {
        Button searchButton = new Button("Search", e -> {
            infiniteScroller.setMoreDataAvailable(true);
            infiniteScroller.resetScroller();
        });
        HorizontalLayout horizontalLayout = new HorizontalLayout(searchButton);
        horizontalLayout.setWidthFull();
        horizontalLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);

        MultiSelectComboBox<Category> categoryFilter = new MultiSelectComboBox<>();
        categoryFilter.setItems(categoryService.getAllCategories());
        categoryFilter.setPlaceholder("Category...");

        categoryFilter.addValueChangeListener(e -> {
            productFilter.setCategories(e.getValue().stream().map(Category::getName).collect(Collectors.toSet()));
        });

        MultiSelectComboBox<Subcategory> subcategoryFilter = new MultiSelectComboBox<>();
        subcategoryFilter.setItems(subcategoryService.getAllSubcategories());
        subcategoryFilter.setPlaceholder("Subcategory...");

        subcategoryFilter.addValueChangeListener(e -> {
            productFilter.setSubcategories(e.getValue().stream().map(Subcategory::getName).collect(Collectors.toSet()));
        });

        MultiSelectComboBox<String> skuFilter = new MultiSelectComboBox<>();
        skuFilter.setWidth("100%");
        skuFilter.setPlaceholder("SKU...");

        skuFilter.setItemsWithFilterConverter(
                query -> productService.findSkus(toSpringPageRequest(query), getFilter(query)),
                personSearchTerm -> personSearchTerm
        );

        skuFilter.addValueChangeListener(e -> {
            productFilter.getSkus().clear();
            productFilter.getSkus().addAll(e.getValue());
        });

        ComboBox<String> nameFilter = new ComboBox<>();
        nameFilter.setWidth("100%");
        nameFilter.setPlaceholder("Name...");

        nameFilter.setItemsWithFilterConverter(
                query -> productService.findNames(toSpringPageRequest(query), getFilter(query)),
                personSearchTerm -> personSearchTerm
        );

        nameFilter.addValueChangeListener(e -> {
            productFilter.setName(e.getValue());
        });

        setColspan(horizontalLayout, 2);
        add(skuFilter);
        add(nameFilter);
        add(categoryFilter);
        add(subcategoryFilter);
        add(horizontalLayout);
        getStyle().set("padding-left", "5vh");
        getStyle().set("padding-right", "5vh");
    }

    public ProductFilters() {


    }

    private String getFilter(Query<?,String> query) {
        return query.getFilter().orElse(null);
    }

    static PageRequest toSpringPageRequest(Query<?, ?> vaadinQuery) {
        Sort sort = toSpringDataSort(vaadinQuery);
        return PageRequest.of(vaadinQuery.getPage(), vaadinQuery.getPageSize(), sort);
    }

    static Sort toSpringDataSort(Query<?, ?> vaadinQuery) {
        return Sort.by(vaadinQuery.getSortOrders().stream().map((so) -> {
            return so.getDirection() == SortDirection.ASCENDING ? Sort.Order.asc((String)so.getSorted()) : Sort.Order.desc((String)so.getSorted());
        }).collect(Collectors.toList()));
    }

    public void setProductFilter(ProductFilter productFilter) {
        this.productFilter = productFilter;
    }
}
