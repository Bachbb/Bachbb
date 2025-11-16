package com.libman.view;

import com.libman.data.LibraryDataStore;
import com.libman.model.Role;
import com.libman.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class AuthView extends BorderPane {

    private final LibraryDataStore dataStore = LibraryDataStore.getInstance();
    private final Consumer<User> loginSuccessHandler;

    private final Label feedbackLabel = new Label();

    public AuthView(Consumer<User> loginSuccessHandler) {
        this.loginSuccessHandler = loginSuccessHandler;
        createLayout();
    }

    private void createLayout() {
        var container = new VBox(18);
        container.setPadding(new Insets(32, 40, 32, 40));
        container.setAlignment(Pos.TOP_CENTER);
        container.getStyleClass().add("auth-container");

        var title = new Label("LibMan - Hệ thống thư viện");
        title.getStyleClass().add("view-title");
        var subtitle = new Label("Đăng nhập để tiếp tục. Bạn đọc có thể tự đăng ký tài khoản.");
        subtitle.getStyleClass().add("view-subtitle");

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab loginTab = new Tab("Đăng nhập", buildLoginForm());
        Tab registerTab = new Tab("Đăng ký", buildRegisterForm());
        tabPane.getTabs().addAll(loginTab, registerTab);

        feedbackLabel.getStyleClass().add("feedback-label");
        feedbackLabel.setWrapText(true);
        feedbackLabel.setMaxWidth(Double.MAX_VALUE);

        container.getChildren().addAll(title, subtitle, tabPane, feedbackLabel);
        VBox.setVgrow(tabPane, Priority.ALWAYS);
        setCenter(container);
    }

    private VBox buildLoginForm() {
        var usernameField = new TextField();
        usernameField.setPromptText("Tên đăng nhập");

        var passwordField = new PasswordField();
        passwordField.setPromptText("Mật khẩu");

        var loginButton = new Button("Đăng nhập");
        loginButton.getStyleClass().add("primary-button");
        loginButton.setDefaultButton(true);

        loginButton.setOnAction(event -> handleLogin(usernameField.getText(), passwordField.getText()));
        passwordField.setOnAction(event -> loginButton.fire());

        var form = new GridPane();
        form.getStyleClass().add("form-card");
        form.setVgap(12);
        form.setHgap(10);
        form.add(new Label("Tên đăng nhập"), 0, 0);
        form.add(usernameField, 0, 1);
        form.add(new Label("Mật khẩu"), 0, 2);
        form.add(passwordField, 0, 3);
        form.add(loginButton, 0, 4);

        GridPane.setFillWidth(usernameField, true);
        GridPane.setFillWidth(passwordField, true);
        GridPane.setFillWidth(loginButton, true);
        loginButton.setMaxWidth(Double.MAX_VALUE);

        var wrapper = new VBox(12, form);
        wrapper.setAlignment(Pos.CENTER);
        return wrapper;
    }

    private VBox buildRegisterForm() {
        var usernameField = new TextField();
        usernameField.setPromptText("Tên đăng nhập (4-30 ký tự)");

        var passwordField = new PasswordField();
        passwordField.setPromptText("Mật khẩu (>= 6 ký tự)");

        var confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Nhập lại mật khẩu");

        var infoLabel = new Label("Tài khoản đăng ký mới sẽ ở vai trò Bạn đọc.");
        infoLabel.getStyleClass().add("form-hint");

        var registerButton = new Button("Đăng ký");
        registerButton.getStyleClass().add("primary-button");
        registerButton.setOnAction(event -> handleRegister(usernameField.getText(),
                passwordField.getText(),
                confirmPasswordField.getText()));

        var form = new GridPane();
        form.getStyleClass().add("form-card");
        form.setVgap(12);
        form.setHgap(10);
        form.add(new Label("Tên đăng nhập"), 0, 0);
        form.add(usernameField, 0, 1);
        form.add(new Label("Mật khẩu"), 0, 2);
        form.add(passwordField, 0, 3);
        form.add(new Label("Xác nhận mật khẩu"), 0, 4);
        form.add(confirmPasswordField, 0, 5);
        form.add(infoLabel, 0, 6);
        form.add(registerButton, 0, 7);

        GridPane.setFillWidth(usernameField, true);
        GridPane.setFillWidth(passwordField, true);
        GridPane.setFillWidth(confirmPasswordField, true);
        registerButton.setMaxWidth(Double.MAX_VALUE);

        var wrapper = new VBox(12, form);
        wrapper.setAlignment(Pos.CENTER);
        return wrapper;
    }

    private void handleLogin(String username, String password) {
        clearFeedback();
        dataStore.authenticate(username, password).ifPresentOrElse(user -> {
            feedbackLabel.setText("");
            loginSuccessHandler.accept(user);
        }, () -> showError("Thông tin đăng nhập không chính xác."));
    }

    private void handleRegister(String username, String password, String confirmPassword) {
        clearFeedback();
        if (username == null || username.isBlank()) {
            showError("Vui lòng nhập tên đăng nhập.");
            return;
        }
        if (password == null || password.isBlank()) {
            showError("Vui lòng nhập mật khẩu.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError("Mật khẩu xác nhận không trùng khớp.");
            return;
        }
        try {
            var trimmedUsername = username.trim();
            dataStore.registerUser(trimmedUsername, password, Role.READER);
            showSuccess("Đăng ký thành công! Bạn có thể đăng nhập ngay bây giờ.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (IllegalStateException exception) {
            showError("Không thể đăng ký lúc này. Vui lòng thử lại sau.");
        }
    }

    private void showError(String message) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().remove("feedback-success");
        if (!feedbackLabel.getStyleClass().contains("feedback-error")) {
            feedbackLabel.getStyleClass().add("feedback-error");
        }
    }

    private void showSuccess(String message) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().remove("feedback-error");
        if (!feedbackLabel.getStyleClass().contains("feedback-success")) {
            feedbackLabel.getStyleClass().add("feedback-success");
        }
    }

    private void clearFeedback() {
        feedbackLabel.setText("");
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
    }
}

