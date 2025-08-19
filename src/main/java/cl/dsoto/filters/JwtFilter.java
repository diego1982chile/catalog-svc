package cl.dsoto.filters;

import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.JWTAuthContextInfo;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Priority(1)
@Provider
@ApplicationScoped
public class JwtFilter implements ContainerRequestFilter {

    @Inject
    SecurityContext securityContext;

    @Inject
    JsonWebToken jwt;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // Obtener el token JWT del encabezado Authorization
        String authorizationHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String jwtToken = authorizationHeader.substring("Bearer ".length());

            // En este caso, no necesitas hacerlo manualmente, Quarkus se encarga de ello.
            // Pero si necesitas trabajar con el JWT, aquí puedes extraer información adicional, como roles o claims.
            // No es necesario registrar un JwtSecurityContext manualmente en Quarkus.
        }
    }
}
