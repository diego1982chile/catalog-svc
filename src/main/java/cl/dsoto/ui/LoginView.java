package cl.dsoto.ui;

import cl.dsoto.clients.AuthClient;
import cl.dsoto.config.JWTTokenService;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.login.AbstractLogin;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.notification.Notification;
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

    @Inject
    @RestClient
    AuthClient authClient;

    @Inject
    SecurityIdentity securityIdentity;

    @ConfigProperty(name = "service.jwt.issuer")
    String issuer;

    private final LoginForm login = new LoginForm();

    public LoginView() {
        addClassName("login-view");
        setSizeFull();

        setJustifyContentMode(JustifyContentMode.CENTER);
        setAlignItems(Alignment.CENTER);

        login.addLoginListener(this);

        add(new H1("Catalog Admin"), login);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent beforeEnterEvent) {
        if (beforeEnterEvent.getLocation()
                .getQueryParameters()
                .getParameters()
                .containsKey("error")) {
            login.setError(true);
        }

        if (!securityIdentity.isAnonymous()) {
            beforeEnterEvent.rerouteTo("home");
        }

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
            Notification.show("Invalid credentials");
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
