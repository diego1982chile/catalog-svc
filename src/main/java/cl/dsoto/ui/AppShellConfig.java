package cl.dsoto.ui;

import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.Theme;

@Theme("vaadin+") // O el tema que estés usando
@JsModule("./theme-init.js")
public class AppShellConfig implements AppShellConfigurator {
    // No necesitas implementar métodos; esta clase sirve como contenedor para la configuración del tema.
}
