package cl.dsoto.config;


import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

public class JwtInitListener implements VaadinServiceInitListener {

    @Inject
    JsonWebToken jwt;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiInitEvent -> {
            uiInitEvent.getUI().addBeforeEnterListener(beforeEnterEvent -> {
                if (jwt == null || jwt.getName() == null) {
                    // Redirige a la página de inicio de sesión si el token no existe
                    beforeEnterEvent.rerouteTo("login");
                }
            });
        });
    }
}
