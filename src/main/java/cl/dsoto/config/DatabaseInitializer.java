package cl.dsoto.config;

import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.repositories.CategoryRepository;
import cl.dsoto.repositories.ProductRepository;
import cl.dsoto.repositories.SubcategoryRepository;
import cl.dsoto.services.ImageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@ApplicationScoped
public class DatabaseInitializer {

    private static final String PRODUCTS_FILE = "products.json";

    @Inject
    private ProductRepository productRepository;

    @Inject
    private CategoryRepository categoryRepository;

    @Inject
    private SubcategoryRepository subcategoryRepository;

    @Inject
    private ImageService imageService;

    @ConfigProperty(name = "catalog.seed.enabled", defaultValue = "false")
    boolean seedEnabled;

    @Transactional
    private void init(@Observes StartupEvent event) {
        try {
            if (!seedEnabled || !productRepository.findAll().isEmpty()) {
                return;
            }

            seedProducts();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void seedProducts() throws IOException {
        Random random = new Random();
        ObjectMapper objectMapper = new ObjectMapper();
        Product[] productsArr = objectMapper.readValue(
                this.getClass().getClassLoader().getResourceAsStream(PRODUCTS_FILE),
                Product[].class);

        List<Product> products = Arrays.asList(productsArr);
        for (Product product : products) {
            product.setSku(UUID.randomUUID().toString());

            BigDecimal subtotal = BigDecimal.valueOf(random.nextInt(5000, 10000));
            BigDecimal tax = BigDecimal.valueOf(random.nextInt(1000, 2000));
            Price price = Price.builder()
                    .subtotal(subtotal)
                    .tax(tax)
                    .total(subtotal.add(tax))
                    .valid(true)
                    .build();
            product.setPrices(Collections.singletonList(price));

            byte[] image = imageService.findImage(getLastTwoWords(product.getName()));
            Thumbnail thumbnail = Thumbnail.builder()
                    .name(product.getName().replace(" ", "_").concat("_1"))
                    .image(image)
                    .primaryImage(true)
                    .build();
            product.setThumbnails(Collections.singletonList(thumbnail));

            Category category = categoryRepository.findByName(product.getCategory().getName())
                    .orElseGet(() -> categoryRepository.save(product.getCategory()));
            product.setCategory(category);

            Subcategory subcategory = subcategoryRepository.findByName(product.getSubcategory().getName())
                    .map(existing -> {
                        existing.setCategory(category);
                        return existing;
                    })
                    .orElseGet(() -> {
                        product.getSubcategory().setCategory(category);
                        return subcategoryRepository.save(product.getSubcategory());
                    });
            product.setSubcategory(subcategory);

            Category resolvedCategory = categoryRepository.findByName(product.getCategory().getName()).orElseThrow();
            Subcategory resolvedSubcategory = subcategoryRepository.findByName(product.getSubcategory().getName()).orElseThrow();

            String sku = String.format("%02d", resolvedCategory.getId());
            sku = sku + String.format("%02d", resolvedSubcategory.getId());
            int correlative = ThreadLocalRandom.current().nextInt(0, 1000);
            sku = sku + String.format("%03d", correlative);
            product.setSku(sku);
        }

        productRepository.saveAll(products);
    }

    public static String getLastTwoWords(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String[] words = input.trim().split("\\s+");
        int len = words.length;

        if (len >= 2) {
            return words[len - 2] + " " + words[len - 1];
        } else if (len == 1) {
            return words[0];
        } else {
            return "";
        }
    }
}
