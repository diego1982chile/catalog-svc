package cl.dsoto.ui.widgets;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import com.vaadin.quarkus.annotation.UIScoped;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.provider.SortDirection;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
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
    private MultiSelectComboBox<String> skuFilter;
    private ComboBox<String> nameFilter;
    private MultiSelectComboBox<Category> categoryFilter;
    private MultiSelectComboBox<Subcategory> subcategoryFilter;
    private Span activeFiltersSummary;

    @PostConstruct
    public void init() {
        addClassNames("alta-panel", "alta-filter-panel");
        activeFiltersSummary = new Span();
        activeFiltersSummary.addClassName("alta-state-text");

        Button searchButton = new Button(new Icon(VaadinIcon.SEARCH), e -> {
            infiniteScroller.setMoreDataAvailable(true);
            infiniteScroller.resetScroller();
        });
        searchButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        searchButton.setTooltipText("Refresh results");

        Button clearButton = new Button("Clear", new Icon(VaadinIcon.CLOSE_SMALL), e -> clearFilters());
        clearButton.setTooltipText("Clear filters");

        HorizontalLayout actions = new HorizontalLayout(searchButton, clearButton);
        actions.setSpacing(true);
        actions.setJustifyContentMode(FlexComponent.JustifyContentMode.END);

        HorizontalLayout footer = new HorizontalLayout(infiniteScroller.getResultSummary(), actions);
        footer.addClassName("alta-filter-footer");
        footer.setSpacing(true);
        footer.setWidthFull();
        footer.setAlignItems(FlexComponent.Alignment.CENTER);
        footer.expand(infiniteScroller.getResultSummary());

        skuFilter = new MultiSelectComboBox<>();
        skuFilter.setWidth("100%");
        skuFilter.setPlaceholder("SKU...");
        skuFilter.setClearButtonVisible(true);

        skuFilter.setItemsWithFilterConverter(
                query -> productService.findSkus(toSpringPageRequest(query), getFilter(query)),
                personSearchTerm -> personSearchTerm
        );

        skuFilter.addValueChangeListener(e -> {
            ensureFilter();
            productFilter.getSkus().clear();
            productFilter.getSkus().addAll(e.getValue());
            refreshSummary();
        });

        nameFilter = new ComboBox<>();
        nameFilter.setWidth("100%");
        nameFilter.setPlaceholder("Name...");
        nameFilter.setClearButtonVisible(true);

        nameFilter.setItemsWithFilterConverter(
                query -> productService.findNames(toSpringPageRequest(query), getFilter(query)),
                personSearchTerm -> personSearchTerm
        );

        nameFilter.addValueChangeListener(e -> {
            ensureFilter();
            productFilter.setName(e.getValue());
            refreshSummary();
        });

        categoryFilter = new MultiSelectComboBox<>();
        categoryFilter.setItems(categoryService.getAllCategories());
        categoryFilter.setPlaceholder("Category...");
        categoryFilter.setClearButtonVisible(true);

        categoryFilter.addValueChangeListener(e -> {
            ensureFilter();
            productFilter.setCategories(e.getValue().stream().map(Category::getName).collect(Collectors.toSet()));
            refreshSummary();
        });

        subcategoryFilter = new MultiSelectComboBox<>();
        subcategoryFilter.setItems(subcategoryService.getAllSubcategories());
        subcategoryFilter.setPlaceholder("Subcategory...");
        subcategoryFilter.setClearButtonVisible(true);

        subcategoryFilter.addValueChangeListener(e -> {
            ensureFilter();
            productFilter.setSubcategories(e.getValue().stream().map(Subcategory::getName).collect(Collectors.toSet()));
            refreshSummary();
        });

        setColspan(footer, 2);
        add(skuFilter);
        add(nameFilter);
        add(categoryFilter);
        add(subcategoryFilter);
        add(activeFiltersSummary);
        add(footer);
        refreshSummary();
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
        refreshSummary();
    }

    public void clearFilters() {
        if (productFilter == null) {
            return;
        }

        productFilter.setName(null);
        productFilter.setCategories(null);
        productFilter.setSubcategories(null);
        productFilter.getSkus().clear();
        productFilter.setActive(null);

        skuFilter.clear();
        nameFilter.clear();
        categoryFilter.clear();
        subcategoryFilter.clear();
        refreshSummary();
    }

    public Span getActiveFiltersSummary() {
        if (activeFiltersSummary == null) {
            activeFiltersSummary = new Span();
            activeFiltersSummary.addClassName("alta-state-text");
        }
        return activeFiltersSummary;
    }

    private void ensureFilter() {
        if (productFilter == null) {
            productFilter = ProductFilter.builder().skus(new java.util.HashSet<>()).build();
        }
    }

    private void refreshSummary() {
        if (activeFiltersSummary == null) {
            return;
        }

        activeFiltersSummary.setText(buildSummary());
    }

    private String buildSummary() {
        if (productFilter == null) {
            return "No filters applied";
        }

        List<String> items = new ArrayList<>();
        if (productFilter.getName() != null && !productFilter.getName().isBlank()) {
            items.add("Name: " + productFilter.getName());
        }
        if (productFilter.getSkus() != null && !productFilter.getSkus().isEmpty()) {
            items.add("SKU: " + productFilter.getSkus().size());
        }
        if (productFilter.getCategories() != null && !productFilter.getCategories().isEmpty()) {
            items.add("Categories: " + productFilter.getCategories().size());
        }
        if (productFilter.getSubcategories() != null && !productFilter.getSubcategories().isEmpty()) {
            items.add("Subcategories: " + productFilter.getSubcategories().size());
        }
        if (productFilter.getActive() != null) {
            items.add("Active: " + productFilter.getActive());
        }

        if (items.isEmpty()) {
            return "No filters applied";
        }

        return "Active filters: " + String.join(" | ", items);
    }
}
