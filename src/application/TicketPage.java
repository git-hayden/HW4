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
import databasePart1.DiscussionBoardDAO;
import java.sql.SQLException;
import application.Question;

/**
 * TicketPage is where users can create support tickets for staff to review and respond to
 * Allows users to report bugs or potential issues with the staff team who can address them.
 * <p><b>Features:</b></p>
 * <ul>
 *   <li>Create new tickets for support issues</li>
 *   <li>View all tickets in chronological order</li>
 *   <li>View tickets created by the current user</li>
 *   <li>Simple, clean interface for quick communication</li>
 * </ul>
 */
public class TicketPage {
    private Stage stage;
    private String currentUserName;
    private DiscussionBoardDAO dao;
    private databasePart1.DatabaseHelper databaseHelper;
    private String currentUserRole;

    //UI components
    private ListView<Question> ticketListView;
    private TextArea ticketDetailArea;
    private ListView<Answer> responseListView;
    private Question selectedTicket;
    private ComboBox<String> statusFilter;

    /**
     * Constructor for the ticket page
     */
    public TicketPage(Stage stage, String currentUserName, String currentUserRole, databasePart1.DatabaseHelper databaseHelper) {
        this.stage = stage;
        this.currentUserName = currentUserName;
        this.databaseHelper = databaseHelper;
        this.currentUserRole = currentUserRole;
        try {
            this.dao = new DiscussionBoardDAO();
        } catch (SQLException e) {
            showError("Failed to connect to the database");
        }
    }


