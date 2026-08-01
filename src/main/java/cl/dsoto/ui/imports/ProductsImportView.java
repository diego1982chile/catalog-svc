package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.model.ProductImportDTO;
import cl.dsoto.services.ProductService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.SucceededEvent;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@UIScoped
public class ProductsImportView extends VerticalLayout {

    private static final String TEMPLATE_FILE_NAME = "products-import-template.csv";
    private static final String TEMPLATE_CSV = """
            category;subcategory;external sku;name;description;price
            coffee;mugs;EXT-001;Alta Mug;Ceramic mug 12 oz;$12.990
            coffee;beans;EXT-002;House Blend;Whole bean coffee 250 g;$8.490
            """;

    @Inject
    private ProductService productService;

    private Upload upload;
    private MemoryBuffer buffer;
    private Grid<ProductImportDTO> previewGrid;
    private Button saveButton;
    private Span summaryText;
    private Span saveFeedback;

    private final List<ProductImportDTO> importList = new ArrayList<>();

    @PostConstruct
    protected void init() {
        addClassName("alta-import-view");
        setPadding(false);
        setSpacing(false);
        setSizeFull();

        buffer = new MemoryBuffer();
        upload = new Upload(buffer);
        upload.addClassName("alta-import-upload");
        upload.setAcceptedFileTypes(".csv");
        upload.setDropLabel(new Span("Drop products CSV here"));
        upload.setUploadButton(new Button("Select file", new Icon(VaadinIcon.UPLOAD)));
        upload.addSucceededListener(this::handleFileUpload);

        Span uploadTitle = new Span("Product CSV");
        uploadTitle.addClassName("alta-import-section-title");
        Paragraph uploadDescription = new Paragraph("Expected columns: category, subcategory, external sku, name, description and price. Comma or semicolon separated files are supported.");
        uploadDescription.addClassNames("m-0", "alta-state-text");

        Anchor templateDownload = createTemplateDownload();

        Div uploadPanel = new Div(uploadTitle, uploadDescription, templateDownload, upload);
        uploadPanel.addClassNames("alta-panel", "alta-import-upload-panel");

        previewGrid = new Grid<>(ProductImportDTO.class, false);
        previewGrid.addClassName("alta-import-grid");
        previewGrid.setSizeFull();
        previewGrid.setClassNameGenerator(dto -> dto.isValid() ? "import-row-valid" : "import-row-error");
        previewGrid.addColumn(new ComponentRenderer<>(this::statusBadge))
                .setHeader("Status")
                .setAutoWidth(true)
                .setFlexGrow(0);
        previewGrid.addColumn(ProductImportDTO::getCategory).setHeader("Category").setAutoWidth(true);
        previewGrid.addColumn(ProductImportDTO::getSubcategory).setHeader("Subcategory").setAutoWidth(true);
        previewGrid.addColumn(ProductImportDTO::getSku).setHeader("External SKU").setAutoWidth(true);
        previewGrid.addColumn(ProductImportDTO::getName).setHeader("Name").setAutoWidth(true);
        previewGrid.addColumn(ProductImportDTO::getDescription).setHeader("Description").setFlexGrow(1);
        previewGrid.addColumn(ProductImportDTO::getPrice).setHeader("Price").setAutoWidth(true);
        previewGrid.addColumn(ProductImportDTO::getError)
                .setHeader("Error")
                .setClassNameGenerator(dto -> dto.isValid() ? "import-cell-muted" : "import-cell-error")
                .setFlexGrow(1);

        saveButton = new Button("Save");
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.setEnabled(false);
        saveButton.addClickListener(e -> saveValidProducts());

        summaryText = new Span("No file loaded");
        summaryText.addClassName("alta-state-text");

        saveFeedback = new Span();
        saveFeedback.addClassName("alta-import-feedback");
        saveFeedback.setVisible(false);

        HorizontalLayout toolbar = new HorizontalLayout(summaryText, saveFeedback, saveButton);
        toolbar.addClassName("alta-import-toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.expand(summaryText);

        VerticalLayout previewPanel = new VerticalLayout(toolbar, previewGrid);
        previewPanel.addClassNames("alta-panel", "alta-import-preview-panel");
        previewPanel.setPadding(false);
        previewPanel.setSpacing(false);
        previewPanel.setSizeFull();
        previewPanel.setFlexGrow(1, previewGrid);

        add(uploadPanel, previewPanel);
        expand(previewPanel);
    }

    private Anchor createTemplateDownload() {
        StreamResource resource = new StreamResource(TEMPLATE_FILE_NAME,
                () -> new ByteArrayInputStream(templateCsv().getBytes(StandardCharsets.UTF_8)));
        Anchor anchor = new Anchor(resource, "");
        anchor.addClassName("alta-import-template-link");
        anchor.getElement().setAttribute("download", true);

        Button button = new Button("Download template", new Icon(VaadinIcon.DOWNLOAD));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        anchor.add(button);
        return anchor;
    }

    private Span statusBadge(ProductImportDTO dto) {
        Span badge = new Span(dto.isValid() ? "Ready" : "Review");
        badge.addClassNames("alta-import-status", dto.isValid() ? "is-valid" : "is-error");
        return badge;
    }

    private void handleFileUpload(SucceededEvent event) {
        importList.clear();
        clearSaveFeedback();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(buffer.getInputStream()))) {

            importList.addAll(parseImportRows(reader.lines().toList()));

            previewGrid.setItems(importList);
            updateSaveButton();
            updateSummary();

        } catch (IOException e) {
            showSaveFeedback("Error al leer el archivo: " + e.getMessage(), false);
            showNotification("Error al leer el archivo", false);
        }
    }

    private void saveValidProducts() {
        SaveSummary summary = saveProducts(importList);
        String message = saveMessage(summary);

        if (summary.failures() > 0) {
            importList.removeIf(ProductImportDTO::isValid);
            previewGrid.setItems(importList);
            updateSaveButton();
            updateSummary();
            showSaveFeedback(message, false);
            showNotification(message, false);
            return;
        }

        showSaveFeedback(message, true);
        showNotification(message, true);
        previewGrid.setItems(Collections.emptyList());
        importList.clear();
        updateSaveButton();
        updateSummary();
    }

    private void updateSummary() {
        if (summaryText == null) {
            return;
        }

        if (importList.isEmpty()) {
            summaryText.setText("No file loaded");
            return;
        }

        long valid = importList.stream().filter(ProductImportDTO::isValid).count();
        long invalid = importList.size() - valid;
        summaryText.setText(String.format("%d rows parsed | %d valid | %d with errors", importList.size(), valid, invalid));
    }

    private void updateSaveButton() {
        long valid = importList.stream().filter(ProductImportDTO::isValid).count();
        saveButton.setEnabled(valid > 0);
        saveButton.setText(valid > 0 ? "Save " + valid + " products" : "No valid rows");
    }

    private void showSaveFeedback(String message, boolean success) {
        saveFeedback.setText(message);
        saveFeedback.setVisible(true);
        saveFeedback.removeClassNames("is-success", "is-error");
        saveFeedback.addClassName(success ? "is-success" : "is-error");
    }

    private void clearSaveFeedback() {
        if (saveFeedback != null) {
            saveFeedback.setText("");
            saveFeedback.setVisible(false);
            saveFeedback.removeClassNames("is-success", "is-error");
        }
    }

    private void showNotification(String message, boolean success) {
        Notification notification = Notification.show(message, 4500, Notification.Position.TOP_END);
        notification.addThemeVariants(success ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_ERROR);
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

    static String saveMessage(SaveSummary summary) {
        if (summary.failures() > 0) {
            return summary.successes() + " productos guardados, " + summary.failures() + " fallaron";
        }
        return summary.successes() + " productos guardados exitosamente";
    }

    static String templateCsv() {
        return TEMPLATE_CSV;
    }

    static List<ProductImportDTO> parseImportRows(List<String> lines) {
        List<String> rows = lines.stream()
                .filter(line -> line != null && !line.isBlank())
                .toList();
        if (rows.isEmpty()) {
            return Collections.emptyList();
        }

        char delimiter = detectDelimiter(rows.get(0));
        List<String> firstRow = parseDelimitedLine(rows.get(0), delimiter);
        Map<String, Integer> header = isHeader(firstRow) ? headerIndex(firstRow) : Collections.emptyMap();
        int firstDataRow = header.isEmpty() ? 0 : 1;

        if (!header.isEmpty() && !hasRequiredHeaders(header)) {
            ProductImportDTO dto = ProductImportDTO.builder().build();
            dto.setValidationError("Header must include category, subcategory, sku, name, description and price");
            return List.of(dto);
        }

        Set<String> seenProducts = new HashSet<>();
        List<ProductImportDTO> products = new ArrayList<>();
        for (int i = firstDataRow; i < rows.size(); i++) {
            ProductImportDTO dto = header.isEmpty()
                    ? parseImportLine(rows.get(i), delimiter)
                    : parseImportLine(rows.get(i), delimiter, header);
            validateImport(dto, seenProducts);
            products.add(dto);
        }
        return products;
    }

    static ProductImportDTO parseImportLine(String line) {
        return parseImportLine(line, detectDelimiter(line));
    }

    static ProductImportDTO parseImportLine(String line, char delimiter) {
        List<String> parts = parseDelimitedLine(line, delimiter);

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

    static ProductImportDTO parseImportLine(String line, char delimiter, Map<String, Integer> header) {
        List<String> parts = parseDelimitedLine(line, delimiter);

        return ProductImportDTO.builder()
                .category(value(parts, header, "category"))
                .subcategory(value(parts, header, "subcategory"))
                .sku(value(parts, header, "sku"))
                .name(value(parts, header, "name"))
                .description(value(parts, header, "description"))
                .price(parsePrice(value(parts, header, "price")))
                .build();
    }

    static List<String> parseCsvLine(String line) {
        return parseDelimitedLine(line, ',');
    }

    static List<String> parseDelimitedLine(String line, char delimiter) {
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
            } else if (c == delimiter && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());

        return values;
    }

    static char detectDelimiter(String line) {
        int commas = countDelimiter(line, ',');
        int semicolons = countDelimiter(line, ';');
        return semicolons > commas ? ';' : ',';
    }

    private static int countDelimiter(String line, char delimiter) {
        boolean quoted = false;
        int count = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == delimiter && !quoted) {
                count++;
            }
        }
        return count;
    }

    private static boolean isHeader(List<String> row) {
        Set<String> names = new HashSet<>();
        for (String column : row) {
            names.add(normalizeHeader(column));
        }
        return names.contains("category")
                || names.contains("subcategory")
                || names.contains("sku")
                || names.contains("external_sku")
                || names.contains("price");
    }

    private static Map<String, Integer> headerIndex(List<String> row) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < row.size(); i++) {
            String normalized = normalizeHeader(row.get(i));
            if ("external_sku".equals(normalized) || "external_sku_code".equals(normalized)) {
                normalized = "sku";
            }
            index.putIfAbsent(normalized, i);
        }
        return index;
    }

    private static boolean hasRequiredHeaders(Map<String, Integer> header) {
        return header.containsKey("category")
                && header.containsKey("subcategory")
                && header.containsKey("sku")
                && header.containsKey("name")
                && header.containsKey("description")
                && header.containsKey("price");
    }

    private static String normalizeHeader(String value) {
        return value == null ? "" : value.trim().toLowerCase()
                .replace(" ", "_")
                .replace("-", "_");
    }

    private static String value(List<String> parts, Map<String, Integer> header, String key) {
        Integer index = header.get(key);
        if (index == null || index < 0 || index >= parts.size()) {
            return null;
        }
        return parts.get(index).trim();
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

    static BigDecimal parsePrice(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim()
                .replace("$", "")
                .replaceAll("(?i)clp", "")
                .replace(" ", "");

        int comma = normalized.lastIndexOf(',');
        int dot = normalized.lastIndexOf('.');
        if (comma >= 0 && dot >= 0) {
            normalized = comma > dot
                    ? normalized.replace(".", "").replace(',', '.')
                    : normalized.replace(",", "");
        } else if (comma >= 0) {
            normalized = normalized.matches("\\d{1,3}(,\\d{3})+")
                    ? normalized.replace(",", "")
                    : normalized.replace(',', '.');
        } else if (dot >= 0 && normalized.matches("\\d{1,3}(\\.\\d{3})+")) {
            normalized = normalized.replace(".", "");
        }

        try {
            BigDecimal price = new BigDecimal(normalized);
            return price.scale() > 0 ? price.stripTrailingZeros() : price;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
