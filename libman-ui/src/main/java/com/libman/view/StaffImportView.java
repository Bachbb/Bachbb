package com.libman.view;

import com.libman.data.LibraryDataStore;
import com.libman.model.Document;
import com.libman.model.ImportItem;
import com.libman.model.Supplier;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class StaffImportView extends BorderPane {

    private final LibraryDataStore dataStore = LibraryDataStore.getInstance();

    private final ComboBox<Supplier> supplierComboBox = new ComboBox<>();
    private final TextField supplierSearchField = new TextField();
    private final TextField newSupplierNameField = new TextField();
    private final TextField newSupplierTaxField = new TextField();
    private final TextField newSupplierPhoneField = new TextField();
    private final TextField newSupplierEmailField = new TextField();

    private final TextField documentCodeField = new TextField();
    private final TextField documentTitleField = new TextField();
    private final TextField documentAuthorField = new TextField();
    private final TextField documentPublisherField = new TextField();
    private final TextField documentCategoryField = new TextField();
    private final DatePicker documentPublishDatePicker = new DatePicker();
    private final TextArea documentDescriptionArea = new TextArea();

    private final TextField quantityField = new TextField();
    private final TextField unitPriceField = new TextField();

    private final ObservableList<ImportItem> importItems = FXCollections.observableArrayList();
    private final TableView<ImportItem> itemsTable = new TableView<>(importItems);

    private final Label totalDocumentsLabel = new Label("0");
    private final Label totalAmountLabel = new Label("0 ₫");

    private final DateTimeFormatter invoiceDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public StaffImportView() {
        createLayout();
        configureSupplierSection();
        configureDocumentSection();
        configureItemsTable();
        configureSummarySection();
        refreshSupplierList();
    }

    private void createLayout() {
        setPadding(new Insets(16));

        var container = new VBox(18);
        container.setFillWidth(true);

        var header = new VBox(6);
        var title = new Label("Staff Module: Import Documents from Supplier");
        title.getStyleClass().add("view-title");
        var subtitle = new Label("""
                Workflow: choose supplier (add if missing) → search or add document info → enter quantity and unit price → repeat for all items → submit to generate invoice.""");
        subtitle.getStyleClass().add("view-subtitle");
        header.getChildren().addAll(title, subtitle);

        var supplierSection = buildSupplierSection();
        var documentSection = buildDocumentSection();
        var itemsSection = buildItemsSection();
        var summarySection = buildSummarySection();

        container.getChildren().addAll(header,
                supplierSection,
                documentSection,
                itemsSection,
                summarySection);

        VBox.setVgrow(itemsSection, Priority.ALWAYS);

        setCenter(container);
    }

    private VBox buildSupplierSection() {
        var box = new VBox(8);
        box.getStyleClass().add("group-box");
        box.setPadding(new Insets(12));

        var heading = new Label("1. Select Supplier");
        heading.getStyleClass().add("group-heading");

        supplierSearchField.setPromptText("Search supplier by name...");
        supplierSearchField.textProperty().addListener((obs, oldValue, newValue) -> filterSuppliers(newValue));

        supplierComboBox.setPromptText("Choose supplier");
        supplierComboBox.setPrefWidth(360);

        var searchRow = new HBox(8, new Label("Supplier list:"), supplierComboBox);
        HBox.setHgrow(supplierComboBox, Priority.ALWAYS);

        var newSupplierHeader = new Label("Add new supplier (if not found)");
        newSupplierHeader.getStyleClass().add("section-subtitle");

        var newSupplierGrid = new GridPane();
        newSupplierGrid.setHgap(12);
        newSupplierGrid.setVgap(8);
        newSupplierGrid.getColumnConstraints().add(new ColumnConstraints(140));
        newSupplierGrid.getColumnConstraints().add(new ColumnConstraints(220, 220, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true));

        newSupplierGrid.add(new Label("Name*"), 0, 0);
        newSupplierGrid.add(newSupplierNameField, 1, 0);

        newSupplierGrid.add(new Label("Tax code"), 0, 1);
        newSupplierGrid.add(newSupplierTaxField, 1, 1);

        newSupplierGrid.add(new Label("Phone"), 0, 2);
        newSupplierGrid.add(newSupplierPhoneField, 1, 2);

        newSupplierGrid.add(new Label("Email"), 0, 3);
        newSupplierGrid.add(newSupplierEmailField, 1, 3);

        var addSupplierButton = new Button("Add Supplier");
        addSupplierButton.setOnAction(event -> handleAddSupplier());

        box.getChildren().addAll(heading, supplierSearchField, searchRow, newSupplierHeader, newSupplierGrid, addSupplierButton);
        return box;
    }

    private VBox buildDocumentSection() {
        var box = new VBox(8);
        box.getStyleClass().add("group-box");
        box.setPadding(new Insets(12));

        var heading = new Label("2. Document Information");
        heading.getStyleClass().add("group-heading");

        var grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.getColumnConstraints().add(new ColumnConstraints(140));
        grid.getColumnConstraints().add(new ColumnConstraints(220, 220, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true));

        documentCodeField.setPromptText("Scan or enter code");
        documentTitleField.setPromptText("Document title");
        documentAuthorField.setPromptText("Author");
        documentPublisherField.setPromptText("Publisher");
        documentCategoryField.setPromptText("Category (e.g., Textbook)");
        documentDescriptionArea.setPromptText("Short description");
        documentDescriptionArea.setWrapText(true);
        documentDescriptionArea.setPrefRowCount(3);
        documentPublishDatePicker.setPromptText("Publish date");

        grid.add(new Label("Code*"), 0, 0);
        grid.add(documentCodeField, 1, 0);

        var searchButton = new Button("Find existing");
        searchButton.setOnAction(event -> handleFindDocument());
        grid.add(searchButton, 2, 0);

        grid.add(new Label("Title*"), 0, 1);
        grid.add(documentTitleField, 1, 1);

        grid.add(new Label("Author"), 0, 2);
        grid.add(documentAuthorField, 1, 2);

        grid.add(new Label("Publisher"), 0, 3);
        grid.add(documentPublisherField, 1, 3);

        grid.add(new Label("Category"), 0, 4);
        grid.add(documentCategoryField, 1, 4);

        grid.add(new Label("Publish date"), 0, 5);
        grid.add(documentPublishDatePicker, 1, 5);

        grid.add(new Label("Description"), 0, 6);
        grid.add(documentDescriptionArea, 1, 6, 2, 1);

        var saveDocumentButton = new Button("Save / Update Document");
        saveDocumentButton.setOnAction(event -> handleSaveDocument());

        box.getChildren().addAll(heading, grid, saveDocumentButton);
        return box;
    }

    private VBox buildItemsSection() {
        var box = new VBox(8);
        box.getStyleClass().add("group-box");
        box.setPadding(new Insets(12));

        var heading = new Label("3. Import Items");
        heading.getStyleClass().add("group-heading");

        itemsTable.setPrefHeight(240);

        quantityField.setPromptText("Quantity");
        unitPriceField.setPromptText("Unit price");

        var itemControls = new HBox(8);
        itemControls.setAlignment(Pos.CENTER_LEFT);
        var addItemButton = new Button("Add Item");
        addItemButton.setOnAction(event -> handleAddItem());
        itemControls.getChildren().addAll(new Label("Quantity*"), quantityField, new Label("Unit price (₫)*"), unitPriceField, addItemButton);

        box.getChildren().addAll(heading, itemsTable, itemControls);
        VBox.setVgrow(itemsTable, Priority.ALWAYS);
        return box;
    }

    private VBox buildSummarySection() {
        var box = new VBox(10);
        box.getStyleClass().add("group-box");
        box.setPadding(new Insets(12));

        var heading = new Label("4. Submit Invoice");
        heading.getStyleClass().add("group-heading");

        var summaryGrid = new GridPane();
        summaryGrid.setHgap(12);
        summaryGrid.setVgap(8);
        summaryGrid.add(new Label("Items:"), 0, 0);
        summaryGrid.add(totalDocumentsLabel, 1, 0);
        summaryGrid.add(new Label("Total amount:"), 0, 1);
        summaryGrid.add(totalAmountLabel, 1, 1);

        var submitButton = new Button("Submit & Print Invoice");
        submitButton.disableProperty().bind(Bindings.or(
                supplierComboBox.getSelectionModel().selectedItemProperty().isNull(),
                Bindings.isEmpty(importItems)));
        submitButton.setOnAction(event -> handleSubmitInvoice());

        box.getChildren().addAll(heading, summaryGrid, submitButton);
        return box;
    }

    private void configureSupplierSection() {
        supplierComboBox.setItems(FXCollections.observableArrayList(dataStore.getSuppliers()));
        supplierComboBox.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Supplier supplier) {
                return supplier == null ? "" : supplier.getName();
            }

            @Override
            public Supplier fromString(String string) {
                return supplierComboBox.getItems().stream()
                        .filter(supplier -> supplier.getName().equalsIgnoreCase(string))
                        .findFirst()
                        .orElse(null);
            }
        });
    }

    private void configureDocumentSection() {
        documentPublishDatePicker.setConverter(new javafx.util.StringConverter<>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : formatter.format(date);
            }

            @Override
            public LocalDate fromString(String string) {
                if (string == null || string.isBlank()) {
                    return null;
                }
                return LocalDate.parse(string, formatter);
            }
        });
    }

    private void configureItemsTable() {
        TableColumn<ImportItem, String> codeColumn = new TableColumn<>("Document code");
        codeColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(param.getValue().getDocument().getId()));
        codeColumn.setPrefWidth(140);

        TableColumn<ImportItem, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(param.getValue().getDocument().getTitle()));
        titleColumn.setPrefWidth(220);

        TableColumn<ImportItem, Integer> quantityColumn = new TableColumn<>("Quantity");
        quantityColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(param.getValue().getQuantity()));
        quantityColumn.setPrefWidth(80);

        TableColumn<ImportItem, String> unitPriceColumn = new TableColumn<>("Unit price");
        unitPriceColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(formatCurrency(param.getValue().getUnitPrice())));
        unitPriceColumn.setPrefWidth(110);

        TableColumn<ImportItem, String> totalColumn = new TableColumn<>("Total");
        totalColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(formatCurrency(param.getValue().getTotalPrice())));
        totalColumn.setPrefWidth(120);

        TableColumn<ImportItem, ImportItem> actionColumn = new TableColumn<>("Actions");
        actionColumn.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(param.getValue()));
        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button deleteButton = new Button("Remove");

            @Override
            protected void updateItem(ImportItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    deleteButton.setOnAction(event -> {
                        importItems.remove(item);
                        updateTotals();
                    });
                    setGraphic(deleteButton);
                }
            }
        });
        actionColumn.setPrefWidth(100);

        itemsTable.getColumns().setAll(java.util.List.of(codeColumn, titleColumn, quantityColumn, unitPriceColumn, totalColumn, actionColumn));
        itemsTable.setPlaceholder(new Label("No import items yet. Add documents below."));
    }

    private void configureSummarySection() {
        updateTotals();
    }

    private void refreshSupplierList() {
        supplierComboBox.getItems().setAll(dataStore.getSuppliers());
        supplierComboBox.getSelectionModel().clearSelection();
        supplierSearchField.clear();
    }

    private void filterSuppliers(String keyword) {
        var list = FXCollections.observableArrayList(dataStore.getSuppliers());
        if (keyword != null && !keyword.isBlank()) {
            var normalized = keyword.toLowerCase(Locale.ROOT);
            list.removeIf(supplier -> !supplier.getName().toLowerCase(Locale.ROOT).contains(normalized));
        }
        supplierComboBox.setItems(list);
    }

    private void handleAddSupplier() {
        var name = newSupplierNameField.getText();
        if (name == null || name.isBlank()) {
            showWarning("Supplier name is required.");
            return;
        }
        var supplier = new Supplier("SUP-" + System.currentTimeMillis(), name.trim(),
                newSupplierTaxField.getText(), newSupplierPhoneField.getText(), newSupplierEmailField.getText(), "");
        dataStore.addSupplier(supplier);
        refreshSupplierList();
        supplierComboBox.getSelectionModel().select(supplier);
        newSupplierNameField.clear();
        newSupplierTaxField.clear();
        newSupplierPhoneField.clear();
        newSupplierEmailField.clear();
        showInfo("Supplier added successfully.");
    }

    private void handleFindDocument() {
        var code = documentCodeField.getText();
        if (code == null || code.isBlank()) {
            showWarning("Enter document code to search.");
            return;
        }
        dataStore.findDocumentById(code.trim()).ifPresentOrElse(this::loadDocumentIntoForm,
                () -> showInfo("Document not found. Please fill in the information to add a new document."));
    }

    private void handleSaveDocument() {
        var document = buildDocumentFromForm();
        if (document == null) {
            return;
        }
        dataStore.addOrUpdateDocument(document);
        showInfo("Document information saved.");
    }

    private void handleAddItem() {
        var document = buildDocumentFromForm();
        if (document == null) {
            return;
        }
        dataStore.addOrUpdateDocument(document);

        int quantity;
        double unitPrice;
        try {
            quantity = Integer.parseInt(quantityField.getText());
            if (quantity <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showWarning("Quantity must be a positive integer.");
            return;
        }

        try {
            unitPrice = Double.parseDouble(unitPriceField.getText());
            if (unitPrice <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showWarning("Unit price must be a positive number.");
            return;
        }

        var existingItem = importItems.stream()
                .filter(item -> item.getDocument().getId().equalsIgnoreCase(document.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
            existingItem.setUnitPrice(unitPrice);
            itemsTable.refresh();
        } else {
            importItems.add(new ImportItem(document, quantity, unitPrice));
        }
        quantityField.clear();
        unitPriceField.clear();
        updateTotals();
    }

    private void handleSubmitInvoice() {
        var supplier = supplierComboBox.getSelectionModel().getSelectedItem();
        if (supplier == null) {
            showWarning("Select a supplier before submitting.");
            return;
        }
        if (importItems.isEmpty()) {
            showWarning("Add at least one import item.");
            return;
        }

        var invoice = dataStore.createImportInvoice(supplier, importItems);
        var message = new StringBuilder()
                .append("Invoice ID: ").append(invoice.getId()).append('\n')
                .append("Supplier: ").append(invoice.getSupplier().getName()).append('\n')
                .append("Created At: ").append(invoiceDateFormatter.format(invoice.getCreatedAt())).append('\n')
                .append("Items:\n");
        invoice.getItems().forEach(item -> message.append("- ")
                .append(item.getDocument().getTitle())
                .append(" (").append(item.getDocument().getId()).append(") : ")
                .append(item.getQuantity()).append(" × ").append(formatCurrency(item.getUnitPrice()))
                .append(" = ").append(formatCurrency(item.getTotalPrice()))
                .append('\n'));
        message.append("Total Amount: ").append(formatCurrency(invoice.getTotalAmount())).append('\n');

        showInfo("Invoice created successfully!\n\n" + message);
        importItems.clear();
        updateTotals();
    }

    private Document buildDocumentFromForm() {
        var code = documentCodeField.getText();
        if (code == null || code.isBlank()) {
            showWarning("Document code is required.");
            return null;
        }
        var title = documentTitleField.getText();
        if (title == null || title.isBlank()) {
            showWarning("Document title is required.");
            return null;
        }
        var document = new Document(code.trim(), title.trim());
        document.setAuthor(documentAuthorField.getText());
        document.setPublisher(documentPublisherField.getText());
        document.setCategory(documentCategoryField.getText());
        document.setPublishDate(documentPublishDatePicker.getValue());
        document.setDescription(documentDescriptionArea.getText());
        return document;
    }

    private void loadDocumentIntoForm(Document document) {
        documentCodeField.setText(document.getId());
        documentTitleField.setText(document.getTitle());
        documentAuthorField.setText(document.getAuthor());
        documentPublisherField.setText(document.getPublisher());
        documentCategoryField.setText(document.getCategory());
        documentPublishDatePicker.setValue(document.getPublishDate());
        documentDescriptionArea.setText(document.getDescription());
    }

    private void updateTotals() {
        totalDocumentsLabel.setText(String.valueOf(importItems.stream().mapToInt(ImportItem::getQuantity).sum()));
        var totalAmount = importItems.stream().mapToDouble(ImportItem::getTotalPrice).sum();
        totalAmountLabel.setText(formatCurrency(totalAmount));
    }

    private void showWarning(String message) {
        var alert = new Alert(Alert.AlertType.WARNING);
        alert.setHeaderText("Validation warning");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        var alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText("Information");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String formatCurrency(double amount) {
        return String.format(Locale.US, "%,.0f ₫", amount);
    }
}

