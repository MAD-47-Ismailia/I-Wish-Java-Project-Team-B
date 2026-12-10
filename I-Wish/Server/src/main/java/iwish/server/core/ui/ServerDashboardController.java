package iwish.server.core.ui;

import iwish.server.core.AppContext;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.ServerCore;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.stage.Stage;

/**
 * JavaFX controller for {@code ServerDashboardView.fxml}.
 * All server start/stop work executes on background threads; UI updates run on {@code Platform.runLater}.
 */
public class ServerDashboardController {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    @FXML
    private Label statusLabel;

    @FXML
    private Label lanAddressLabel;

    @FXML
    private Button catalogButton;

    @FXML
    private Label portLabel;

    @FXML
    private Label socketStatusLabel;

    @FXML
    private Label dbStatusLabel;

    @FXML
    private Label dbMetaLabel;

    @FXML
    private Label clientsCountLabel;

    @FXML
    private Label catalogCountLabel;

    @FXML
    private Button startButton;

    @FXML
    private Button stopButton;

    @FXML
    private Label clientsBadgeLabel;

    @FXML
    private Label tablePortLabel;

    @FXML
    private TableView<ClientRow> clientsTableView;

    @FXML
    private TableColumn<ClientRow, String> clientIdColumn;

    @FXML
    private TableColumn<ClientRow, String> clientUserColumn;

    @FXML
    private TableColumn<ClientRow, String> clientIpColumn;

    @FXML
    private TableColumn<ClientRow, String> clientEnvColumn;

    @FXML
    private TableColumn<ClientRow, String> clientLatencyColumn;

    @FXML
    private TableColumn<ClientRow, String> clientStatusColumn;

    @FXML
    private TableColumn<ClientRow, String> clientActionColumn;

    @FXML
    private Label logPortBadgeLabel;

    @FXML
    private ToggleButton logAllToggleButton;

    @FXML
    private ToggleGroup logFilterToggleGroup;

    @FXML
    private ToggleButton logInfoToggleButton;

    @FXML
    private ToggleButton logWarnToggleButton;

    @FXML
    private ToggleButton logErrToggleButton;

    @FXML
    private Button clearLogButton;

    @FXML
    private TextArea logTextArea;

    private final ObservableList<ClientRow> clientRows = FXCollections.observableArrayList();
    private final List<String> allLogLines = new ArrayList<>();

    private AppContext appContext;
    private Stage catalogStage;
    private volatile boolean transitionInProgress;

    @FXML
    private void initialize() {
        clientsTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        clientsTableView.setItems(clientRows);

        clientIdColumn.setCellValueFactory(cell -> cell.getValue().clientId);
        clientUserColumn.setCellValueFactory(cell -> cell.getValue().user);
        clientIpColumn.setCellValueFactory(cell -> cell.getValue().remoteIp);
        clientEnvColumn.setCellValueFactory(cell -> cell.getValue().connectedAt);
        clientLatencyColumn.setCellValueFactory(cell -> cell.getValue().protocol);
        clientStatusColumn.setCellValueFactory(cell -> cell.getValue().status);
        clientActionColumn.setCellValueFactory(cell -> cell.getValue().clientId);
        clientActionColumn.setCellFactory(col -> new DisconnectActionCell());

        if (logFilterToggleGroup != null) {
            logFilterToggleGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> refreshLogView());
        }

