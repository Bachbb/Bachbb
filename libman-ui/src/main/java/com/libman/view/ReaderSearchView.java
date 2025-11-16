package com.libman.view;

import com.libman.data.LibraryDataStore;
import com.libman.model.Document;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

public class ReaderSearchView extends BorderPane {

    private final LibraryDataStore dataStore = LibraryDataStore.getInstance();
    private final ObservableList<Document> results = FXCollections.observableArrayList();
    private final TableView<Document> tableView = new TableView<>();
    private final Label detailTitle = new Label();
    private final Label detailAuthor = new Label();
    private final Label detailPublisher = new Label();
    private final Label detailCategory = new Label();
    private final Label detailPublished = new Label();
    private final TextArea detailDescription = new TextArea();
    private final TextField searchField = new TextField();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ReaderSearchView() {
        createLayout();
        configureTable();
        configureDetailSection();
        bindActions();

        refreshResults("");
    }

    private void createLayout() {
        setPadding(new Insets(16));

        var header = new VBox(8);
        header.setAlignment(Pos.TOP_LEFT);
        var title = new Label("Reader Module: Find Document Information");
        title.getStyleClass().add("view-title");
        var subtitle = new Label("Search by document name, author, or code. Select a row to view details.");
        subtitle.getStyleClass().add("view-subtitle");

        var searchRow = new HBox(8);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        searchField.setPromptText("Enter document keyword…");
        searchField.setPrefColumnCount(35);
        var searchButton = new Button("Search");
        searchButton.setDefaultButton(true);
        searchRow.getChildren().addAll(new Label("Keyword:"), searchField, searchButton);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        header.getChildren().addAll(title, subtitle, searchRow);
        setTop(header);

        var splitPane = new SplitPane();
        splitPane.setOrientation(Orientation.HORIZONTAL);
        splitPane.setDividerPositions(0.6);

        tableView.setPrefWidth(600);
        splitPane.getItems().add(tableView);

        var detailBox = buildDetailPanel();
        splitPane.getItems().add(detailBox);

        setCenter(splitPane);

        searchButton.setOnAction(event -> refreshResults(searchField.getText()));
        searchField.setOnAction(event -> refreshResults(searchField.getText()));
    }

    private void configureTable() {
        tableView.setItems(results);
        tableView.setPlaceholder(new Label("No documents found"));

        TableColumn<Document, String> idColumn = new TableColumn<>("Code");
        idColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getId()));
        idColumn.setPrefWidth(120);

        TableColumn<Document, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getTitle()));
        titleColumn.setPrefWidth(250);

        TableColumn<Document, String> authorColumn = new TableColumn<>("Author");
        authorColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getAuthor()));
        authorColumn.setPrefWidth(180);

        TableColumn<Document, String> publisherColumn = new TableColumn<>("Publisher");
        publisherColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getPublisher()));
        publisherColumn.setPrefWidth(160);

        tableView.getColumns().setAll(java.util.List.of(idColumn, titleColumn, authorColumn, publisherColumn));

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) ->
                showDocumentDetail(newSelection));
    }

    private VBox buildDetailPanel() {
        var container = new VBox(12);
        container.setPadding(new Insets(12));
        container.getStyleClass().add("detail-panel");

        var heading = new Label("Document Detail");
        heading.getStyleClass().add("detail-heading");

        var grid = new GridPane();
        grid.setVgap(8);
        grid.setHgap(12);

        grid.add(new Label("Title:"), 0, 0);
        grid.add(detailTitle, 1, 0);

        grid.add(new Label("Author:"), 0, 1);
        grid.add(detailAuthor, 1, 1);

        grid.add(new Label("Publisher:"), 0, 2);
        grid.add(detailPublisher, 1, 2);

        grid.add(new Label("Category:"), 0, 3);
        grid.add(detailCategory, 1, 3);

        grid.add(new Label("Published:"), 0, 4);
        grid.add(detailPublished, 1, 4);

        detailDescription.setEditable(false);
        detailDescription.setWrapText(true);
        detailDescription.setPrefRowCount(10);

        container.getChildren().addAll(heading, grid, new Label("Description / Notes:"), detailDescription);
        return container;
    }

    private void configureDetailSection() {
        clearDetails();
    }

    private void bindActions() {
        tableView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                var selected = tableView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    showDocumentDetail(selected);
                }
            }
        });
    }

    private void refreshResults(String keyword) {
        results.setAll(dataStore.searchDocuments(keyword));
        if (!results.isEmpty()) {
            tableView.getSelectionModel().selectFirst();
        } else {
            clearDetails();
        }
    }

    private void showDocumentDetail(Document document) {
        if (document == null) {
            clearDetails();
            return;
        }
        detailTitle.setText(document.getTitle());
        detailAuthor.setText(document.getAuthor());
        detailPublisher.setText(document.getPublisher());
        detailCategory.setText(document.getCategory());
        detailPublished.setText(document.getPublishDate() == null
                ? "N/A"
                : dateFormatter.format(document.getPublishDate()));
        detailDescription.setText(document.getDescription());
    }

    private void clearDetails() {
        detailTitle.setText("—");
        detailAuthor.setText("—");
        detailPublisher.setText("—");
        detailCategory.setText("—");
        detailPublished.setText("—");
        detailDescription.clear();
    }
}

