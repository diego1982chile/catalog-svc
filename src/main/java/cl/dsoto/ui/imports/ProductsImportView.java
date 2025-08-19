package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.model.ProductImportDTO;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.SucceededEvent;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@UIScoped
public class ProductsImportView extends VerticalLayout {

    @Inject
    private ProductService productService;

    @Inject
    private CategoryService categoryService;

    @Inject
    private SubcategoryService subcategoryService;

    Product selectedProduct;

    private Upload upload;
    private MemoryBuffer buffer;
    private Grid<ProductImportDTO> previewGrid;
    private Button saveButton;

    private final List<ProductImportDTO> importList = new ArrayList<>();

    @PostConstruct
    protected void init() {

        buffer = new MemoryBuffer();
        upload = new Upload(buffer);
        upload.setAcceptedFileTypes(".csv");
        upload.addSucceededListener(this::handleFileUpload);

        add(upload);

        previewGrid = new Grid<>(ProductImportDTO.class, false);
        previewGrid.addColumn(ProductImportDTO::getCategory).setHeader("Category");
        previewGrid.addColumn(ProductImportDTO::getSubcategory).setHeader("Subcategory");
        previewGrid.addColumn(ProductImportDTO::getSku).setHeader("SKU");
        previewGrid.addColumn(ProductImportDTO::getName).setHeader("Name");
        previewGrid.addColumn(ProductImportDTO::getDescription).setHeader("Description");
        previewGrid.addColumn(ProductImportDTO::getPrice).setHeader("Price");
        previewGrid.addColumn(ProductImportDTO::getError).setHeader("Error");

        add(previewGrid);

        saveButton = new Button("Save");
        saveButton.setEnabled(false);
        saveButton.addClickListener(e -> saveValidProducts());

        add(saveButton);
    }

    private void handleFileUpload(SucceededEvent event) {
        importList.clear();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(buffer.getInputStream()))) {

            importList.clear();

            // Saltar la primera línea (encabezado)
            reader.readLine();

            String line;
            Set<String> seenCodes = new HashSet<>();
            Set<String> dbCodes = productService.getAllProducts().stream()
                    .map(Product::getSku)
                    .collect(Collectors.toSet()); // método para consultar los códigos existentes en la BD

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");

                if (parts.length < 6) continue;

                String category = parts[0].trim();
                String subcategory = parts[1].trim();
                String sku = parts[2].trim();
                String name = parts[3].trim();
                String description = parts[4].trim();
                BigDecimal price;
                try {
                    price = new BigDecimal(parts[5].trim());
                } catch (NumberFormatException e) {
                    price = null;
                }

                ProductImportDTO dto = ProductImportDTO.builder()
                        .category(category)
                        .subcategory(subcategory)
                        .sku(sku)
                        .name(name)
                        .description(description)
                        .price(price)
                        .build();

                // Validación
                if (name.isBlank() || price == null) {
                    dto.setValidationError("Datos inválidos o incompletos");
                } else {
                    dto.markValid();
                    seenCodes.add(sku);
                }

                importList.add(dto);
            }

            previewGrid.setItems(importList);
            saveButton.setEnabled(importList.stream().anyMatch(ProductImportDTO::isValid));

        } catch (IOException e) {
            Notification.show("Error al leer el archivo: " + e.getMessage());
        }
    }

    private void saveValidProducts() {

        for (ProductImportDTO productImportDTO : importList.stream().filter(ProductImportDTO::isValid).toList()) {
            Product product = productService.map(productImportDTO);
            productService.saveProduct(product);
        }

        Notification.show(importList.stream().filter(ProductImportDTO::isValid).toList().size() + " productos guardados exitosamente");
        previewGrid.setItems(Collections.emptyList());
        importList.clear();
        saveButton.setEnabled(false);
    }

}