        stopButton.setDisable(true);
        applyStoppedVisuals(5005, ServerCore.resolveLanIp());
    }

    /**
     * Connects this dashboard controller to the initialized {@link AppContext}.
     */
    public void bind(AppContext context) {
        this.appContext = Objects.requireNonNull(context, "context");
        ServerCore serverCore = context.getServerCore();
        serverCore.setLogListener(line -> Platform.runLater(() -> appendLog(line)));
        serverCore.setStatusListener(() -> Platform.runLater(this::refreshStatus));

        dbStatusLabel.setText("Connected");
        dbMetaLabel.setText("12 Tables • Derby Embedded");
        appendLog("[INFO] Derby database ready at " + context.getConfig().getDatabasePath());
        refreshStatus();
        refreshCatalogCount();
    }

    @FXML
    private void onStartButtonClicked(ActionEvent event) {
        if (appContext == null || transitionInProgress) {
            return;
        }
        transitionInProgress = true;
        startButton.setDisable(true);
        stopButton.setDisable(true);
        socketStatusLabel.setText("Starting...");

        Thread starter = new Thread(() -> {
            try {
                appContext.getServerCore().start();
            } catch (IOException ex) {
                Platform.runLater(() -> {
                    appendLog("[ERR] Failed to start server: " + ex.getMessage());
                    socketStatusLabel.setText("Bind failed: " + ex.getMessage());
                });
            } finally {
                transitionInProgress = false;
                Platform.runLater(this::refreshStatus);
            }
        }, "iwish-server-start");
        starter.setDaemon(true);
        starter.start();
    }

    @FXML
    private void onStopButtonClicked(ActionEvent event) {
        if (appContext == null || transitionInProgress) {
            return;
        }
        transitionInProgress = true;
        startButton.setDisable(true);
        stopButton.setDisable(true);
        socketStatusLabel.setText("Stopping...");

        Thread stopper = new Thread(() -> {
            try {
                appContext.getServerCore().stop();
            } finally {
                transitionInProgress = false;
                Platform.runLater(this::refreshStatus);
            }
        }, "iwish-server-stop");
        stopper.setDaemon(true);
        stopper.start();
    }
    @FXML
    private void onCatalogButtonClicked(ActionEvent event) {
        if (catalogStage != null && catalogStage.isShowing()) {
            catalogStage.toFront();
            catalogStage.requestFocus();
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/iwish/server/core/ui/CatalogAdminView.fxml"));
            Parent root = loader.load();
            CatalogAdminController controller = loader.getController();
            if (appContext != null) {
                controller.setManageCatalogUseCase(appContext.getManageCatalogUseCase());
            }

            Stage stage = new Stage();
            stage.setTitle("Catalog Admin");
            stage.setMinWidth(920);
            stage.setMinHeight(620);
            if (catalogButton.getScene() != null) {
                stage.initOwner(catalogButton.getScene().getWindow());
            }
            stage.setScene(new Scene(root));
            stage.setOnHidden(e -> {
                catalogStage = null;
                refreshCatalogCount();
            });
            controller.setOnBack(stage::close);

            this.catalogStage = stage;
            stage.show();
        } catch (Exception e) {
            appendLog("[ERR] Cannot open Catalog Admin: " + e.getMessage());
            new Alert(Alert.AlertType.ERROR, "Cannot open Catalog Admin: " + e.getMessage()).show();
        }
    }

    private void refreshCatalogCount() {
        if (appContext == null || catalogCountLabel == null) {
            return;
        }
        try {
            long activeCount = appContext.getManageCatalogUseCase().listAll().stream()
                    .filter(ProductRow::active)
                    .count();
            catalogCountLabel.setText(activeCount + " Active");
        } catch (RuntimeException ex) {
            appendLog("[WARN] Could not refresh catalog count: " + ex.getMessage());
        }
    }
    
    @FXML
    private void onClearLogButtonClicked(ActionEvent event) {
        allLogLines.clear();
        logTextArea.clear();
    }

    private void refreshStatus() {
        if (appContext == null) {
            return;
        }
        ServerCore serverCore = appContext.getServerCore();
        int port = serverCore.getPort();
        String lanIp = ServerCore.resolveLanIp();
        boolean running = serverCore.isRunning();

        if (!transitionInProgress) {
            startButton.setDisable(running);
            stopButton.setDisable(!running);
        }

        if (running) {
            applyRunningVisuals(port, lanIp);
        } else {
            applyStoppedVisuals(port, lanIp);
        }

        List<ClientHandler> clients = serverCore.getConnectedClients();
        clientRows.clear();
        for (ClientHandler client : clients) {
            clientRows.add(new ClientRow(
                    client,
                    "#" + client.getConnectionId(),
                    client.getUserDisplay(),
                    client.getRemoteAddress(),
                    TIME_FMT.format(client.getConnectedAt()),
                    "TCP Frame",
                    client.isAuthenticated() ? "AUTHENTICATED" : "CONNECTED"
            ));
        }

        int count = clients.size();
        clientsCountLabel.setText(count + (count == 1 ? " Client" : " Clients"));
        clientsBadgeLabel.setText(count + " Connected");
    }

    private void applyRunningVisuals(int port, String lanIp) {
        statusLabel.setText("● ONLINE (PORT " + port + ")");
        statusLabel.getStyleClass().removeAll("status-pill-offline", "status-pill-online");
        statusLabel.getStyleClass().add("status-pill-online");
        lanAddressLabel.setText("LAN TCP: " + lanIp + ":" + port + " (Java Serialization)");
        portLabel.setText("Port " + port);
        socketStatusLabel.setText("LAN Socket Listening");
        tablePortLabel.setText("Port " + port);
        logPortBadgeLabel.setText("TCP :" + port);
    }

    private void applyStoppedVisuals(int port, String lanIp) {
        statusLabel.setText("● OFFLINE (PORT " + port + ")");
        statusLabel.getStyleClass().removeAll("status-pill-offline", "status-pill-online");
        statusLabel.getStyleClass().add("status-pill-offline");
        lanAddressLabel.setText("LAN TCP: " + lanIp + ":" + port + " (Offline)");
        portLabel.setText("Port " + port);
        socketStatusLabel.setText("Server Stopped");
        tablePortLabel.setText("Port " + port);
        logPortBadgeLabel.setText("TCP :" + port);
    }

    private void appendLog(String line) {
        allLogLines.add(line);
        if (matchesCurrentFilter(line)) {
            if (!logTextArea.getText().isEmpty()) {
                logTextArea.appendText("\n");
            }
            logTextArea.appendText(line);
        }
    }

    private void refreshLogView() {
        StringBuilder sb = new StringBuilder();
        for (String line : allLogLines) {
            if (matchesCurrentFilter(line)) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(line);
            }
        }
        logTextArea.setText(sb.toString());
        logTextArea.positionCaret(sb.length());
    }

    private boolean matchesCurrentFilter(String line) {
        if (logFilterToggleGroup == null) {
            return true;
        }
        Toggle selected = logFilterToggleGroup.getSelectedToggle();
        if (selected == null || selected == logAllToggleButton) {
            return true;
        }
        if (selected == logInfoToggleButton) {
            return line.startsWith("[INFO]");
        }
        if (selected == logWarnToggleButton) {
            return line.startsWith("[WARN]");
        }
        if (selected == logErrToggleButton) {
            return line.startsWith("[ERR]");
        }
        return true;
    }

    /**
     * Table row model for connected TCP clients.
     */
    public static final class ClientRow {
        private final ClientHandler handler;
        private final StringProperty clientId;
        private final StringProperty user;
        private final StringProperty remoteIp;
        private final StringProperty connectedAt;
        private final StringProperty protocol;
        private final StringProperty status;

        ClientRow(ClientHandler handler,
                  String clientId,
                  String user,
                  String remoteIp,
                  String connectedAt,
                  String protocol,
                  String status) {
            this.handler = handler;
            this.clientId = new SimpleStringProperty(clientId);
            this.user = new SimpleStringProperty(user);
            this.remoteIp = new SimpleStringProperty(remoteIp);
            this.connectedAt = new SimpleStringProperty(connectedAt);
            this.protocol = new SimpleStringProperty(protocol);
            this.status = new SimpleStringProperty(status);
        }
    }

    private final class DisconnectActionCell extends TableCell<ClientRow, String> {
        private final Button disconnectButton = new Button("Drop");

        DisconnectActionCell() {
            disconnectButton.getStyleClass().add("btn-outline-danger");
            disconnectButton.setOnAction(e -> {
                ClientRow row = getTableRow() == null ? null : getTableRow().getItem();
                if (row != null) {
                    Thread closer = new Thread(row.handler::close, "iwish-drop-client");
                    closer.setDaemon(true);
                    closer.start();
                }
            });
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty || item == null ? null : disconnectButton);
        }
    }
}
