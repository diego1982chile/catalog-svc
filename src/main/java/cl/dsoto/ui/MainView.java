package cl.dsoto.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.security.RolesAllowed;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.vaadin.flow.component.applayout.AppLayout.Section;

@Route("main")
@RolesAllowed({"ADMIN"})
@UIScoped
public class MainView extends AppLayout { // implements BeforeEnterObserver {


    public MainView() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.addClassName("alta-shell-toggle");
        toggle.getElement().setAttribute("aria-label", "Toggle navigation");


        Image logo = new Image("images/catalog-svc-logo.svg", "CATALOG-SVC");
        logo.addClassName("alta-shell-logo");

        SideNav nav = new SideNav();
        nav.addClassName("alta-shell-nav");

        nav.addItem(new SideNavItem("Products", "products", VaadinIcon.CART.create()));
        nav.addItem(new SideNavItem("Imports", "imports", VaadinIcon.DATABASE.create()));

        //nav.addItem(new SideNavItem("Roles", "roles", VaadinIcon.BULLETS.create()));

        setPrimarySection(Section.DRAWER);

        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);
        scroller.addClassName("alta-shell-drawer");
        addToDrawer(scroller);

        setPrimarySection(Section.NAVBAR);

        Button logout = createLogout();
        logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button themeToggle = createThemeToggle();

        HorizontalLayout brand = new HorizontalLayout(toggle, logo);
        brand.addClassName("alta-shell-brand");
        brand.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        brand.setSpacing(false);

        HorizontalLayout header = new HorizontalLayout(brand, themeToggle, logout);
        header.addClassName("alta-shell-topbar");
        addToNavbar(header);

        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(brand);
        header.setWidth("100%");
        header.setPadding(true);
        header.setSpacing(false);
    }


    private Button createLogout() {
        Button logout = new Button("Log out");

        logout.addClickListener(e -> {
            try {
                HttpServletRequest request = VaadinServletRequest.getCurrent().getHttpServletRequest();
                HttpServletResponse response = VaadinServletResponse.getCurrent().getHttpServletResponse();
                Cookie jwtCookie = new Cookie("jwt", "");
                jwtCookie.setMaxAge(0);
                jwtCookie.setPath("/");
                jwtCookie.setSecure(request.isSecure());
                response.addCookie(jwtCookie);

                UI.getCurrent().getPage().setLocation("login");
            }
            catch (Exception ex) {
                Notification.show(ex.getMessage());
            }
        });

        return logout;
    }

    private Button createThemeToggle() {
        Button themeToggle = new Button(new Icon(VaadinIcon.ADJUST), event ->
                UI.getCurrent().getPage().executeJs("""
                        const nextDarkMode = !(window.CatalogTheme && window.CatalogTheme.isDark());
                        if (window.CatalogTheme) {
                          window.CatalogTheme.set(nextDarkMode);
                        }
                        """));
        themeToggle.addClassName("alta-theme-toggle");
        themeToggle.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        themeToggle.setAriaLabel("Toggle theme");
        themeToggle.setTooltipText("Toggle theme");
        return themeToggle;
    }
}
