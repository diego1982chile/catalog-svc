package cl.dsoto.ui;

import cl.dsoto.clients.AuthClient;
import cl.dsoto.config.JWTTokenService;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.login.AbstractLogin;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.util.Map;

@Route("login")
@PageTitle("Login")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver,
        ComponentEventListener<AbstractLogin.LoginEvent> {

    private static final Logger LOGGER = Logger.getLogger(LoginView.class);
    private static final String INVALID_CREDENTIALS_TITLE = "Invalid credentials";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Check your username and password.";

    @Inject
    @RestClient
    AuthClient authClient;

    @Inject
    SecurityIdentity securityIdentity;

    @ConfigProperty(name = "service.jwt.issuer")
    String issuer;

    private final LoginForm login = new LoginForm();
    private final Button themeToggle;
    private boolean darkMode;

    public LoginView() {
        addClassNames("login-view", "alta-login-page");
        setSizeFull();
        getStyle()
                .set("align-items", "center")
                .set("box-sizing", "border-box")
                .set("display", "grid")
                .set("height", "100vh")
                .set("justify-content", "center")
                .set("min-height", "100vh")
                .set("padding", "var(--lumo-space-l)")
                .set("place-items", "center")
                .set("position", "relative");

        setJustifyContentMode(JustifyContentMode.CENTER);
        setAlignItems(Alignment.CENTER);

        themeToggle = createThemeToggle();
        themeToggle.addClassName("alta-login-theme-toggle");

        login.addLoginListener(this);
        login.setForgotPasswordButtonVisible(false);
        login.setI18n(createLoginI18n());

        H1 title = new H1("Catalog-SVC");
        title.addClassNames("m-0", "alta-login-title");
        title.getStyle().set("padding-right", "48px");

        Paragraph subtitle = new Paragraph("Administration console");
        subtitle.addClassNames("m-0", "alta-login-subtitle");

        Div panel = new Div(themeToggle, title, subtitle, login);
        panel.addClassNames("alta-panel", "alta-login-panel");

        add(panel);

        addAttachListener(event -> event.getUI().getPage()
                .executeJs("return window.CatalogTheme && window.CatalogTheme.isDark();")
                .then(Boolean.class, storedDarkMode -> {
                    darkMode = Boolean.TRUE.equals(storedDarkMode);
                    applyTheme(event.getUI());
                    updateThemeToggle();
                }));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent beforeEnterEvent) {
        if (beforeEnterEvent.getLocation()
                .getQueryParameters()
                .getParameters()
                .containsKey("error")) {
            login.showErrorMessage(INVALID_CREDENTIALS_TITLE, INVALID_CREDENTIALS_MESSAGE);
        }

        if (!securityIdentity.isAnonymous()) {
            beforeEnterEvent.rerouteTo("home");
        }

    }

    private LoginI18n createLoginI18n() {
        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("Sign in");
        i18n.getForm().setUsername("Username");
        i18n.getForm().setPassword("Password");
        i18n.getForm().setSubmit("Sign in");
        i18n.getForm().setForgotPassword("");
        i18n.getErrorMessage().setTitle(INVALID_CREDENTIALS_TITLE);
        i18n.getErrorMessage().setMessage(INVALID_CREDENTIALS_MESSAGE);
        return i18n;
    }

    private Button createThemeToggle() {
        Button button = new Button();
        button.addClassName("alta-theme-toggle");
        button.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY);
        button.addClickListener(event -> {
            darkMode = !darkMode;
            button.getUI().ifPresent(ui -> {
                applyTheme(ui);
                updateThemeToggle();
            });
        });
        updateThemeToggle(button, false);
        return button;
    }

    private void applyTheme(UI ui) {
        ui.getElement().getThemeList().set("dark", darkMode);
        ui.getPage().executeJs(
                "window.CatalogTheme ? window.CatalogTheme.set($0) : " +
                        "(document.documentElement.setAttribute('theme', $0 ? 'dark' : ''), " +
                        "localStorage.setItem('catalog-theme', $0 ? 'dark' : 'light'));",
                darkMode);
    }

    private void updateThemeToggle() {
        updateThemeToggle(themeToggle, darkMode);
    }

    private void updateThemeToggle(Button button, boolean darkMode) {
        button.setIcon(new Icon(darkMode ? VaadinIcon.SUN_O : VaadinIcon.MOON_O));
        button.getElement().setAttribute("title", darkMode ? "Use light mode" : "Use dark mode");
        button.getElement().setAttribute("aria-label", darkMode ? "Use light mode" : "Use dark mode");
    }

    @Override
    public void onComponentEvent(AbstractLogin.LoginEvent loginEvent) {

        try (Response response = authClient.login(issuer, loginEvent.getUsername(), loginEvent.getPassword())) {
            if (response.getStatus() == 200) {
                String token = response.readEntity(Map.class).get("token").toString();
                setJwtCookie(VaadinServletRequest.getCurrent().getHttpServletRequest(),
                        VaadinServletResponse.getCurrent().getHttpServletResponse(), token);

                getUI().ifPresent(ui -> {
                    String contextRoot = VaadinService.getCurrentRequest().getContextPath();
                    UI.getCurrent().getPage().setLocation(contextRoot + "/home");
                });
            } else {
                throw new RuntimeException("Login fallido: " + response.getStatus());
            }
        } catch (Exception e) {
            login.setEnabled(true);
            login.showErrorMessage(INVALID_CREDENTIALS_TITLE, INVALID_CREDENTIALS_MESSAGE);
            LOGGER.error(e.getMessage()); // Para depuración
        }

    }


    public void setJwtCookie(HttpServletRequest request, HttpServletResponse response, String jwtToken) {
        Cookie cookie = new Cookie("jwt", jwtToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setPath("/");
        cookie.setMaxAge(60 * 60);

        response.addCookie(cookie);
    }
}