    /**Creates scene for ticket management page*/
    public Scene createScene() {
        BorderPane mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(10));
        mainLayout.setTop(createTopSection());
        mainLayout.setLeft(createTicketListSection());
        mainLayout.setCenter(createTicketDetailSection());
        mainLayout.setRight(createActionSection());
        return new Scene(mainLayout, 1200, 800);
    }

    /**Top section with title and filter controls */
    private VBox createTopSection() {
        VBox topBox = new VBox(10);
        topBox.setPadding(new Insets(10));
        Label titleLabel = new Label("Support Tickets");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label subtitleLabel = new Label("View and manage your support tickets");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: gray;");

        //Filter controls
        HBox filterBox = new HBox(10);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        Label filterLabel = new Label("Filter:");
        statusFilter = new ComboBox<>();
        statusFilter.setItems(FXCollections.observableArrayList("All", "Open", "Resolved"));
        statusFilter.setValue("Open");
        statusFilter.setOnAction(e -> applyFilter());
        filterBox.getChildren().addAll(filterLabel, statusFilter);
        topBox.getChildren().addAll(titleLabel, subtitleLabel, filterBox);
        return topBox;
    }

    /**
     * Left section with ticket list
     */
    private VBox createTicketListSection() {
        VBox ticketBox = new VBox(10);
        ticketBox.setPadding(new Insets(10));
        ticketBox.setPrefWidth(350);

        Label ticketLabel = new Label("Tickets");
        ticketLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        ticketListView = new ListView<>();
        ticketListView.setPrefHeight(550);

        //cell factory for ticket list
        ticketListView.setCellFactory(lv -> new ListCell<Question>() {
            @Override
            protected void updateItem(Question ticket, boolean empty) {
                super.updateItem(ticket, empty);
                if (empty || ticket == null) {
                    setText(null);
                } else {
                    String status = ticket.getIsAnswered() ? "[✓]" : "[?]";
                    setText(status + " " + ticket.getTitle() + " (" + ticket.getAuthorUserName() + ")");
                }
            }
        });

        //selection listener
        ticketListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> displayTicketDetail(newVal));
        loadTickets();
        ticketBox.getChildren().addAll(ticketLabel, ticketListView);
        return ticketBox;
    }

    /**
     * Center section with ticket detail
     */
    private VBox createTicketDetailSection() {
        VBox detailBox = new VBox(10);
        detailBox.setPadding(new Insets(10));
        Label detailLabel = new Label("Ticket Info");
        detailLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        
        ticketDetailArea = new TextArea();
        ticketDetailArea.setEditable(false);
        ticketDetailArea.setPrefHeight(250);
        ticketDetailArea.setWrapText(true);
        ticketDetailArea.setPromptText("Select a ticket to view details");

        //response list
        Label responseLabel = new Label("Responses");
        responseLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        responseListView = new ListView<>();
        responseListView.setPrefHeight(350);

        //cell factory for response list
        responseListView.setCellFactory(lv -> new ListCell<Answer>() {
            @Override
            protected void updateItem(Answer answer, boolean empty) {
                super.updateItem(answer, empty);
                if (empty || answer == null) {
                    setText(null);
                } else {
                    setText(answer.getContent() + " - " + answer.getAuthorUserName() + " (" + answer.getCreatedAt().toLocalDate() + ")");
                }
            }
        });
        detailBox.getChildren().addAll(detailLabel, ticketDetailArea, responseLabel, responseListView);
        return detailBox;
    }

    /**
     * Right section with action buttons 
     * Allows navigation and management of tickets
     */
    private VBox createActionSection() {
        VBox actionBox = new VBox(10);
        actionBox.setPadding(new Insets(10));
        actionBox.setAlignment(Pos.TOP_CENTER);
        actionBox.setPrefWidth(200);

        //Add response button
        Button respondBtn = new Button("Respond");
        respondBtn.setPrefWidth(180);
        respondBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        respondBtn.setOnAction(e -> addResponse());

        //Mark resolved button
        Button markResolvedBtn = new Button("Mark Resolved");
        markResolvedBtn.setPrefWidth(180);
        markResolvedBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        markResolvedBtn.setOnAction(e -> markResolved());

        //Delete ticket button
        Button deleteTicketBtn = new Button("Delete Ticket");
        deleteTicketBtn.setPrefWidth(180);
        deleteTicketBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        deleteTicketBtn.setOnAction(e -> deleteTicket());

        //Refresh button
        Button refreshBtn = new Button("Refresh");
        refreshBtn.setPrefWidth(180);
        refreshBtn.setOnAction(e -> refreshTickets());

        //Back button
        Button backBtn = new Button("Back");
        backBtn.setPrefWidth(180);
        backBtn.setOnAction(e -> goBack());

        actionBox.getChildren().addAll(
            respondBtn,
            new Separator(),
            markResolvedBtn,
            new Separator(),
            deleteTicketBtn,
            new Separator(),
            refreshBtn,
            backBtn
        );
        return actionBox;
    }

    /**
     * Method to load all tickets and display them in the list view
     * Filters tickets based on the selected status
     * Does not display all questions, only tickets
     */
    private void loadTickets() {
        try {
            Questions allTickets = dao.getAllTickets();
            ObservableList<Question> ticketList = FXCollections.observableArrayList(allTickets.getAllQuestions());
            ticketListView.setItems(ticketList);
        } catch (SQLException e) {
            showError("Failed to load tickets: " + e.getMessage());
        }
    }
    /**
     * Helper method to display the details of the selected ticket 
     * Shows all additional information about the ticket
     */
    private void displayTicketDetail(Question ticket) {
        selectedTicket = ticket;
        if (ticket == null) {
            ticketDetailArea.clear();
            responseListView.setItems(FXCollections.observableArrayList());
            return;
        }
        String details = 
        "Ticket #" + ticket.getQuestionId() + "\n" +
        "Title: " + ticket.getTitle() + "\n" +
        "From: " + ticket.getAuthorUserName() + "\n" +
        "Status: " + (ticket.getIsAnswered() ? "Resolved" : "Open") + "\n" +
        "Created: " + ticket.getCreatedAt().toLocalDate() + "\n" +
        "Description:\n" + "─────────────────────────────\n" + ticket.getContent();

        ticketDetailArea.setText(details);

        //load responses
        try {
            Answers answers = dao.getAnswersForQuestion(ticket.getQuestionId());
            ObservableList<Answer> answerList = FXCollections.observableArrayList(answers.getAllAnswers());
            responseListView.setItems(answerList);
        } catch (SQLException e) {
            showError("Failed to load responses: " + e.getMessage());
        }
    }
    /**
     * Add new staff response to the selected ticket
     */
    private void addResponse() {
        if (selectedTicket == null) {
            showError("Please select a ticket to add a response");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Add Response");
        dialog.setHeaderText("Add a response to: " + selectedTicket.getTitle());
        dialog.setContentText("Response:");
        dialog.showAndWait().ifPresent(response -> {
            if (response.trim().isEmpty()) {
                showError("Response cannot be empty");
                return;
            }

            Answer newAnswer = new Answer(selectedTicket.getQuestionId(), response.trim(), currentUserName);
            try {
                dao.createAnswer(newAnswer);
                showInfo("Response added successfully!");
                displayTicketDetail(selectedTicket);
            } catch (SQLException e) {
                showError("Failed to add response: " + e.getMessage());
            }
        });
    }
    /**
     * Mark the selected ticket as resolved
     */
    private void markResolved() {
        if (selectedTicket == null) {
            showError("You must first select a ticket to mark as resolved");
            return;
        }
        try {
            selectedTicket.setIsAnswered(true);
            dao.updateQuestion(selectedTicket);
            showInfo("Ticket marked as resolved!");
            refreshTickets();
        } catch (SQLException e) {
            showError("Failed to mark ticket as resolved: " + e.getMessage());
        }
    }
    /**
     * Delete ticket from ticket list
     */
    private void deleteTicket() {
        if (selectedTicket == null) {
            showError("Please select a ticket to delete");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Ticket");
        confirm.setHeaderText("Are you sure you want to delete this ticket?");
        confirm.setContentText("This action cannot be undone.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    dao.deleteQuestion(selectedTicket.getQuestionId());
                    showInfo("Ticket deleted successfully!");
                    selectedTicket = null;
                    refreshTickets();
                } catch (SQLException e) {
                    showError("Failed to delete ticket: " + e.getMessage());
                }
            }
        });
            }

            /*apply filter and update ticket list */
            private void applyFilter() {
                try {
                    Questions allTickets = dao.getAllTickets();
                    Questions filtered;

                    String filter = statusFilter.getValue();
                    switch (filter) {
                        case "Open":
                            filtered = allTickets.filterByAnsweredStatus(false);
                            break;
                        case "Resolved":
                            filtered = allTickets.filterByAnsweredStatus(true);
                            break;
                        case "All":
                            filtered = allTickets;
                            break;
                        default:
                            filtered = allTickets;
                            break;
                    }
                    ObservableList<Question> ticketList = FXCollections.observableArrayList(filtered.getAllQuestions());
                    ticketListView.setItems(ticketList);
                } catch (SQLException e) {
                    showError("Failed to apply filter: " + e.getMessage());
                }
            }

        /*Refresh the ticket list */
        private void refreshTickets() {
            applyFilter();
            if (selectedTicket != null) {
                try {
                    Question refreshed = dao.getQuestionById(selectedTicket.getQuestionId());
                    displayTicketDetail(refreshed);
                } catch (SQLException e) {
                    displayTicketDetail(null);
                }
            }
        }
        /*Navigates to the home page for the current user */
        private void goBack() {
            if (currentUserRole.equals("Admin") || currentUserRole.equals("Instructor")) {
                AdminHomePage adminHomePage = new AdminHomePage(stage, currentUserName, databaseHelper);
                stage.setScene(adminHomePage.createScene());
            } else {
                showError("You do not have permission to access this page");
            }
        }

        /*info and error messages */
        private void showError(String message) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setContentText(message);
            alert.showAndWait();
        }
        private void showInfo(String message) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Information");
            alert.setContentText(message);
            alert.showAndWait();
        }

}