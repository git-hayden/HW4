package application;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import databasePart1.DatabaseHelper;
import java.sql.SQLException;
import java.util.List;

/**
 * StaffChatPage is where staff can post important information to all other staff members
 * <p><b>Features:</b></p>
 * <ul>
 *   <li>View all staff messages in chronological order</li>
 *   <li>Post new messages/announcements</li>
 *   <li>Delete own messages or any message (staff permission)</li>
 *   <li>Simple, clean interface for quick communication</li>
 * </ul>
 * 
 */
public class StaffChatPage {
    private Stage stage;
    private String currentUserName;
    private String currentUserRole;
    private DatabaseHelper databaseHelper;

    // UI components
    private ListView<Message> messageListView;
    private TextArea messageContentArea;
    private Message selectedMessage;

    /**
     * Constructor for StaffChatPage.
     * Ensures the current user is a admin or instructor before creating the page
     * 
     * @param stage the primary stage for scene switching
     * @param currentUserName the username of the current logged-in admin or instructor
     * @param currentUserRole the role of the current user (admin or instructor)
     * @param databaseHelper the database helper for accessing staff messages
     * @throws IllegalArgumentException if the current user is not an admin or instructor
     */
    public StaffChatPage(Stage stage, String currentUserName, String currentUserRole, 
                         DatabaseHelper databaseHelper) {
        // validate staff permissions
        if (!currentUserRole.equals("Admin") && !currentUserRole.equals("Instructor")) {
            throw new IllegalArgumentException("Access denied: Staff chat is only accessible to Admin and Instructor roles");
        }
        
        this.stage = stage;
        this.currentUserName = currentUserName;
        this.currentUserRole = currentUserRole;
        this.databaseHelper = databaseHelper;
    }

    /**
     * Creates the scene for the staff chat page
     * Layout consists of:
     * - Top: Title and refresh button
     * - Left: List of all messages
     * - Center: Selected message details
     * - Right: Action buttons (post, delete, back)
     */
    public Scene createScene() {
        BorderPane mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(10));

        // top section
        mainLayout.setTop(createTopSection());
        
        // left: message list
        mainLayout.setLeft(createMessageListSection());
        
        // center: message detail
        mainLayout.setCenter(createDetailSection());
        
        // right: action buttons
        mainLayout.setRight(createActionSection());

