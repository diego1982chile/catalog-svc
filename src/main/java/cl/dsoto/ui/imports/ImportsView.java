package cl.dsoto.ui.imports;

import cl.dsoto.ui.MainView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.RolesAllowed;

import java.util.Map;


import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import jakarta.inject.Inject;

@Route(value = "imports", layout = MainView.class)
@RolesAllowed({"ADMIN"})
@UIScoped
public class ImportsView extends VerticalLayout {

    @Inject
    ProductsImportView productsImportView;

    @Inject
    ThumbnailsImportView thumbnailsImportView;

    @PostConstruct
    protected void init() {
        addClassNames("alta-page", "alta-imports-page");
        setSizeFull();
        setPadding(true);
        setSpacing(false);

        H1 title = new H1("Imports");
        title.addClassName("m-0");

        Paragraph subtitle = new Paragraph("Load catalog data in bulk and review the parsed rows before saving.");
        subtitle.addClassNames("m-0", "alta-state-text");

        VerticalLayout heading = new VerticalLayout(title, subtitle);
        heading.addClassName("alta-page-heading");
        heading.setPadding(false);
        heading.setSpacing(false);

        Tab productsTab = new Tab("Products");
        Tab thumbnailsTab = new Tab("Thumbnails");

        Map<Tab, Component> tabsToComponents = Map.of(
                productsTab, productsImportView,
                thumbnailsTab, thumbnailsImportView
        );

        Tabs tabs = new Tabs(productsTab, thumbnailsTab);
        tabs.addClassName("alta-import-tabs");
        tabs.setWidthFull();

        Div content = new Div(productsImportView); // default visible
        content.addClassName("alta-import-content");
        content.setSizeFull();

        tabs.addSelectedChangeListener(event -> {
            content.removeAll();
            content.add(tabsToComponents.get(tabs.getSelectedTab()));
        });

        VerticalLayout shell = new VerticalLayout(tabs, content);
        shell.addClassNames("alta-panel", "alta-import-shell");
        shell.setPadding(false);
        shell.setSpacing(false);
        shell.setSizeFull();

        add(heading, shell);
        expand(shell);
        expand(content);
    }
}
