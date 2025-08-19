package cl.dsoto.config;

import cl.dsoto.ui.AccessDeniedView;
import cl.dsoto.ui.HomeView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.AuthenticationRequest;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@ApplicationScoped
public class VaadinSecurityServiceInitListener { // implements VaadinServiceInitListener {

    @Inject
    AccessAnnotationChecker accessChecker;

    @Inject
    SecurityIdentity securityIdentity;

    @Inject
    JWTTokenService tokenService;

    @Inject
    JWTParser jwtParser;


    public void serviceInit(@Observes ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiInitEvent -> {

            uiInitEvent.getUI().addBeforeEnterListener(enterEvent -> {

                if (!accessChecker.hasAccess(enterEvent.getNavigationTarget())) {
                    enterEvent.rerouteTo(AccessDeniedView.class); // Redirect to access denied if user lacks permission
                }

            });

        });


        event.addIndexHtmlRequestListener(response -> {
            // IndexHtmlRequestListener to change the bootstrap page
        });

        event.addDependencyFilter((dependencies, filterContext) -> {
            // DependencyFilter to add/remove/change dependencies sent to
            // the client
            return dependencies;
        });

        // Interceptar las solicitudes y agregar el token al encabezado
        event.addRequestHandler((session, request, response) -> {

            return false; // Continúa con la navegación
        });
    }



}
