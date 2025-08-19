package cl.dsoto.ui;

import cl.dsoto.ui.widgets.Sidebar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.security.RolesAllowed;

@Route(value = "home", layout = MainView.class)
@RolesAllowed({"ADMIN"})
@UIScoped
public class HomeView extends VerticalLayout { // implements BeforeEnterObserver {

    public HomeView() {
        add(new H1("Welcome to Catalog-Svc Admin"), new Paragraph("This is the manager for catalog service. Here you can add/load items to your products catalog."));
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
