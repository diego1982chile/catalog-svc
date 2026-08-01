package cl.dsoto.ui;

import cl.dsoto.services.CategoryService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.security.RolesAllowed;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

@Route(value = "home", layout = MainView.class)
@RolesAllowed({"ADMIN"})
@UIScoped
public class HomeView extends VerticalLayout {

    @Inject
    private ProductService productService;

    @Inject
    private CategoryService categoryService;

    @Inject
    private SubcategoryService subcategoryService;

    @PostConstruct
    public void init() {
        configureView();

        add(createHeading(), createMetrics(), createActions(), createOverview());
    }

    private void configureView() {
        addClassNames("alta-page", "alta-home");
        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set("gap", "var(--lumo-space-l)");
    }

    private VerticalLayout createHeading() {
        H1 title = new H1("Catalog administration");
        title.addClassNames("m-0");

        Paragraph subtitle = new Paragraph("Manage products, imports, categories, and catalog structure from one place.");
        subtitle.addClassNames("m-0", "alta-state-text");

        VerticalLayout heading = new VerticalLayout(title, subtitle);
        heading.addClassName("alta-page-heading");
        heading.setPadding(false);
        heading.setSpacing(false);
        return heading;
    }

    private HorizontalLayout createMetrics() {
        HorizontalLayout metrics = new HorizontalLayout(
                metric("Products", String.valueOf(productService.getAllProducts().size()), "Catalog entries available"),
                metric("Categories", String.valueOf(categoryService.getAllCategories().size()), "Top-level product groups"),
                metric("Subcategories", String.valueOf(subcategoryService.getAllSubcategories().size()), "Detailed catalog segments")
        );
        metrics.addClassName("alta-card-row");
        metrics.setWidthFull();
        metrics.setSpacing(true);
        metrics.setAlignItems(FlexComponent.Alignment.STRETCH);
        return metrics;
    }

    private HorizontalLayout createActions() {
        HorizontalLayout actions = new HorizontalLayout(
                action("Manage products", "Browse, filter, create and edit product records.", VaadinIcon.CART, "products", true),
                action("Run imports", "Load products and thumbnails in bulk workflows.", VaadinIcon.DATABASE, "imports", false)
        );
        actions.addClassName("alta-card-row");
        actions.setWidthFull();
        actions.setSpacing(true);
        actions.setAlignItems(FlexComponent.Alignment.STRETCH);
        return actions;
    }

    private Div createOverview() {
        Span title = new Span("Operational flow");
        title.addClassName("alta-overview-title");

        Paragraph description = new Paragraph(
                "Start with product maintenance for day-to-day edits, then use imports for larger catalog updates. Metrics above reflect current persisted data."
        );
        description.addClassNames("m-0", "alta-state-text");

        Div overview = new Div(title, description);
        overview.addClassNames("alta-panel", "alta-home-overview");
        return overview;
    }

    private Div metric(String label, String value, String caption) {
        Span labelText = new Span(label);
        labelText.addClassNames("text-s", "alta-state-text");

        Span valueText = new Span(value);
        valueText.addClassName("alta-home-metric-value");

        Span captionText = new Span(caption);
        captionText.addClassNames("text-s", "alta-state-text");

        Div card = new Div(labelText, valueText, captionText);
        card.addClassNames("alta-card", "alta-metric-card");
        return card;
    }

    private Div action(String title, String description, VaadinIcon icon, String route, boolean primary) {
        Span titleText = new Span(title);
        titleText.addClassName("alta-action-title");

        Paragraph descriptionText = new Paragraph(description);
        descriptionText.addClassNames("m-0", "text-s", "alta-state-text");

        Button button = new Button("Open", icon.create());
        if (primary) {
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }
        button.addClickListener(event -> getUI().ifPresent(ui -> ui.navigate(route)));

        VerticalLayout copy = new VerticalLayout(titleText, descriptionText);
        copy.setPadding(false);
        copy.setSpacing(false);

        HorizontalLayout content = new HorizontalLayout(copy, button);
        content.setWidthFull();
        content.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        content.expand(copy);

        Div card = new Div(content);
        card.addClassNames("alta-card", "alta-action-card");
        return card;
    }

}
