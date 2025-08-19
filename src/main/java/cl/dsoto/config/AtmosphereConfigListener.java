package cl.dsoto.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AtmosphereConfigListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // Configurar el parámetro en el contexto del servlet
        sce.getServletContext().setInitParameter("org.atmosphere.cpr.sessionSupport", "true");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // No se necesita acción al destruir el contexto
    }
}