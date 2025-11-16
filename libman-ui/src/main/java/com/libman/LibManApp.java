package com.libman;

import com.libman.model.Role;
import com.libman.model.User;
import com.libman.view.AuthView;
import com.libman.view.ReaderSearchView;
import com.libman.view.StaffImportView;
import javafx.application.Application;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.image.Image;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

/**
 * Main JavaFX application entry point for the LibMan demo.
 */
public class LibManApp extends Application {

    private Stage primaryStage;
    private Scene loginScene;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("LibMan - Library Management Demo");

        var iconStream = LibManApp.class.getResourceAsStream("/com/libman/books.png");
        if (iconStream != null) {
            stage.getIcons().add(new Image(iconStream));
        }

        this.loginScene = createLoginScene();
        stage.setScene(loginScene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    private Scene createLoginScene() {
        var authView = new AuthView(this::handleLoginSuccess);
        Scene scene = new Scene(authView, 480, 520);
        applyStylesheet(scene);
        return scene;
    }

    private void handleLoginSuccess(User user) {
        Scene mainScene = createMainScene(user);
        primaryStage.setScene(mainScene);
        primaryStage.centerOnScreen();
    }

    private Scene createMainScene(User user) {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab readerTab = new Tab("Tra cứu tài liệu", new ReaderSearchView());
        tabPane.getTabs().add(readerTab);

        if (user.getRole() == Role.ADMIN) {
            Tab staffTab = new Tab("Nhập tài liệu", new StaffImportView());
            tabPane.getTabs().add(staffTab);
        }

        BorderPane root = new BorderPane();
        root.setCenter(tabPane);
        root.setTop(buildHeader(user));

        Scene scene = new Scene(root, 1100, 720);
        applyStylesheet(scene);
        return scene;
    }

    private HBox buildHeader(User user) {
        var container = new HBox();
        container.setPadding(new Insets(12, 16, 12, 16));
        container.setSpacing(12);
        container.getStyleClass().add("app-header");

        var welcomeLabel = new Label("Xin chào, " + user.getUsername() + " (" + user.getRole().getDisplayName() + ")");
        welcomeLabel.getStyleClass().add("header-title");

        var logoutButton = new Button("Đăng xuất");
        logoutButton.getStyleClass().add("secondary-button");
        logoutButton.setOnAction(event -> {
            this.loginScene = createLoginScene();
            primaryStage.setScene(loginScene);
        });

        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        container.getChildren().addAll(welcomeLabel, spacer, logoutButton);
        return container;
    }

    private void applyStylesheet(Scene scene) {
        var stylesheet = LibManApp.class.getResource("/com/libman/application.css");
        if (stylesheet != null && !scene.getStylesheets().contains(stylesheet.toExternalForm())) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
    }
}