        return new Scene(mainLayout, 1200, 700);
    }

    /**
     * Header section with title
     */
    private VBox createTopSection() {
        VBox topBox = new VBox(10);
        topBox.setPadding(new Insets(10));
        
        Label titleLabel = new Label("Staff Chat Room");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        
        Label subtitleLabel = new Label("Post announcements and important information for staff");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: gray;");
        
        topBox.getChildren().addAll(titleLabel, subtitleLabel);
        return topBox;
    }

    /**
     * Creates the left section displaying the list of all staff messages
     * Messages are shown with timestamp and author information.
     */
    private VBox createMessageListSection() {
        VBox messagesBox = new VBox(10);
        messagesBox.setPadding(new Insets(10));
        messagesBox.setPrefWidth(350);

        Label messageLabel = new Label("Messages");
        messageLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        messageListView = new ListView<>();
        messageListView.setPrefHeight(550);

        // custom cell factory to display message preview
        messageListView.setCellFactory(lv -> new ListCell<Message>() {
            @Override
            protected void updateItem(Message message, boolean empty) {
                super.updateItem(message, empty);
                if (empty || message == null) {
                    setText(null);
                } else {
                    String preview = message.getContent();
                    if (preview.length() > 50) {
                        preview = preview.substring(0, 50) + "...";
                    }
                    setText("[" + message.getCreatedAt().toLocalDate() + "] " + 
                            message.getAuthorUserName() + ": " + preview);
                }
            }
        });

        // selection listener
        messageListView.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> displayMessageDetail(newVal));

        loadMessages();
        messagesBox.getChildren().addAll(messageLabel, messageListView);
        return messagesBox;
    }

    /**
     * Center section for message details
     */
    private VBox createDetailSection() {
        VBox detailBox = new VBox(10);
        detailBox.setPadding(new Insets(10));

        Label detailLabel = new Label("Message Details");
        detailLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        messageContentArea = new TextArea();
        messageContentArea.setEditable(false);
        messageContentArea.setPrefHeight(550);
        messageContentArea.setWrapText(true);
        messageContentArea.setPromptText("Select a message to view details");

        detailBox.getChildren().addAll(detailLabel, messageContentArea);
        return detailBox;
    }

    /**
     * Creates the right section with action buttons
     * Includes: Post Message, Delete Message, Refresh, and Back buttons.
     * Allows staff to navigate and manage messages
     */
    private VBox createActionSection() {
        VBox actionBox = new VBox(10);
        actionBox.setPadding(new Insets(10));
        actionBox.setAlignment(Pos.TOP_CENTER);
        actionBox.setPrefWidth(200);

        Button postMessageBtn = new Button("Post Message");
        postMessageBtn.setPrefWidth(180);
        postMessageBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        postMessageBtn.setOnAction(e -> postMessage());

        Button deleteMessageBtn = new Button("Delete Message");
        deleteMessageBtn.setPrefWidth(180);
        deleteMessageBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        deleteMessageBtn.setOnAction(e -> deleteMessage());

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setPrefWidth(180);
        refreshBtn.setOnAction(e -> refreshMessages());

        Button backBtn = new Button("Back to Home");
        backBtn.setPrefWidth(180);
        backBtn.setOnAction(e -> goBack());

        actionBox.getChildren().addAll(
            postMessageBtn,
            new Separator(),
            deleteMessageBtn,
            new Separator(),
            refreshBtn,
            backBtn
        );
        return actionBox;
    }

    /**
    * Opens a dialog for posting a new staff message
     * Validates the message content before saving to the database
     */
    private void postMessage() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Post Staff Message");
        dialog.setHeaderText("Post a message for all staff members");
        dialog.setContentText("Message:");
        
        // Make the text input area larger
        DialogPane dialogPane = dialog.getDialogPane();
        TextField textField = (TextField) dialogPane.lookup(".text-field");
        if (textField != null) {
            textField.setPrefColumnCount(40);
        }

        dialog.showAndWait().ifPresent(content -> {
            if (content.trim().isEmpty()) {
                showError("Message cannot be empty");
                return;
            }
            
            Message newMessage = new Message(content.trim(), currentUserName);
            try {
                databaseHelper.createStaffMessage(newMessage);
                showInfo("Message posted successfully!");
                refreshMessages();
            } catch (SQLException e) {
                showError("Failed to post message: " + e.getMessage());
            }
        });
    }

    /**
     * Deletes the currently selected message.
     * Staff members can delete any message in the chat room
     * Shows a confirmation dialog before deletion.
     * Staff members can delete any message due to admin privileges but it is expected to be used properly since it is only for staff members.
     */
    private void deleteMessage() {
        if (selectedMessage == null) {
            showError("Please select a message to delete");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Message");
        confirm.setHeaderText("Are you sure you want to delete this message?");
        confirm.setContentText("This action cannot be undone.");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    databaseHelper.deleteStaffMessage(selectedMessage.getMessageId());
                    showInfo("Message deleted successfully");
                    selectedMessage = null;
                    refreshMessages();
                } catch (SQLException e) {
                    showError("Failed to delete message: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Loads all staff messages from the db
     */
    private void loadMessages() {
        try {
            List<Message> messages = databaseHelper.getAllStaffMessages();
            ObservableList<Message> messageList = FXCollections.observableArrayList(messages);
            messageListView.setItems(messageList);
        } catch (SQLException e) {
            showError("Failed to load messages: " + e.getMessage());
        }
    }

    /**
     * Displays the full details of the selected message in the content area.
     * 
     * @param message the Message to display, or null to clear the display
     */
    private void displayMessageDetail(Message message) {
        selectedMessage = message;
        if (message == null) {
            messageContentArea.clear();
            return;
        }

        String details = "From: " + message.getAuthorUserName() + "\n" +
                        "Posted: " + message.getCreatedAt() + "\n" +
                        (message.getUpdatedAt().isAfter(message.getCreatedAt()) ? 
                         "Edited: " + message.getUpdatedAt() + "\n" : "") +
                        "\n" +
                        "─────────────────────────────\n\n" +
                        message.getContent();
        
        messageContentArea.setText(details);
    }

    /**
     * Refreshes the message list
     */
    private void refreshMessages() {
        loadMessages();
        if (selectedMessage != null) {
            // Try to re-select the same message after refresh
            displayMessageDetail(null);
        }
    }

    /**
     * Navigates back to the Admin home page.
     */
    private void goBack() {
        AdminHomePage adminHomePage = new AdminHomePage(stage, currentUserName, databaseHelper);
        stage.setScene(adminHomePage.createScene());
    }

    /**
     * Displays an error alert dialog.
     * 
     * @param message the error message to display
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Info alert dialog
     * 
     * @param message the information message to display
     */
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setContentText(message);
        alert.showAndWait();
    }
}