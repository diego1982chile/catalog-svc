package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.model.ProductImportDTO;
import cl.dsoto.services.ProductService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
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

@UIScoped
public class ProductsImportView extends VerticalLayout {

    @Inject
    private ProductService productService;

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
        previewGrid.addColumn(ProductImportDTO::getSku).setHeader("External SKU");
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
            Set<String> seenProducts = new HashSet<>();

            while ((line = reader.readLine()) != null) {
                ProductImportDTO dto = parseImportLine(line);
                validateImport(dto, seenProducts);
                importList.add(dto);
            }

            previewGrid.setItems(importList);
            saveButton.setEnabled(importList.stream().anyMatch(ProductImportDTO::isValid));

        } catch (IOException e) {
            Notification.show("Error al leer el archivo: " + e.getMessage());
        }
    }

    private void saveValidProducts() {
        SaveSummary summary = saveProducts(importList);

        if (summary.failures() > 0) {
            importList.removeIf(ProductImportDTO::isValid);
            previewGrid.setItems(importList);
            saveButton.setEnabled(importList.stream().anyMatch(ProductImportDTO::isValid));
            Notification.show(summary.successes() + " productos guardados, " + summary.failures() + " fallaron");
            return;
        }

        Notification.show(summary.successes() + " productos guardados exitosamente");
        previewGrid.setItems(Collections.emptyList());
        importList.clear();
        saveButton.setEnabled(false);
    }

    SaveSummary saveProducts(List<ProductImportDTO> products) {
        int successes = 0;
        int failures = 0;

        for (ProductImportDTO productImportDTO : products.stream().filter(ProductImportDTO::isValid).toList()) {
            try {
                Product product = productService.map(productImportDTO);
                productService.saveProduct(product);
                successes++;
            } catch (Exception e) {
                productImportDTO.setValidationError("Save failed: " + e.getMessage());
                failures++;
            }
        }

        return new SaveSummary(successes, failures);
    }

    record SaveSummary(int successes, int failures) {
    }

    static ProductImportDTO parseImportLine(String line) {
        List<String> parts = parseCsvLine(line);

        if (parts.size() < 6) {
            ProductImportDTO dto = ProductImportDTO.builder().build();
            dto.setValidationError("La fila debe contener category, subcategory, external sku, name, description y price");
            return dto;
        }

        return ProductImportDTO.builder()
                .category(parts.get(0).trim())
                .subcategory(parts.get(1).trim())
                .sku(parts.get(2).trim())
                .name(parts.get(3).trim())
                .description(parts.get(4).trim())
                .price(parsePrice(parts.get(5).trim()))
                .build();
    }

    static List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());

        return values;
    }

    static void validateImport(ProductImportDTO dto, Set<String> seenProducts) {
        if (dto.getError() != null && !dto.getError().isBlank()) {
            return;
        }
        if (isBlank(dto.getCategory())) {
            dto.setValidationError("Category is required");
            return;
        }
        if (isBlank(dto.getSubcategory())) {
            dto.setValidationError("Subcategory is required");
            return;
        }
        if (isBlank(dto.getName())) {
            dto.setValidationError("Name is required");
            return;
        }
        if (isBlank(dto.getDescription())) {
            dto.setValidationError("Description is required");
            return;
        }
        if (dto.getPrice() == null || dto.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            dto.setValidationError("Price must be greater than zero");
            return;
        }

        String key = String.join("|",
                dto.getCategory().trim().toLowerCase(),
                dto.getSubcategory().trim().toLowerCase(),
                dto.getName().trim().toLowerCase());
        if (!seenProducts.add(key)) {
            dto.setValidationError("Duplicated product in file");
            return;
        }

        dto.markValid();
    }

    private static BigDecimal parsePrice(String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
