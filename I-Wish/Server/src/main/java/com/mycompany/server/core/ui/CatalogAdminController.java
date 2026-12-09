package com.mycompany.server.core.ui;

import iwish.server.features.wishlist.application.ManageCatalogUseCase;
import iwish.server.features.wishlist.data.WishlistDataException;
import iwish.server.features.wishlist.domain.CatalogRepository.CategoryRow;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import iwish.server.features.wishlist.domain.WishlistException;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class CatalogAdminController {
    @FXML private TextField searchField;
    @FXML private Button backButton;
    @FXML private Label itemCountLabel;

    @FXML private TableView<ProductRow> catalogTableView;
    @FXML private TableColumn<ProductRow, String> idColumn;
    @FXML private TableColumn<ProductRow, String> nameColumn;
    @FXML private TableColumn<ProductRow, String> categoryColumn;
    @FXML private TableColumn<ProductRow, String> descriptionColumn;
    @FXML private TableColumn<ProductRow, String> priceColumn;
    @FXML private TableColumn<ProductRow, String> sourceColumn;
    @FXML private TableColumn<ProductRow, String> activeColumn;

    @FXML private TextField nameField;
    @FXML private TextArea descriptionField;
    @FXML private ComboBox<CategoryRow> categoryComboBox;
    @FXML private TextField priceField;
    @FXML private TextField imagePathField;
    @FXML private ComboBox<String> sourceComboBox;
    @FXML private TextField externalIdField;
    @FXML private CheckBox activeCheckBox;
    @FXML private Label errorLabel;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deactivateButton;
    @FXML private Button clearButton;

    private final ObservableList<ProductRow> allProducts = FXCollections.observableArrayList();
    private final FilteredList<ProductRow> filteredProducts = new FilteredList<>(allProducts, p -> true);

    private ManageCatalogUseCase manageCatalogUseCase;
    private Runnable onBack;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().productId())));
        nameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().name()));
        categoryColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().categoryName()));
        descriptionColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(nullToEmpty(cell.getValue().description())));
        priceColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().price().toPlainString()));
        sourceColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().source()));
        activeColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().active() ? "Active" : "Inactive"));

        catalogTableView.setItems(filteredProducts);
        catalogTableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, previous, selected) -> populateForm(selected));

        categoryComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(CategoryRow category) {
                return category == null ? "" : category.name();
            }

            @Override
            public CategoryRow fromString(String string) {
                return null;
            }
        });

        searchField.textProperty().addListener((obs, previous, query) -> applyFilter(query));
        setSelectionButtonsDisabled(true);
    }

    public void setManageCatalogUseCase(ManageCatalogUseCase manageCatalogUseCase) {
        this.manageCatalogUseCase = Objects.requireNonNull(manageCatalogUseCase, "manageCatalogUseCase");
        refreshCatalog();
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void onBackButtonClicked(ActionEvent event) {
        if (onBack != null) {
            onBack.run();
        }
    }

    @FXML
    private void onAddButtonClicked(ActionEvent event) {
        if (!ensureReady()) {
            return;
        }
        try {
            CategoryRow category = requireSelectedCategory();
            BigDecimal price = parsePrice(priceField.getText());
            manageCatalogUseCase.addProduct(
                    category.categoryId(),
                    nameField.getText(),
                    descriptionField.getText(),
                    price,
                    imagePathField.getText(),
                    sourceComboBox.getValue(),
                    externalIdField.getText(),
                    activeCheckBox.isSelected());
            refreshCatalog();
            clearForm();
        } catch (IllegalArgumentException | WishlistException | WishlistDataException error) {
            errorLabel.setText(error.getMessage());
        }
    }

    @FXML
    private void onUpdateButtonClicked(ActionEvent event) {
        if (!ensureReady()) {
            return;
        }
        ProductRow selected = catalogTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            errorLabel.setText("Select a catalog product to update.");
            return;
        }
        try {
            CategoryRow category = requireSelectedCategory();
            BigDecimal price = parsePrice(priceField.getText());
            manageCatalogUseCase.updateProduct(
                    selected.productId(),
                    category.categoryId(),
                    nameField.getText(),
                    descriptionField.getText(),
                    price,
                    imagePathField.getText(),
                    sourceComboBox.getValue(),
                    externalIdField.getText());
            if (selected.active() != activeCheckBox.isSelected()) {
                manageCatalogUseCase.setActive(selected.productId(), activeCheckBox.isSelected());
            }
            refreshCatalog();
            errorLabel.setText("");
        } catch (IllegalArgumentException | WishlistException | WishlistDataException error) {
            errorLabel.setText(error.getMessage());
        }
    }

    @FXML
    private void onDeactivateButtonClicked(ActionEvent event) {
        if (!ensureReady()) {
            return;
        }
        ProductRow selected = catalogTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            errorLabel.setText("Select a catalog product first.");
            return;
        }
        try {
            boolean nextActive = !selected.active();
            manageCatalogUseCase.setActive(selected.productId(), nextActive);
            refreshCatalog();
            errorLabel.setText("");
        } catch (WishlistException | WishlistDataException error) {
            errorLabel.setText(error.getMessage());
        }
    }

    @FXML
    private void onClearButtonClicked(ActionEvent event) {
        clearForm();
    }

    private void refreshCatalog() {
        categoryComboBox.setItems(FXCollections.observableArrayList(manageCatalogUseCase.listCategories()));
        allProducts.setAll(manageCatalogUseCase.listAll());
        applyFilter(searchField.getText());
    }

    private void applyFilter(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredProducts.setPredicate(product -> {
            if (needle.isEmpty()) {
                return true;
            }
            return contains(product.name(), needle)
                    || contains(product.categoryName(), needle)
                    || contains(product.description(), needle)
                    || contains(product.source(), needle);
        });
        int count = filteredProducts.size();
        itemCountLabel.setText(count + (count == 1 ? " Item" : " Items"));
    }

    private void populateForm(ProductRow selected) {
        if (selected == null) {
            setSelectionButtonsDisabled(true);
            deactivateButton.setText("Deactivate");
            return;
        }
        setSelectionButtonsDisabled(false);
        deactivateButton.setText(selected.active() ? "Deactivate" : "Activate");
        nameField.setText(selected.name());
        descriptionField.setText(nullToEmpty(selected.description()));
        priceField.setText(selected.price().toPlainString());
        imagePathField.setText(nullToEmpty(selected.imageUrl()));
        sourceComboBox.setValue(selected.source());
        externalIdField.setText(nullToEmpty(selected.externalId()));
        activeCheckBox.setSelected(selected.active());
        categoryComboBox.getItems().stream()
                .filter(cat -> cat.categoryId() == selected.categoryId())
                .findFirst()
                .ifPresent(categoryComboBox::setValue);
        errorLabel.setText("");
    }

    private void clearForm() {
        catalogTableView.getSelectionModel().clearSelection();
        categoryComboBox.getSelectionModel().clearSelection();
        nameField.clear();
        descriptionField.clear();
        priceField.clear();
        imagePathField.clear();
        sourceComboBox.setValue("ADMIN");
        externalIdField.clear();
        activeCheckBox.setSelected(true);
        errorLabel.setText("");
        setSelectionButtonsDisabled(true);
        deactivateButton.setText("Deactivate");
    }

    private void setSelectionButtonsDisabled(boolean disabled) {
        updateButton.setDisable(disabled);
        deactivateButton.setDisable(disabled);
    }

    private boolean ensureReady() {
        if (manageCatalogUseCase == null) {
            errorLabel.setText("Catalog service is not wired yet.");
            return false;
        }
        return true;
    }

    private CategoryRow requireSelectedCategory() {
        CategoryRow category = categoryComboBox.getValue();
        if (category == null) {
            throw new IllegalArgumentException("Select a category.");
        }
        return category;
    }

    private static BigDecimal parsePrice(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Price is required.");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid numeric price.");
        }
    }

    private static boolean contains(String text, String needle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }
}
