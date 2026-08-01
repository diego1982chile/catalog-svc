package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.services.ProductService;
import cl.dsoto.util.ThumbnailUtils;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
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
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.upload.SucceededEvent;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.inject.Inject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@UIScoped
public class ThumbnailsImportView extends VerticalLayout {

    private static final String ADD_MODE = "Add to existing thumbnails";
    private static final String REPLACE_MODE = "Replace product thumbnails";
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    @Inject
    private ProductService productService;

    private final List<ThumbnailImportRow> importRows = new ArrayList<>();

    private Upload upload;
    private MemoryBuffer buffer;
    private Grid<ThumbnailImportRow> previewGrid;
    private Button saveButton;
    private Span summaryText;
    private Span saveFeedback;
    private RadioButtonGroup<String> importMode;

    public ThumbnailsImportView() {
        addClassName("alta-import-view");
        setPadding(false);
        setSpacing(false);
        setSizeFull();

        buffer = new MemoryBuffer();
        upload = new Upload(buffer);
        upload.addClassName("alta-import-upload");
        upload.setAcceptedFileTypes(".zip", "application/zip", "application/x-zip-compressed");
        upload.setDropLabel(new Span("Drop thumbnails ZIP here"));
        upload.setUploadButton(new Button("Select ZIP", new Icon(VaadinIcon.UPLOAD)));
        upload.addSucceededListener(this::handleFileUpload);

        Span title = new Span("Thumbnail ZIP");
        title.addClassName("alta-import-section-title");
        Paragraph description = new Paragraph("Use SKU-based names like 010203010605.png or folders like 010203010605/front.png. PNG, JPG and WEBP files are supported.");
        description.addClassNames("m-0", "alta-state-text");

        importMode = new RadioButtonGroup<>();
        importMode.addClassName("alta-import-mode");
        importMode.setItems(ADD_MODE, REPLACE_MODE);
        importMode.setValue(ADD_MODE);

        Div uploadPanel = new Div(title, description, importMode, upload);
        uploadPanel.addClassNames("alta-panel", "alta-import-upload-panel");

        previewGrid = new Grid<>(ThumbnailImportRow.class, false);
        previewGrid.addClassName("alta-import-grid");
        previewGrid.setSizeFull();
        previewGrid.setClassNameGenerator(row -> row.isValid() ? "import-row-valid" : "import-row-error");
        previewGrid.addColumn(new ComponentRenderer<>(this::statusBadge))
                .setHeader("Status")
                .setAutoWidth(true)
                .setFlexGrow(0);
        previewGrid.addColumn(ThumbnailImportRow::fileName).setHeader("File").setFlexGrow(1);
        previewGrid.addColumn(ThumbnailImportRow::sku).setHeader("SKU").setAutoWidth(true);
        previewGrid.addColumn(ThumbnailImportRow::productName).setHeader("Product").setFlexGrow(1);
        previewGrid.addColumn(ThumbnailImportRow::error)
                .setHeader("Error")
                .setClassNameGenerator(row -> row.isValid() ? "import-cell-muted" : "import-cell-error")
                .setFlexGrow(1);

        saveButton = new Button("No valid thumbnails");
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.setEnabled(false);
        saveButton.addClickListener(event -> saveValidThumbnails());

        summaryText = new Span("No ZIP loaded");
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

    private Span statusBadge(ThumbnailImportRow row) {
        Span badge = new Span(row.isValid() ? "Ready" : "Review");
        badge.addClassNames("alta-import-status", row.isValid() ? "is-valid" : "is-error");
        return badge;
    }

    private void handleFileUpload(SucceededEvent event) {
        importRows.clear();
        clearSaveFeedback();

        try {
            importRows.addAll(parseZip(buffer.getInputStream(), productService));
            previewGrid.setItems(importRows);
            updateSummary();
            updateSaveButton();
        } catch (IOException e) {
            showSaveFeedback("Error al leer el ZIP: " + e.getMessage(), false);
            showNotification("Error al leer el ZIP", false);
        }
    }

    private void saveValidThumbnails() {
        ThumbnailSaveSummary summary = saveThumbnails(importRows, isReplaceMode());
        String message = saveMessage(summary);

        importRows.removeIf(ThumbnailImportRow::isValid);
        previewGrid.setItems(importRows);
        updateSummary();
        updateSaveButton();
        showSaveFeedback(message, summary.failures() == 0);
        showNotification(message, summary.failures() == 0);
    }

    private boolean isReplaceMode() {
        return REPLACE_MODE.equals(importMode.getValue());
    }

    ThumbnailSaveSummary saveThumbnails(List<ThumbnailImportRow> rows, boolean replace) {
        Map<String, List<ThumbnailImportRow>> rowsBySku = new LinkedHashMap<>();
        rows.stream()
                .filter(ThumbnailImportRow::isValid)
                .forEach(row -> rowsBySku.computeIfAbsent(row.sku(), key -> new ArrayList<>()).add(row));

        int productsUpdated = 0;
        int thumbnailsSaved = 0;
        int failures = 0;

        for (Map.Entry<String, List<ThumbnailImportRow>> entry : rowsBySku.entrySet()) {
            List<ThumbnailImportRow> productRows = entry.getValue();
            Product product = productRows.getFirst().product();
            try {
                List<Thumbnail> thumbnails = productRows.stream()
                        .map(row -> Thumbnail.builder()
                                .name(row.thumbnailName())
                                .image(row.image())
                                .build())
                        .toList();

                if (replace) {
                    List<Thumbnail> replacement = new ArrayList<>(thumbnails);
                    ThumbnailUtils.ensureSinglePrimary(replacement);
                    product.setThumbnails(replacement);
                } else {
                    boolean hasPrimary = product.getThumbnails().stream().anyMatch(ThumbnailUtils::isPrimary);
                    if (!hasPrimary && !thumbnails.isEmpty()) {
                        thumbnails.getFirst().setPrimaryImage(true);
                    }
                    product.getThumbnails().addAll(thumbnails);
                    ThumbnailUtils.ensureSinglePrimary(product.getThumbnails());
                }

                productService.saveProduct(product);
                productsUpdated++;
                thumbnailsSaved += thumbnails.size();
            } catch (Exception e) {
                failures++;
                productRows.forEach(row -> row.markError("Save failed: " + e.getMessage()));
            }
        }

        return new ThumbnailSaveSummary(productsUpdated, thumbnailsSaved, failures);
    }

    private void updateSummary() {
        if (importRows.isEmpty()) {
            summaryText.setText("No ZIP loaded");
            return;
        }

        long valid = importRows.stream().filter(ThumbnailImportRow::isValid).count();
        long invalid = importRows.size() - valid;
        long products = importRows.stream()
                .filter(ThumbnailImportRow::isValid)
                .map(ThumbnailImportRow::sku)
                .distinct()
                .count();
        summaryText.setText(String.format("%d files parsed | %d ready | %d with errors | %d products", importRows.size(), valid, invalid, products));
    }

    private void updateSaveButton() {
        long valid = importRows.stream().filter(ThumbnailImportRow::isValid).count();
        saveButton.setEnabled(valid > 0);
        saveButton.setText(valid > 0 ? "Save " + valid + " thumbnails" : "No valid thumbnails");
    }

    private void showSaveFeedback(String message, boolean success) {
        saveFeedback.setText(message);
        saveFeedback.setVisible(true);
        saveFeedback.removeClassNames("is-success", "is-error");
        saveFeedback.addClassName(success ? "is-success" : "is-error");
    }

    private void clearSaveFeedback() {
        saveFeedback.setText("");
        saveFeedback.setVisible(false);
        saveFeedback.removeClassNames("is-success", "is-error");
    }

    private void showNotification(String message, boolean success) {
        Notification notification = Notification.show(message, 4500, Notification.Position.TOP_END);
        notification.addThemeVariants(success ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_ERROR);
    }

    static List<ThumbnailImportRow> parseZip(InputStream inputStream, ProductService productService) throws IOException {
        List<ThumbnailImportRow> rows = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory() && !shouldIgnoreEntry(entry.getName())) {
                    rows.add(parseEntry(entry.getName(), readEntry(zip), productService));
                }
                zip.closeEntry();
            }
        }
        return rows;
    }

    static ThumbnailImportRow parseEntry(String entryName, byte[] image, ProductService productService) {
        String normalizedName = normalizePath(entryName);
        String extension = extension(normalizedName);
        List<String> skuCandidates = skuCandidates(normalizedName);
        String sku = skuCandidates.isEmpty() ? "" : skuCandidates.getFirst();
        String thumbnailName = thumbnailName(normalizedName);

        ThumbnailImportRow row = new ThumbnailImportRow(normalizedName, sku, thumbnailName, "", image, null, false, "");
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            row.markError("Unsupported file type");
            return row;
        }
        if (sku == null || sku.isBlank()) {
            row.markError("SKU could not be detected");
            return row;
        }

        Optional<ProductMatch> match = findProduct(skuCandidates, productService);
        if (match.isEmpty()) {
            row.markError("No product found for SKU " + String.join(", ", skuCandidates));
            return row;
        }

        row.sku(match.get().sku());
        row.product(match.get().product());
        row.productName(match.get().product().getName());
        row.markValid();
        return row;
    }

    static String extractSku(String entryName) {
        String path = normalizePath(entryName);
        int slash = path.indexOf('/');
        if (slash > 0) {
            return path.substring(0, slash).trim();
        }

        return skuFromFileName(path);
    }

    private static Optional<ProductMatch> findProduct(List<String> skuCandidates, ProductService productService) {
        for (String sku : skuCandidates) {
            Optional<Product> product = productService.getProduct(sku);
            if (product.isPresent()) {
                return Optional.of(new ProductMatch(sku, product.get()));
            }
        }
        return Optional.empty();
    }

    private static List<String> skuCandidates(String entryName) {
        String path = normalizePath(entryName);
        List<String> candidates = new ArrayList<>();
        int slash = path.indexOf('/');
        if (slash > 0) {
            candidates.add(path.substring(0, slash).trim());
        }
        candidates.add(skuFromFileName(path));
        return candidates.stream()
                .filter(candidate -> candidate != null && !candidate.isBlank())
                .distinct()
                .toList();
    }

    private static String skuFromFileName(String path) {
        String fileName = fileName(path);
        int extensionIndex = fileName.lastIndexOf('.');
        String baseName = extensionIndex > 0 ? fileName.substring(0, extensionIndex) : fileName;
        int separatorIndex = baseName.indexOf('_');
        return (separatorIndex > 0 ? baseName.substring(0, separatorIndex) : baseName).trim();
    }

    private static boolean shouldIgnoreEntry(String entryName) {
        String path = normalizePath(entryName);
        for (String segment : path.split("/")) {
            if ("__MACOSX".equals(segment) || segment.startsWith(".")) {
                return true;
            }
        }
        return false;
    }

    static String saveMessage(ThumbnailSaveSummary summary) {
        if (summary.failures() > 0) {
            return summary.productsUpdated() + " productos actualizados, " + summary.failures() + " fallaron";
        }
        return summary.productsUpdated() + " productos actualizados, " + summary.thumbnailsSaved() + " thumbnails guardados";
    }

    private static byte[] readEntry(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        inputStream.transferTo(outputStream);
        return outputStream.toByteArray();
    }

    private static String normalizePath(String entryName) {
        return Optional.ofNullable(entryName).orElse("").replace('\\', '/');
    }

    private static String extension(String entryName) {
        String fileName = fileName(entryName);
        int index = fileName.lastIndexOf('.');
        return index > 0 ? fileName.substring(index + 1).toLowerCase(Locale.ROOT) : "";
    }

    private static String fileName(String entryName) {
        int slash = entryName.lastIndexOf('/');
        return slash >= 0 ? entryName.substring(slash + 1) : entryName;
    }

    private static String thumbnailName(String entryName) {
        String fileName = fileName(entryName);
        int index = fileName.lastIndexOf('.');
        return index > 0 ? fileName.substring(0, index) : fileName;
    }

    record ThumbnailSaveSummary(int productsUpdated, int thumbnailsSaved, int failures) {
    }

    private record ProductMatch(String sku, Product product) {
    }

    static final class ThumbnailImportRow {
        private final String fileName;
        private String sku;
        private final String thumbnailName;
        private String productName;
        private final byte[] image;
        private Product product;
        private boolean valid;
        private String error;

        ThumbnailImportRow(String fileName, String sku, String thumbnailName, String productName, byte[] image, Product product, boolean valid, String error) {
            this.fileName = fileName;
            this.sku = sku;
            this.thumbnailName = thumbnailName;
            this.productName = productName;
            this.image = image;
            this.product = product;
            this.valid = valid;
            this.error = error;
        }

        String fileName() {
            return fileName;
        }

        String sku() {
            return sku;
        }

        String thumbnailName() {
            return thumbnailName;
        }

        String productName() {
            return productName;
        }

        void productName(String productName) {
            this.productName = productName;
        }

        void sku(String sku) {
            this.sku = sku;
        }

        byte[] image() {
            return image;
        }

        Product product() {
            return product;
        }

        void product(Product product) {
            this.product = product;
        }

        boolean isValid() {
            return valid;
        }

        String error() {
            return error;
        }

        void markValid() {
            this.valid = true;
            this.error = "";
        }

        void markError(String error) {
            this.valid = false;
            this.error = error;
        }
    }
}
