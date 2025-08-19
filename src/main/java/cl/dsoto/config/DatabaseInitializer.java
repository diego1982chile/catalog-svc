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

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by root on 09-12-22.
 */
@ApplicationScoped
//@IfBuildProfile("dev")
public class DatabaseInitializer {

    private static final String CATEGORIES_FILE = "categories.json";
    private static final String SUBCATEGORIES_FILE = "subcategories.json";
    private static final String PRODUCTS_FILE = "products.json";
    private static final String THUMBNAIL_FILE = "thumbnail.png";

    @Inject
    private ProductRepository productRepository;

    @Inject
    private CategoryRepository categoryRepository;

    @Inject
    private SubcategoryRepository subcategoryRepository;

    @Inject
    private ImageService imageService;

    @Transactional
    private void init(@Observes StartupEvent event) {
        try {
            if (!productRepository.findAll().isEmpty()) {
               return;
            }

            Random r = new Random();

            ObjectMapper objectMapper = new ObjectMapper();

            /*
            List<Category> categories = categoryRepository.findAll();

            List<Subcategory> subcategories = subcategoryRepository.findAll();

            if (categories.isEmpty()) {
                Category[] categoriesArr = objectMapper.readValue(this.getClass().getClassLoader().getResourceAsStream(CATEGORIES_FILE), Category[].class);

                categories = Arrays.asList(categoriesArr);

                categoryRepository.saveAll(categories);

                Subcategory[] subcategoriesArr = objectMapper.readValue(this.getClass().getClassLoader().getResourceAsStream(SUBCATEGORIES_FILE), Subcategory[].class);

                subcategories = Arrays.asList(subcategoriesArr);

                for (Subcategory subcategory : subcategories) {
                    Optional<Category> category = categoryRepository.findById(r.nextLong(categories.size()));
                    while (category.isEmpty()) {
                        category = categoryRepository.findById(r.nextLong(categories.size()));
                    }
                    subcategory.setCategory(category.get());
                }

                subcategoryRepository.saveAll(subcategories);
            }
            */

            Product[] productsArr = objectMapper.readValue(this.getClass().getClassLoader().getResourceAsStream(PRODUCTS_FILE), Product[].class);

            for (int i = 0; i < 1; ++i) {
                List<Product> products = Arrays.asList(productsArr);
                for (Product product : products) {
                    product.setSku(UUID.randomUUID().toString());
                    BigDecimal subtotal = BigDecimal.valueOf(r.nextInt(5000, 10000));
                    BigDecimal tax = BigDecimal.valueOf(r.nextInt(1000, 2000));
                    BigDecimal total = subtotal.add(tax);
                    Price price = Price.builder()
                            .subtotal(subtotal)
                            .tax(tax)
                            .total(total)
                            .valid(true)
                            .build();
                    product.setPrices(Collections.singletonList(price));


                    byte[] image = imageService.findImage(getLastTwoWords(product.getName()));

                    //Thumbnail thumbnail = Thumbnail.builder().image(new SerialBlob(contents)).build();
                    Thumbnail thumbnail = Thumbnail.builder()
                            .name(product.getName().replace(" ", "_").concat("_1"))
                            .image(image)
                            .build();

                    product.setThumbnails(Collections.singletonList(thumbnail));


                    Optional<Category> existingCategory = categoryRepository.findByName(product.getCategory().getName());

                    if (existingCategory.isPresent()) {
                        product.setCategory(existingCategory.get());
                    } else {
                        categoryRepository.save(product.getCategory());
                    }

                    Optional<Subcategory> existingSubcategory = subcategoryRepository.findByName(product.getSubcategory().getName());

                    if (existingSubcategory.isPresent()) {
                        product.getSubcategory().setCategory(existingCategory.get());
                        product.setSubcategory(existingSubcategory.get());
                    } else {
                        //product.getSubcategory().setCategory(product.getCategory());
                        // NOT NEEDED SINCE ALREADY PERSISTED FROM CATEGORY
                        product.getSubcategory().setCategory(product.getCategory());
                        subcategoryRepository.save(product.getSubcategory());
                    }

                    /*
                    Optional<Subcategory> subcategory = subcategoryRepository.findById(r.nextLong(subcategories.size()));
                    while (subcategory.isEmpty()) {
                        subcategory = subcategoryRepository.findById(r.nextLong(subcategories.size()));
                    }

                    product.setCategory(subcategory.get().getCategory());
                    product.setSubcategory(subcategory.get());
                    */


                    Category category = categoryRepository.findByName(product.getCategory().getName()).get();
                    Subcategory subcategory = subcategoryRepository.findByName(product.getSubcategory().getName()).get();

                    String sku = String.format("%02d", category.getId());
                    sku = sku + String.format("%02d", subcategory.getId());
                    int correlative = ThreadLocalRandom.current().nextInt(0, 1000);
                    sku = sku + String.format("%03d", correlative);

                    product.setSku(sku);

                }

                productRepository.saveAll(products);
                productRepository.findAll();
            }



        } catch (IOException e) {
            e.printStackTrace();
        }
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
