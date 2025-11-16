package application;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;  
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import databasePart1.DatabaseHelper;
import databasePart1.DiscussionBoardDAO; 
import java.sql.SQLException;

/**
 * This page displays a simple welcome message for the user.
 */

public class UserHomePage {
    private Stage stage;
    private String userName;
    private User currentUser;
    private DatabaseHelper databaseHelper;
    
    //constructor
    public UserHomePage(Stage stage, String userName, User currentUser, DatabaseHelper databaseHelper) {
        this.stage = stage;
        this.userName = userName;
        this.currentUser = currentUser;
        this.databaseHelper = databaseHelper;
    }
    
    //create the scene
    public Scene createScene() {
        VBox layout = new VBox(20);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));
        
        //label to display Hello user
        Label userLabel = new Label("Hello, User " + userName + "!");
        userLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        
        //discussion board button
        Button discussionBoardBtn = new Button("Discussion Board");
        discussionBoardBtn.setPrefWidth(200);
        discussionBoardBtn.setOnAction(e -> {
            DisussionBoardPage dbPage = new DisussionBoardPage(stage, userName, "User", databaseHelper);
            stage.setScene(dbPage.createScene());
        });

        //ticket page button
        Button submitTicketBtn = new Button("Submit Ticket");
        submitTicketBtn.setPrefWidth(200);
        submitTicketBtn.setOnAction(e -> submitTicket());

        layout.getChildren().addAll(userLabel, discussionBoardBtn, submitTicketBtn);
        
        //reviewer request button (only shown to users who are not reviewers)
        if ("User".equalsIgnoreCase(currentUser.getRole())) {
            if(currentUser.isRequestPending()) {
                Label pendingLabel = new Label("⏳ Reviewer Request Pending");
                pendingLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: orange;");
                layout.getChildren().add(pendingLabel);
            } else {
                Button requestBtn = new Button("Request Reviewer Permission");
                requestBtn.setPrefWidth(200);
                requestBtn.setOnAction(e -> {
                    try {
                        currentUser.setReviewerRequestPending(true);
                        databaseHelper.setReviewerRequestPending(currentUser.getUserName(), true);

                        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                            "Request submitted! An instructor will review your work.");
                        alert.showAndWait();

                        stage.setScene(createScene());
                    } catch (SQLException ex) {
                        Alert alert = new Alert(Alert.AlertType.ERROR,
                            "Failed to submit request. Please try again.");
                        alert.showAndWait();
                    }
                });
                layout.getChildren().add(requestBtn);
            }
        } else if ("Reviewer".equalsIgnoreCase(currentUser.getRole())) {
            Label reviewerLabel = new Label("✓ You are a Reviewer");
            reviewerLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: green;");
            layout.getChildren().add(reviewerLabel);
        }
        
        return new Scene(layout, 800, 400);
    }

    /**
     * Opens a dialog for users to submit a support ticket.
     * Users can submit tickets to report issues or make suggestions.
     */
    private void submitTicket() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Submit Ticket");
        dialog.setHeaderText("Report an issue or request assistance");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        TextField titleField = new TextField();
        titleField.setPromptText("Enter the title of the ticket (Be descriptive.)");

        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Enter the description of the ticket");
        descriptionField.setPrefRowCount(5);
        descriptionField.setWrapText(true);

        grid.add(new Label("Title:"), 0, 0);
        grid.add(titleField, 1, 0);
        grid.add(new Label("Description:"), 0, 1);
        grid.add(descriptionField, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                String title = titleField.getText();
                String description = descriptionField.getText();
                if (title.trim().isEmpty() || description.trim().isEmpty()) {
                    Alert alert = new Alert(Alert.AlertType.ERROR, "Title and description are required");
                    alert.showAndWait();
                    return;
                }
                try {
                    DiscussionBoardDAO dao = new DiscussionBoardDAO();
                    Question ticket = new Question(title.trim(), description.trim(), userName);
                    dao.createTicket(ticket);

                    Alert alert = new Alert(Alert.AlertType.INFORMATION, 
                        "Ticket submitted successfully, staff will review it shortly.");
                    alert.showAndWait();
                } catch (SQLException ex) {
                    Alert alert = new Alert(Alert.AlertType.ERROR, 
                        "Failed to submit ticket: " + ex.getMessage());
                    alert.showAndWait();
                }
            }
        });
    }

    public void show(Stage primaryStage) {
        // Set the scene to primary stage
        primaryStage.setScene(createScene());
        primaryStage.setTitle("User Page");
    }
}