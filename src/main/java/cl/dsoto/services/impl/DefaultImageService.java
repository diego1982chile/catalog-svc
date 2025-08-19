package cl.dsoto.services.impl;

import cl.dsoto.clients.ImageApiClient;
import cl.dsoto.model.ImageResponse;
import cl.dsoto.services.ImageService;
import cl.dsoto.ui.LoginView;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

@RequestScoped
public class DefaultImageService implements ImageService {

    @Inject
    @RestClient
    ImageApiClient imageApiClient;

    @ConfigProperty(name = "image-api.client_id")
    String clientId;

    private static final Logger LOGGER = Logger.getLogger(DefaultImageService.class);

    private static final String THUMBNAIL_FILE = "thumbnail.png";


    @Override
    public byte[] findImage(String pattern) {
        // Llamar a la API para obtener la imagen relacionada con el producto
        byte[] image = null;

         /*
         try {
             ImageResponse response = imageApiClient.searchImages(pattern, clientId);
             // Obtener la URL de la imagen
             String imageUrl = response.getUrls().getRegular();
             // Ahora puedes descargar la imagen y guardarla en la base de datos, por ejemplo
             // Descargar la imagen desde la URL
             image = downloadImage(imageUrl);
         } catch (Exception e) {
            LOGGER.error(e.getMessage());
         }
         */


         if (image == null) {
             try {
                 image = getPlaceHolder();
             } catch (IOException e) {
                 LOGGER.error(e.getMessage());
             }
         }


        return image;
    }

    private byte[] downloadImage(String imageUrl) {
        // Puedes usar un cliente HTTP para descargar la imagen como byte[]
        // Aquí utilizamos el método get() de HTTPURLConnection, por ejemplo
        // y luego convertir la imagen en bytes
        try {
            URL url = new URL(imageUrl);
            InputStream in = url.openStream();
            return in.readAllBytes();
        } catch (IOException e) {
            // Manejo de errores
            LOGGER.error(e.getMessage());
        }
        return null;
    }

    private byte[] getPlaceHolder() throws IOException {
        InputStream stream = this.getClass().getClassLoader().getResourceAsStream(THUMBNAIL_FILE);
        byte[] contents;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int count;
        while ((count = stream.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        contents = output.toByteArray();

        return contents;
    }
}
