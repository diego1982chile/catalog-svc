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
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.inject.Inject;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Response;
import org.apache.http.impl.client.CloseableHttpClient;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.util.Map;

@Route("login")
@PageTitle("Login")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver,
        ComponentEventListener<AbstractLogin.LoginEvent> {

    private static final String LOGIN_SUCCESS_URL = "/";

    private static final Logger LOGGER = Logger.getLogger(LoginView.class);

    @Inject
    @RestClient
    AuthClient authClient;

    @Inject
    JWTTokenService jwtTokenService;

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

        HttpServletRequest request = VaadinServletRequest.getCurrent().getHttpServletRequest();
        HttpServletResponse response = VaadinServletResponse.getCurrent().getHttpServletResponse();

        // Eliminar la cookie JWT configurándola con una fecha de expiración en el pasado
        Cookie jwtCookie = new Cookie("jwt", "");
        jwtCookie.setMaxAge(0);  // Esto asegura que la cookie se elimine
        jwtCookie.setPath("/");  // Asegura que la cookie sea válida para toda la aplicación
        jwtCookie.setSecure(false);  // Ponerlo en `true` si usas HTTPS, sino en `false`
        response.addCookie(jwtCookie);  // Agregar la cookie a la respuesta para eliminarla

    }

    @Override
    public void onComponentEvent(AbstractLogin.LoginEvent loginEvent) {

        try (Response response = authClient.login(issuer, loginEvent.getUsername(), loginEvent.getPassword())) {
            if (response.getStatus() == 200) {
                String token = response.readEntity(Map.class).get("token").toString();
                // Si la autenticación es exitosa, establecer un atributo en la sesión de Vaadin
                UI.getCurrent().getSession().setAttribute("isLoggedIn", true);

                // Almacenar el JWT en la sesión de Vaadin
                VaadinSession.getCurrent().setAttribute("jwt", token);

                // Establecer la cookie (si es necesario) - Si usas cookie, puedes seguir el mismo enfoque
                setJwtCookie(VaadinServletRequest.getCurrent().getHttpServletRequest(),
                        VaadinServletResponse.getCurrent().getHttpServletResponse(), token);

                // Navegar a la página de inicio u otra vista
                getUI().ifPresent(ui -> {
                    //ui.navigate("home");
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
        // Crear la cookie que contiene el JWT
        Cookie cookie = new Cookie("jwt", jwtToken);
        cookie.setHttpOnly(true);  // Hace que la cookie solo sea accesible desde el servidor
        cookie.setSecure(true);    // Solo se enviará a través de HTTPS
        cookie.setPath("/");       // La cookie es válida para todo el dominio
        cookie.setMaxAge(60 * 60);  // La cookie durará 1 día

        // Añadir la cookie a la respuesta HTTP
        response.addCookie(cookie);
        request.setAttribute("set-cookie", "jwt=" + cookie);
        VaadinService.getCurrentResponse().addCookie(cookie);
        VaadinService.getCurrentRequest().setAttribute("set-cookie", "jwt=" + cookie);
    }
}
