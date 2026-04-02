package cl.dsoto.ui.products;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import cl.dsoto.ui.MainView;
import cl.dsoto.ui.widgets.CardsGrid;
import cl.dsoto.ui.widgets.InfiniteScroller;
import cl.dsoto.ui.widgets.ProductFilters;
import cl.dsoto.ui.widgets.ProductForm;
import cl.dsoto.ui.widgets.Sidebar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.HashSet;

@Route(value = "products", layout = MainView.class)
@RolesAllowed({"ADMIN"})
@UIScoped
public class ProductsView extends VerticalLayout { // implements BeforeEnterObserver {

    @Inject
    private ProductService productService;

    @Inject
    private CategoryService categoryService;

    @Inject
    private SubcategoryService subcategoryService;

    @Inject
    JsonWebToken jwt;

    Product selectedProduct;

    @Inject
    CardsGrid content;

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

        /*
        if (jwt == null || jwt.getName() == null) {
            throw new RuntimeException("Usuario no autenticado");
        }
        */
        selectedProduct = new Product();
        content = new CardsGrid();
        productFilter = ProductFilter.builder().skus(new HashSet<>()).build();

        TextField searchField = new TextField();
        searchField.setWidth("100%");
        searchField.setPlaceholder("Search");
        searchField.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        searchField.setValueChangeMode(ValueChangeMode.EAGER.EAGER);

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

        Button newProduct = new Button("New Product", e -> {
            sidebar.setTitle("New Product");
            productForm.setSelectedProduct(new Product());
            sidebar.open();
        });

        HorizontalLayout horizontalLayout = new HorizontalLayout(newProduct);
        horizontalLayout.getStyle().set("max-width","700px");
        getThemeList().clear();
        getThemeList().add("spacing-s");
        add(horizontalLayout);

        infiniteScroller.setProductFilter(productFilter);
        productFilters.setProductFilter(productFilter);

        add(productFilters);
        add(infiniteScroller);

        //getStyle().set("max-width", "1000px");
    }



    public ProductsView() {

    }

    private boolean matchesTerm(String value, String searchTerm) {
        return value.toLowerCase().contains(searchTerm.toLowerCase());
    }

    public void showErrorNotification(String message) {
        // Crea un ícono de información
        Icon infoIcon = new Icon(VaadinIcon.INFO_CIRCLE);
        infoIcon.setColor("white");
        // Ajusta el tamaño del ícono (ej. 32px x 32px)
        infoIcon.setSize("32px");

        // Crea el mensaje de texto
        Span messageText = new Span(message);

        // Combina el ícono y el mensaje en un HorizontalLayout
        HorizontalLayout layout = new HorizontalLayout(infoIcon, messageText);
        layout.setAlignItems(Alignment.CENTER);  // Alinea el ícono y el texto verticalmente

        // Establece un ancho fijo para el layout
        layout.setWidth("300px");

        // Crea la notificación
        Notification notification = new Notification(layout);

        // Añade un tema de "contraste" para que se destaque como informativa
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);

        // Configura la duración en milisegundos
        notification.setDuration(3000);

        // Muestra la notificación en el centro de la pantalla
        notification.setPosition(Notification.Position.TOP_END);

        // Muestra la notificación
        notification.open();
    }

    public void showInfoNotification(String message) {
        // Crea un ícono de información
        Icon infoIcon = new Icon(VaadinIcon.INFO_CIRCLE);
        infoIcon.setColor("white");
        // Ajusta el tamaño del ícono (ej. 32px x 32px)
        infoIcon.setSize("32px");

        // Crea el mensaje de texto
        Span messageText = new Span(message);

        // Combina el ícono y el mensaje en un HorizontalLayout
        HorizontalLayout layout = new HorizontalLayout(infoIcon, messageText);
        layout.setAlignItems(Alignment.CENTER);  // Alinea el ícono y el texto verticalmente

        // Establece un ancho fijo para el layout
        layout.setWidth("300px");

        // Crea la notificación
        Notification notification = new Notification(layout);

        // Añade un tema de "contraste" para que se destaque como informativa
        notification.addThemeVariants(NotificationVariant.LUMO_PRIMARY);

        // Configura la duración en milisegundos
        notification.setDuration(3000);

        // Muestra la notificación en el centro de la pantalla
        notification.setPosition(Notification.Position.TOP_END);

        // Muestra la notificación
        notification.open();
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

    /*
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        SecurityIdentity securityIdentity = (SecurityIdentity) VaadinService.getCurrentRequest().getWrappedSession().getAttribute("securityIdentity");

        if (!securityIdentity.getRoles().contains("ADMIN")) {
            event.rerouteTo(LoginView.class);
        }
    }
    */

}
