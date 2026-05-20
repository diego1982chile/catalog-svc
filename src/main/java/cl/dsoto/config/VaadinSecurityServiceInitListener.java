package cl.dsoto.config;

import cl.dsoto.ui.AccessDeniedView;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class VaadinSecurityServiceInitListener {

    @Inject
    AccessAnnotationChecker accessChecker;

    public void serviceInit(@Observes ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiInitEvent -> {
            uiInitEvent.getUI().addBeforeEnterListener(enterEvent -> {
                if (!accessChecker.hasAccess(enterEvent.getNavigationTarget())) {
                    enterEvent.rerouteTo(AccessDeniedView.class);
                }
            });
        });
    }
}
