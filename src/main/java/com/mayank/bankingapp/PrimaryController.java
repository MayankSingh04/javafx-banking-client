package com.mayank.bankingapp;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mayank.bankingapp.model.Account;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class PrimaryController {

    // --- FXML UI Elements ---
    @FXML private TableView<Account> accountTable;
    @FXML private TableColumn<Account, Long> idColumn;
    @FXML private TableColumn<Account, String> nameColumn;
    @FXML private TableColumn<Account, Double> balanceColumn;
    
    @FXML private TextField nameField;
    @FXML private TextField balanceField;
    @FXML private TextField transAccountIdField;
    @FXML private TextField transAmountField;
    @FXML private ComboBox<String> transTypeComboBox;
    @FXML private ComboBox<String> transPriorityComboBox;
    @FXML private TextArea logArea;
    
    // This list holds the data for the table. When this list changes, the table automatically updates.
    private ObservableList<Account> accountList = FXCollections.observableArrayList();

    // --- HTTP Client and JSON Mapper ---
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String BASE_URL = "http://localhost:8080/api";

    @FXML
    public void initialize() {
        // --- Initialize ComboBoxes ---
        transTypeComboBox.getItems().addAll("DEPOSIT", "WITHDRAW");
        transPriorityComboBox.getItems().addAll("STANDARD", "URGENT");
        transTypeComboBox.setValue("DEPOSIT");
        transPriorityComboBox.setValue("STANDARD");

        // --- Initialize TableView ---
        // This binds the table columns to the properties of our Account model class.
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("accountHolderName"));
        balanceColumn.setCellValueFactory(new PropertyValueFactory<>("balance"));
        
        // Tell the table to use our observable list for its data
        accountTable.setItems(accountList);
        
        // Fetch initial account data when the application starts
        refreshAccounts();
    }

    @FXML
    private void createAccount() {
        String name = nameField.getText();
        double balance = Double.parseDouble(balanceField.getText());
        Map<String, Object> accountData = Map.of("accountHolderName", name, "balance", balance);
        sendRequestAsync("/accounts", "POST", accountData);
    }
    
    @FXML
    private void refreshAccounts() {
        sendRequestAsync("/accounts", "GET", null);
    }

    @FXML
    private void submitTransaction() {
        long accountId = Long.parseLong(transAccountIdField.getText());
        double amount = Double.parseDouble(transAmountField.getText());
        String type = transTypeComboBox.getValue();
        String priority = transPriorityComboBox.getValue();
        
        Map<String, Object> transactionData = Map.of(
            "accountId", accountId, "amount", amount, "type", type, "priority", priority
        );
        sendRequestAsync("/transactions", "POST", transactionData);
    }

    @FXML
    private void processTransaction() {
        sendRequestAsync("/transactions/process", "POST", null);
    }

    private void sendRequestAsync(String endpoint, String method, Object bodyData) {
        try {
            String requestBody = bodyData != null ? objectMapper.writeValueAsString(bodyData) : "";

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + endpoint))
                    .header("Content-Type", "application/json");

            if ("POST".equalsIgnoreCase(method)) {
                builder.POST(HttpRequest.BodyPublishers.ofString(requestBody));
            } else if ("GET".equalsIgnoreCase(method)) {
                builder.GET();
            }

            HttpRequest request = builder.build();
            logToArea("Sending " + method + " request to " + endpoint + "...");

            CompletableFuture.runAsync(() -> {
                try {
                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                    Platform.runLater(() -> handleResponse(response, endpoint));
                } catch (Exception e) {
                     Platform.runLater(() -> logToArea("Error: " + e.getMessage()));
                }
            });
        } catch (Exception e) {
            logToArea("Error creating request: " + e.getMessage());
        }
    }
    
    private void handleResponse(HttpResponse<String> response, String endpoint) {
        logToArea("Response Code: " + response.statusCode());
        logToArea("Response Body: " + formatJson(response.body()));

        if (response.statusCode() == 200) {
            try {
                // If we are getting the list of all accounts, parse it as a List
                if (endpoint.equals("/accounts") && response.request().method().equals("GET")) {
                    List<Account> accounts = objectMapper.readValue(response.body(), new TypeReference<List<Account>>() {});
                    accountList.setAll(accounts); // Replace the entire list with the new data
                } 
                // If it's another successful request, it likely returns a single updated account.
                // We will just refresh the whole list to keep things simple and consistent.
                else {
                    refreshAccounts();
                }
            } catch (Exception e) {
                logToArea("Error parsing JSON response: " + e.getMessage());
            }
        }
    }

    private void logToArea(String message) {
        logArea.appendText(message + "\n\n");
    }

    private String formatJson(String jsonString) {
        try {
            Object jsonObject = objectMapper.readValue(jsonString, Object.class);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObject);
        } catch (Exception e) {
            return jsonString; // Return original string if it's not valid JSON
        }
    }
}