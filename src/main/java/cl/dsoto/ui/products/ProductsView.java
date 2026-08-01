package cl.dsoto.ui.products;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.ui.MainView;
import cl.dsoto.ui.widgets.InfiniteScroller;
import cl.dsoto.ui.widgets.ProductFilters;
import cl.dsoto.ui.widgets.ProductForm;
import cl.dsoto.ui.widgets.Sidebar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;

import java.util.HashSet;

@Route(value = "products", layout = MainView.class)
@RolesAllowed({"ADMIN"})
@UIScoped
public class ProductsView extends VerticalLayout { // implements BeforeEnterObserver {

    Product selectedProduct;

    private ProductFilter productFilter;

    @Inject
    Sidebar sidebar;

    @Inject
    ProductForm productForm;

    @Inject
    private ProductFilters productFilters;

    @Inject
    private InfiniteScroller infiniteScroller;

    @PostConstruct
    protected void init() {
        addClassNames("alta-page", "alta-products-page");
        setWidthFull();
        setHeightFull();
        selectedProduct = new Product();
        productFilter = ProductFilter.builder().skus(new HashSet<>()).build();

        sidebar.initialize("New Product",
                null,
                () -> {
                    productForm.saveProduct();
                    sidebar.close();
                },
                () -> {
                    //productForm.cancelProduct();
                    //infiniteScroller.resetScroller();
                },
                productForm.createForm(selectedProduct));

        add(sidebar);

        Button newProduct = new Button(new Icon(VaadinIcon.PLUS), e -> {
            sidebar.setTitle("New Product");
            productForm.setSelectedProduct(new Product());
            sidebar.open();
        });
        newProduct.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        newProduct.setTooltipText("Create product");

        getThemeList().clear();
        getThemeList().add("spacing-s");

        H1 title = new H1("Products");
        title.addClassName("m-0");
        Paragraph subtitle = new Paragraph("Browse, filter and edit catalog entries.");
        subtitle.addClassNames("m-0", "alta-state-text");

        VerticalLayout titleColumn = new VerticalLayout(title, subtitle);
        titleColumn.setPadding(false);
        titleColumn.setSpacing(false);
        titleColumn.setWidthFull();

        HorizontalLayout header = new HorizontalLayout(titleColumn, newProduct);
        header.setWidthFull();
        header.setJustifyContentMode(JustifyContentMode.BETWEEN);
        header.setAlignItems(Alignment.END);
        header.addClassName("alta-page-heading");
        add(header);

        infiniteScroller.setProductFilter(productFilter);
        productFilters.setProductFilter(productFilter);
        add(productFilters, infiniteScroller);
        setFlexGrow(1, infiniteScroller);
    }



    public ProductsView() {

    }

    public InfiniteScroller initializeScroller() {
        return infiniteScroller;
    }

    public ProductFilters initializeFilters() {
        return productFilters;
    }

    public Sidebar getSidebar() {
        return sidebar;
    }

}
