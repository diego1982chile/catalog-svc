package cl.dsoto.clients;

import cl.dsoto.model.ImageResponse;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;


@RegisterRestClient(configKey="image-api")
@Path("/search")
public interface ImageApiClient {

    @GET
    ImageResponse searchImages(@QueryParam("query") String query, @QueryParam("client_id") String clientId);
}
