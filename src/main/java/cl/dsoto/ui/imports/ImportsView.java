package cl.dsoto.ui.imports;

import cl.dsoto.ui.MainView;
import com.vaadin.flow.component.Component;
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
        setSizeFull();

        Tab productsTab = new Tab("Import Products");
        Tab thumbnailsTab = new Tab("Import Thumbnails");

        Map<Tab, Component> tabsToComponents = Map.of(
                productsTab, productsImportView,
                thumbnailsTab, thumbnailsImportView
        );

        Tabs tabs = new Tabs(productsTab, thumbnailsTab);
        tabs.setWidthFull();

        Div content = new Div(productsImportView); // default visible
        content.setSizeFull();

        tabs.addSelectedChangeListener(event -> {
            content.removeAll();
            content.add(tabsToComponents.get(tabs.getSelectedTab()));
        });

        add(tabs, content);
        expand(content);
    }
}

