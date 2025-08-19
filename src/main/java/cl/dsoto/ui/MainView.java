package cl.dsoto.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;
import com.vaadin.flow.theme.Theme;
import com.vaadin.flow.theme.lumo.Lumo;
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.quarkus.annotation.UIScoped;
import io.quarkus.security.identity.CurrentIdentityAssociation;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.NewCookie;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Instant;
import java.util.Date;

@Route("main")
@RolesAllowed({"ADMIN"})
@UIScoped
public class MainView extends AppLayout { // implements BeforeEnterObserver {

    @ConfigProperty(name = "quarkus.http.auth.form.cookie-name")
    String cookieName;

    @Inject
    CurrentIdentityAssociation identity;


    public MainView() {

        /*
        if (identity.getIdentity().isAnonymous()) {
            UI.getCurrent().navigate("login"); // Redirigir a login si no está autenticado
        } else {

        }
        */

        DrawerToggle toggle = new DrawerToggle();


        H1 logo = new H1("Catalog-svc Admin");
        logo.addClassNames("text-l", "m-m");
        logo.getStyle().set("font-size", "var(--lumo-font-size-l)")
                .set("left", "var(--lumo-space-l)").set("margin", "0");

        SideNav nav = new SideNav();

        nav.addItem(new SideNavItem("Products", "products", VaadinIcon.CART.create()));
        nav.addItem(new SideNavItem("Imports", "imports", VaadinIcon.DATABASE.create()));

        //nav.addItem(new SideNavItem("Roles", "roles", VaadinIcon.BULLETS.create()));

        setPrimarySection(Section.DRAWER);

        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);
        addToDrawer(scroller);

        setPrimarySection(Section.NAVBAR);

        addToNavbar(toggle);

        // Crear el contenedor del Navbar
        HorizontalLayout navbar = new HorizontalLayout();
        navbar.setWidthFull();
        navbar.setPadding(true);
        navbar.setSpacing(true);

        Button logout = createLogout();

        HorizontalLayout header = new HorizontalLayout(logo, logout);

        header.getElement();

        addToNavbar(header);

        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(logo);
        header.setWidth("100%");
        header.addClassNames("py-0", "px-m");

        //addToNavbar(navbar);
    }


    private Button createLogout() {
        Button logout = new Button("Log out");

        logout.addClickListener(e -> {
            try {
                UI.getCurrent().getPage().setLocation("login");
                HttpServletRequest request = VaadinServletRequest.getCurrent().getHttpServletRequest();
                HttpServletResponse response = VaadinServletResponse.getCurrent().getHttpServletResponse();
                request.logout();

                // Aquí realizamos el logout
                UI.getCurrent().getSession().close();  // Cierra la sesión Vaadin

                VaadinService.getCurrentRequest().getWrappedSession().setAttribute("jwt", null);  // Limpia la sesión de Vaadin

                // También puedes invalidar la sesión si se está usando session-based authentication
                request.getSession().invalidate(); // Si estás usando sesiones basadas en servidor (no JWT)

                // Eliminar la cookie JWT configurándola con una fecha de expiración en el pasado
                Cookie jwtCookie = new Cookie("jwt", "");
                jwtCookie.setMaxAge(0);  // Esto asegura que la cookie se elimine
                jwtCookie.setPath("/");  // Asegura que la cookie sea válida para toda la aplicación
                jwtCookie.setSecure(false);  // Ponerlo en `true` si usas HTTPS, sino en `false`
                response.addCookie(jwtCookie);  // Agregar la cookie a la respuesta para eliminarla
            }
            catch (Exception ex) {
                Notification.show(ex.getMessage());
            }
        });

        return logout;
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
