package cl.dsoto.config;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class JWTTokenService {

    private String token;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
