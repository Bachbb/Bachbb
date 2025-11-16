package com.libman.data;

import com.libman.model.Document;
import com.libman.model.ImportInvoice;
import com.libman.model.ImportItem;
import com.libman.model.Role;
import com.libman.model.Supplier;
import com.libman.model.User;
import com.libman.security.PasswordService;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public class LibraryDataStore {

    private static final LibraryDataStore INSTANCE = new LibraryDataStore();
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,30}$");

    private final PasswordService passwordService = new PasswordService();

    private LibraryDataStore() {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            initializeSchema(connection);
            seedData(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to initialize database schema", exception);
        }
    }

    public static LibraryDataStore getInstance() {
        return INSTANCE;
    }

    public List<Document> searchDocuments(String keyword) {
        String sql = """
                SELECT id, title, author, publisher, publish_date, category, description
                FROM documents
                WHERE (? IS NULL OR ? = '' OR LOWER(title) LIKE ? OR LOWER(id) LIKE ? OR LOWER(author) LIKE ?)
                ORDER BY title
                """;
        String normalized = keyword == null ? null : keyword.trim().toLowerCase(Locale.ROOT);
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setString(2, normalized);
            String like = normalized == null || normalized.isBlank() ? "%" : "%" + normalized + "%";
            statement.setString(3, like);
            statement.setString(4, like);
            statement.setString(5, like);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Document> documents = new ArrayList<>();
                while (resultSet.next()) {
                    documents.add(mapDocument(resultSet));
                }
                return documents;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to search documents", exception);
        }
    }

    public Optional<Document> findDocumentById(String id) {
        String sql = """
                SELECT id, title, author, publisher, publish_date, category, description
                FROM documents
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapDocument(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find document by id", exception);
        }
    }

    public Document addOrUpdateDocument(Document document) {
        Objects.requireNonNull(document, "document");
        String sql = """
                INSERT INTO documents (id, title, author, publisher, publish_date, category, description)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    title = VALUES(title),
                    author = VALUES(author),
                    publisher = VALUES(publisher),
                    publish_date = VALUES(publish_date),
                    category = VALUES(category),
                    description = VALUES(description)
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, document.getId());
            statement.setString(2, document.getTitle());
            statement.setString(3, document.getAuthor());
            statement.setString(4, document.getPublisher());
            if (document.getPublishDate() != null) {
                statement.setDate(5, Date.valueOf(document.getPublishDate()));
            } else {
                statement.setDate(5, null);
            }
            statement.setString(6, document.getCategory());
            statement.setString(7, document.getDescription());
            statement.executeUpdate();
            return document;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to add or update document", exception);
        }
    }

    public List<Supplier> getSuppliers() {
        String sql = """
                SELECT id, name, tax_code, phone, email, address
                FROM suppliers
                ORDER BY name
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Supplier> suppliers = new ArrayList<>();
            while (resultSet.next()) {
                suppliers.add(mapSupplier(resultSet));
            }
            return suppliers;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load suppliers", exception);
        }
    }

    public Optional<Supplier> findSupplierByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        var normalized = name.trim().toLowerCase(Locale.ROOT);
        String sql = """
                SELECT id, name, tax_code, phone, email, address
                FROM suppliers
                WHERE LOWER(name) = ?
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapSupplier(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to find supplier by name", exception);
        }
    }

    public Supplier addSupplier(Supplier supplier) {
        Objects.requireNonNull(supplier, "supplier");
        String sql = """
                INSERT INTO suppliers (id, name, tax_code, phone, email, address)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    name = VALUES(name),
                    tax_code = VALUES(tax_code),
                    phone = VALUES(phone),
                    email = VALUES(email),
                    address = VALUES(address)
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, supplier.getId());
            statement.setString(2, supplier.getName());
            statement.setString(3, supplier.getTaxCode());
            statement.setString(4, supplier.getPhone());
            statement.setString(5, supplier.getEmail());
            statement.setString(6, supplier.getAddress());
            statement.executeUpdate();
            return supplier;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to add supplier", exception);
        }
    }

    public ImportInvoice createImportInvoice(Supplier supplier, List<ImportItem> items) {
        Objects.requireNonNull(supplier, "supplier");
        Objects.requireNonNull(items, "items");
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Invoice requires at least one item");
        }
        String invoiceId = generateInvoiceId();
        LocalDateTime createdAt = LocalDateTime.now();
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement invoiceStmt = connection.prepareStatement("""
                    INSERT INTO import_invoices (id, supplier_id, created_at)
                    VALUES (?, ?, ?)
                    """)) {
                invoiceStmt.setString(1, invoiceId);
                invoiceStmt.setString(2, supplier.getId());
                invoiceStmt.setTimestamp(3, Timestamp.valueOf(createdAt));
                invoiceStmt.executeUpdate();
            }

            try (PreparedStatement itemStmt = connection.prepareStatement("""
                    INSERT INTO import_items (invoice_id, document_id, quantity, unit_price)
                    VALUES (?, ?, ?, ?)
                    """)) {
                for (ImportItem item : items) {
                    itemStmt.setString(1, invoiceId);
                    itemStmt.setString(2, item.getDocument().getId());
                    itemStmt.setInt(3, item.getQuantity());
                    itemStmt.setDouble(4, item.getUnitPrice());
                    itemStmt.addBatch();
                }
                itemStmt.executeBatch();
            }
            connection.commit();
            return new ImportInvoice(invoiceId, supplier, createdAt, new ArrayList<>(items));
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to create import invoice", exception);
        }
    }

    public List<ImportInvoice> getInvoices() {
        String invoiceSql = """
                SELECT inv.id,
                       inv.supplier_id,
                       inv.created_at,
                       sup.name,
                       sup.tax_code,
                       sup.phone,
                       sup.email,
                       sup.address
                FROM import_invoices inv
                JOIN suppliers sup ON inv.supplier_id = sup.id
                ORDER BY inv.created_at DESC
                """;

        String itemSql = """
                SELECT invoice_id, document_id, quantity, unit_price,
                       doc.title, doc.author, doc.publisher, doc.publish_date, doc.category, doc.description
                FROM import_items
                JOIN documents doc ON import_items.document_id = doc.id
                WHERE invoice_id IN (%s)
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement invoiceStatement = connection.prepareStatement(invoiceSql);
             ResultSet invoiceResult = invoiceStatement.executeQuery()) {

            Map<String, ImportInvoice> invoiceMap = new LinkedHashMap<>();

            while (invoiceResult.next()) {
                String invoiceId = invoiceResult.getString("id");
                Supplier supplier = new Supplier(
                        invoiceResult.getString("supplier_id"),
                        invoiceResult.getString("name"),
                        invoiceResult.getString("tax_code"),
                        invoiceResult.getString("phone"),
                        invoiceResult.getString("email"),
                        invoiceResult.getString("address")
                );
                ImportInvoice invoice = new ImportInvoice(
                        invoiceId,
                        supplier,
                        invoiceResult.getTimestamp("created_at").toLocalDateTime(),
                        new ArrayList<>()
                );
                invoiceMap.put(invoiceId, invoice);
            }

            if (invoiceMap.isEmpty()) {
                return List.of();
            }

            String placeholders = String.join(",", invoiceMap.keySet().stream().map(id -> "?").toList());
            try (PreparedStatement itemStatement = connection.prepareStatement(itemSql.formatted(placeholders))) {
                int index = 1;
                for (String invoiceId : invoiceMap.keySet()) {
                    itemStatement.setString(index++, invoiceId);
                }
                try (ResultSet itemResult = itemStatement.executeQuery()) {
                    while (itemResult.next()) {
                        String invoiceId = itemResult.getString("invoice_id");
                        ImportInvoice invoice = invoiceMap.get(invoiceId);
                        if (invoice != null) {
                            Document document = new Document(
                                    itemResult.getString("document_id"),
                                    itemResult.getString("title"),
                                    itemResult.getString("author"),
                                    itemResult.getString("publisher"),
                                    toLocalDate(itemResult.getDate("publish_date")),
                                    itemResult.getString("category"),
                                    itemResult.getString("description")
                            );
                            ImportItem item = new ImportItem(
                                    document,
                                    itemResult.getInt("quantity"),
                                    itemResult.getDouble("unit_price")
                            );
                            invoice.addItem(item);
                        }
                    }
                }
            }

            return List.copyOf(invoiceMap.values());
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load invoices", exception);
        }
    }

    public Optional<User> authenticate(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        String trimmedUsername = username.trim().toLowerCase(Locale.ROOT);
        String sql = """
                SELECT id, username, password_hash, role
                FROM users
                WHERE LOWER(username) = ?
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, trimmedUsername);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String storedHash = resultSet.getString("password_hash");
                    if (passwordService.matches(password, storedHash)) {
                        return Optional.of(mapUser(resultSet));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to authenticate user", exception);
        }
    }

    public User registerUser(String username, String password, Role role) {
        Objects.requireNonNull(role, "role");
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống");
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new IllegalArgumentException("Tên đăng nhập chỉ gồm chữ, số, dấu gạch dưới (4-30 ký tự).");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }

        String trimmedUsername = username.trim();
        String normalizedUsername = trimmedUsername.toLowerCase(Locale.ROOT);
        String sql = """
                INSERT INTO users (username, password_hash, role)
                VALUES (?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            if (usernameExists(connection, normalizedUsername)) {
                throw new IllegalArgumentException("Tên đăng nhập đã tồn tại.");
            }
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, trimmedUsername);
                statement.setString(2, passwordService.hashPassword(password));
                statement.setString(3, role.name());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return new User(keys.getInt(1), trimmedUsername, role);
                    }
                }
            }
            throw new IllegalStateException("Không thể tạo tài khoản, vui lòng thử lại.");
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to register user", exception);
        }
    }

    private String generateInvoiceId() {
        return "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private void initializeSchema(Connection connection) throws SQLException {
        try (PreparedStatement documents = connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS documents (
                    id VARCHAR(64) PRIMARY KEY,
                    title VARCHAR(255) NOT NULL,
                    author VARCHAR(255),
                    publisher VARCHAR(255),
                    publish_date DATE,
                    category VARCHAR(100),
                    description TEXT
                )
                """);
             PreparedStatement suppliers = connection.prepareStatement("""
                     CREATE TABLE IF NOT EXISTS suppliers (
                         id VARCHAR(64) PRIMARY KEY,
                         name VARCHAR(255) NOT NULL,
                         tax_code VARCHAR(100),
                         phone VARCHAR(100),
                         email VARCHAR(255),
                         address VARCHAR(255),
                         UNIQUE KEY uk_suppliers_name (name)
                     )
                     """);
             PreparedStatement invoices = connection.prepareStatement("""
                     CREATE TABLE IF NOT EXISTS import_invoices (
                         id VARCHAR(64) PRIMARY KEY,
                         supplier_id VARCHAR(64) NOT NULL,
                         created_at DATETIME NOT NULL,
                         FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
                     )
                     """);
             PreparedStatement items = connection.prepareStatement("""
                     CREATE TABLE IF NOT EXISTS import_items (
                         invoice_id VARCHAR(64) NOT NULL,
                         document_id VARCHAR(64) NOT NULL,
                         quantity INT NOT NULL,
                         unit_price DOUBLE NOT NULL,
                         PRIMARY KEY (invoice_id, document_id),
                         FOREIGN KEY (invoice_id) REFERENCES import_invoices(id),
                         FOREIGN KEY (document_id) REFERENCES documents(id)
                     )
                     """);
             PreparedStatement users = connection.prepareStatement("""
                     CREATE TABLE IF NOT EXISTS users (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         username VARCHAR(100) NOT NULL UNIQUE,
                         password_hash VARCHAR(255) NOT NULL,
                         role VARCHAR(20) NOT NULL
                     )
                     """)) {
            documents.executeUpdate();
            suppliers.executeUpdate();
            invoices.executeUpdate();
            items.executeUpdate();
            users.executeUpdate();
        }
    }

    private void seedData(Connection connection) throws SQLException {
        if (isTableEmpty(connection, "documents")) {
            addOrUpdateDocument(new Document("DOC1001", "Introduction to Algorithms", "Thomas H. Cormen",
                    "MIT Press", LocalDate.of(2022, 1, 5), "Textbook",
                    "Comprehensive guide to algorithm design and analysis."));
            addOrUpdateDocument(new Document("DOC1002", "Design Patterns: Elements of Reusable Object-Oriented Software",
                    "Erich Gamma", "Addison-Wesley", LocalDate.of(2020, 3, 10), "Textbook",
                    "Classic book on object-oriented design patterns."));
            addOrUpdateDocument(new Document("DOC1003", "Modern Operating Systems", "Andrew S. Tanenbaum",
                    "Pearson", LocalDate.of(2021, 7, 20), "Textbook",
                    "Detailed overview of operating system concepts."));
            addOrUpdateDocument(new Document("DOC2001", "Nature Journal - June 2024", "Editorial Board",
                    "Nature Publishing Group", LocalDate.of(2024, 6, 1), "Journal",
                    "Latest research articles in natural sciences."));
        }

        if (isTableEmpty(connection, "suppliers")) {
            addSupplier(new Supplier("SUP-001", "Global Books Ltd.", "123456789", "+84-24-1234-5678",
                    "contact@globalbooks.com", "12 Nguyen Trai, Ha Noi"));
            addSupplier(new Supplier("SUP-002", "Academic Press", "987654321", "+84-28-8765-4321",
                    "info@academicpress.vn", "45 Le Loi, Ho Chi Minh City"));
        }

        if (isTableEmpty(connection, "users")) {
            createUser(connection, "admin", "admin123", Role.ADMIN);
            createUser(connection, "reader", "reader123", Role.READER);
        }
    }

    private boolean isTableEmpty(Connection connection, String table) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(1) FROM " + table);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getLong(1) == 0;
            }
        }
        return true;
    }

    private Document mapDocument(ResultSet resultSet) throws SQLException {
        return new Document(
                resultSet.getString("id"),
                resultSet.getString("title"),
                resultSet.getString("author"),
                resultSet.getString("publisher"),
                toLocalDate(resultSet.getDate("publish_date")),
                resultSet.getString("category"),
                resultSet.getString("description")
        );
    }

    private Supplier mapSupplier(ResultSet resultSet) throws SQLException {
        return new Supplier(
                resultSet.getString("id"),
                resultSet.getString("name"),
                resultSet.getString("tax_code"),
                resultSet.getString("phone"),
                resultSet.getString("email"),
                resultSet.getString("address")
        );
    }

    private LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private void createUser(Connection connection, String username, String password, Role role) throws SQLException {
        String trimmed = username.trim();
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO users (username, password_hash, role)
                VALUES (?, ?, ?)
                """)) {
            statement.setString(1, trimmed);
            statement.setString(2, passwordService.hashPassword(password));
            statement.setString(3, role.name());
            statement.executeUpdate();
        }
    }

    private boolean usernameExists(Connection connection, String normalizedUsername) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1 FROM users WHERE LOWER(username) = ?
                """)) {
            statement.setString(1, normalizedUsername);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private User mapUser(ResultSet resultSet) throws SQLException {
        return new User(
                resultSet.getInt("id"),
                resultSet.getString("username"),
                Role.valueOf(resultSet.getString("role"))
        );
    }
}
