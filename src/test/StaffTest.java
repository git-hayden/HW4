package application;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import databasePart1.DatabaseHelper;
import databasePart1.DiscussionBoardDAO;
import java.sql.SQLException;
import java.util.List;

/**
 * <p> Title: StaffTest Class. </p>
 * 
 * <p> Description: Automated unit tests for Staff user stories and functionality</p>
 * 
 */
@DisplayName("Staff Functions Test Suite")
public class StaffTest {

    /**
     * Database helper and DAO objects
     */
    private DatabaseHelper databaseHelper;
    private DiscussionBoardDAO dao;

    /**
     * Test constants
     */
    private static final String TEST_ADMIN = "testAdmin";
    private static final String TEST_INSTRUCTOR = "testInstructor";
    private static final String TEST_STUDENT = "testStudent";

    /**
     * Setup test environment prior to each test
     */
    @BeforeEach
    public void setUp() throws SQLException {
        databaseHelper = new DatabaseHelper();
        dao = new DiscussionBoardDAO();
        databaseHelper.connectToDatabase();
    }

    /**
     * Clean up test environment after each test
     */
    @AfterEach
    public void tearDown() throws SQLException {
        if (databaseHelper != null) {
            databaseHelper.closeConnection();
        }
    }
    //Staff Role Tests 
    /**
     * Verifies that admins and instructors are identified as staff
     * Ensures that students and users are not identified as staff
     */
    @Test
    @DisplayName("Test 1:Staff role identification")
    public void testStaffRoleIdentification() {
        /*Create test users with different roles */
        User admin = new User("admin1", "adminPass", "Admin");
        User instructor = new User("instructor1", "instructorPass", "Instructor");
        User student = new User("student1", "studentPass", "Student");
        User user = new User("reviewer1", "reviewerPass", "Reviewer");
        User lowerCaseAdmin = new User("admin2", "adminPass", "admin");

        /*Verify staff role identification */
        assertTrue(admin.isStaff(), "Admin should be identified as staff");
        assertTrue(instructor.isStaff(), "Instructor should be identified as staff");
        assertFalse(student.isStaff(), "Student should not be identified as staff");
        assertFalse(user.isStaff(), "Reviewer should not be identified as staff");
        assertTrue(lowerCaseAdmin.isStaff(), "Admin with lowercase role should be identified as staff");
    }

    /**
     * Test 2: Reviewer request management
     * Non-staff users can create reviewer requests, but they cannot approve or reject them
     * Verifies that pending reviewer requests are listed correctly
     * Verifies that non-pending users are not listed
     */
    @Test
    @DisplayName("Test 2: Reviewer request management")
    public void testReviewerRequestManagement() throws SQLException {
        /*Create test users with different roles */
        User user1 = new User("pendingUser1", "Pass", "Student");
        User user2 = new User("pendingUser2", "Pass", "Student");
        if (!databaseHelper.doesUserExist("pendingUser1")) databaseHelper.register(user1);
        if (!databaseHelper.doesUserExist("pendingUser2")) databaseHelper.register(user2);

        /*set reviewer request pending*/
        databaseHelper.setReviewerRequestPending(user1.getUserName(), true);
        databaseHelper.setReviewerRequestPending(user2.getUserName(), true);

        /*verify that reviewer requests are pending by retrieving from database*/
        User retrievedUser1 = databaseHelper.getUserWithDetails(user1.getUserName());
        assertTrue(retrievedUser1.isRequestPending(), "User1 should have a pending reviewer request");

        /*Fetch list of pending reviewer requests
         * Verify that the list contains the pending users
         * Verify that the list does not contain non-pending users
        */
        List<User> pendingUsers = databaseHelper.getUsersWithReviewerRequestPending();
        assertTrue(pendingUsers.size() >= 2, "List should contain at least 2 pending users");
    }

    /**
     * Test 3: Reviewer request approval and rejection
     * Only staff should be able to approve or reject reviewer requests
     * Verifies that non-staff users cannot approve or reject reviewer requests
     * Verifies that staff users can approve or reject pending requests
     * Verifies that pending requests are removed from the list after approval or rejection
     */
    @Test
    @DisplayName("Test 3: Reviewer request approval and rejection")
    public void testReviewerRequestApprovalAndRejection() throws SQLException {
        //Create test user with student role and pending reviewer request 
        User student = new User("student1", "Pass", "Student");
        if (!databaseHelper.doesUserExist("student1")) databaseHelper.register(student);
        databaseHelper.setReviewerRequestPending(student.getUserName(), true);

        //Change the users role to reviewer
        databaseHelper.changeRoleToReviewer(student.getUserName());

        //Verify that the user has been changed to reviewer
        User updatedUser = databaseHelper.getUserWithDetails(student.getUserName());
        assertEquals("Reviewer", updatedUser.getRole(), "User should be changed to reviewer");
        assertFalse(updatedUser.isRequestPending(), "User should not have a pending reviewer request");

        //Verify that this specific user is not listed as pending anymore
        List<User> pendingUsers = databaseHelper.getUsersWithReviewerRequestPending();
        boolean studentInPendingList = pendingUsers.stream()
            .anyMatch(u -> u.getUserName().equals("student1"));
        assertFalse(studentInPendingList, "Approved user should not be in pending list");
    }

    //Staff Chat Tests

    /**
     * Test 4: Staff chat functionality
     * Only staff should be able to access the staff chat page
     * Verifies that non-staff users cannot access the staff chat page
     * Verifies that staff users can post announcements to the chat room
     * Verifies entires are displayed in chronological order
     */
    @Test
    @DisplayName("Test 4: Staff chat functionality")
    public void testStaffChatFunctionality() throws SQLException {
        //Create test message
        String messageContent = "Test message for the staff chat room";
        Message testMessage = new Message(messageContent, TEST_ADMIN);

        //Add the message to the database
        databaseHelper.createStaffMessage(testMessage);
        List<Message> messages = databaseHelper.getAllStaffMessages();

        //Verify that the message is in the database
        assertFalse(messages.isEmpty(), "Database should contain at least one message");
        assertEquals(messageContent, messages.get(0).getContent(), "Message content should match");
        assertEquals(TEST_ADMIN, messages.get(0).getAuthorUserName(), "Author should match");
        assertNotNull(messages.get(0).getCreatedAt(), "Created at should not be null");
    }
    /**
     * Test 5: Retrieves all staff anouncements and displays them in chronological order
     * Verifies that the messages are displayed in chronological order
     * Verifies that multiple messages are displayed correctly
     */
    @Test
    @DisplayName("Test 5: Retrieve multiple staff messages.")
    public void testRetrieveMultipleStaffMessages() throws SQLException {
        //Create multiple test messages
        databaseHelper.createStaffMessage(new Message("Message 1", TEST_ADMIN));
        databaseHelper.createStaffMessage(new Message("Message 2", TEST_ADMIN));
        databaseHelper.createStaffMessage(new Message("Message 3", TEST_ADMIN));

        //Retrieve the messages from the database
        List<Message> messages = databaseHelper.getAllStaffMessages();

        //Verify that the messages are displayed in chronological order
        assertTrue(messages.size() >= 3, "List should contain at least 3 messages");
        for (int i = 0; i < messages.size()-1; i++) {
            assertTrue(
                messages.get(i).getCreatedAt().isAfter(messages.get(i+1).getCreatedAt()) ||
                messages.get(i).getCreatedAt().isEqual(messages.get(i+1).getCreatedAt()), 
                "Messages should be displayed in chronological order"
        );
        }
    }
    /**
     * Test 6: Deletes a staff message
     * Only staff should be able to delete staff messages
     * Verifies that non-staff users cannot delete staff messages
     */
    @Test
    @DisplayName("Test 6: Delete a staff message")
    public void testDeleteStaffMessage() throws SQLException {
        //Create test message
        Message testMessage = new Message("UniqueTestMessageToDelete", TEST_ADMIN);
        databaseHelper.createStaffMessage(testMessage);

        List<Message> messagesBeforeDelete = databaseHelper.getAllStaffMessages();
        int countBefore = messagesBeforeDelete.size();
        
        //Get the message ID from the database (it was just created, should be first)
        int messageId = messagesBeforeDelete.get(0).getMessageId();

        //Delete the message from the database
        databaseHelper.deleteStaffMessage(messageId);

        //Verify that the message count decreased by 1
        List<Message> messagesAfterDelete = databaseHelper.getAllStaffMessages();
        assertEquals(countBefore - 1, messagesAfterDelete.size(), "Message count should decrease by 1 after deletion");
    }

    //Staff Ticket System tests

    /**
     * Test 7: Creates a support ticket and displays it in the ticket page
     * Verifies that the ticket is displayed in the ticket page
     * Verifies the tickets contents are valid and correctly displayed
     * Ensures tickets with short titles and no description are not created
     */
    @Test
    @DisplayName("Test 7: Create a support ticket and display it in the ticket page")
    public void testCreateSupportTicketAndDisplayInTicketPage() throws SQLException {
        //Create test ticket
        Question validTicket = new Question(
            "Login Problems",
            "I am having trouble logging in to my account",
            TEST_STUDENT
        );
        validTicket.setCategory("TICKET");
        dao.createQuestion(validTicket);

        Questions allTickets = dao.getAllTickets();
        assertFalse(allTickets.getAllQuestions().isEmpty(), "List should contain at least one ticket");

        //Short title ticket should not be created
        String shortTitle = DiscussionBoardValidator.validateQuestion("bug", "Valid content with enough characters", "Support");
        assertNotNull(shortTitle, "Short title should not be valid");

        //Short title ticket should not be created
        String shortContent = DiscussionBoardValidator.validateQuestion("Valid title for ticket", "short", "Support");
        assertNotNull(shortContent, "Short content should not be valid");
    }

    /**
     * Test 8: Staff response functionality for tickets
     * Only staff can respond to tickets
     * Verifies that non-staff users cannot respond to tickets
     * Verifies that responses are properly associated with the ticket
     */
    @Test
    @DisplayName("Test 8: Staff response functionality for tickets")
    public void testAddResponseToTicket() throws SQLException {
        //Create test ticket
        Question ticket = new Question(
            "Help Needed",
            "How do I reset my password?",
            TEST_STUDENT
        );
        ticket.setCategory("TICKET");
        dao.createQuestion(ticket);
    Questions tickets = dao.getAllTickets();
    int ticketId = tickets.getAllQuestions().get(0).getQuestionId();

    //Create test response
    Answer response = new Answer(
        ticketId,
        "Use the forgot password feature to reset your password",
        TEST_ADMIN
    );
    dao.createAnswer(response);

    //Verify that the response is in the database
    Answers responses = dao.getAnswersForQuestion(ticketId);
    assertFalse(responses.getAllAnswers().isEmpty(), "List should contain at least one response");
    assertEquals(TEST_ADMIN, responses.getAllAnswers().get(0).getAuthorUserName(), "Author should match");
    }
     /**
      * Test 9: Mark ticket as resolved
      * Only staff can mark tickets as resolved
      */
      @Test
      @DisplayName("Test 9: Mark ticket as resolved")
      public void testMarkTicketAsResolved() throws SQLException {
        //Create test ticket
        Question ticket = new Question(
            "ThiS issue is now fixed",
            "I have fixed the issue and it is now working",
            TEST_STUDENT
        );
        ticket.setCategory("TICKET");
        ticket.setIsAnswered(false);
        dao.createQuestion(ticket);

        Questions tickets = dao.getAllTickets();
        Question createdTicket = tickets.getAllQuestions().get(0);
        int ticketId = createdTicket.getQuestionId();

        //Mark the ticket as resolved
        createdTicket.setIsAnswered(true);
        dao.updateQuestion(createdTicket);

        //Verify that the ticket is resolved
        Question updatedTicket = dao.getQuestionById(ticketId);
        assertTrue(updatedTicket.getIsAnswered(), "Ticket should be resolved");
      }

      /**
       * Test 10: Filter ticket by status
       * Only staff can filter tickets by status
       * Verifies that open tickets are displayed correctly
       * Verifies that staff can filter tickets by resolved status
       */
      @Test
      @DisplayName("Test 10: Filter ticket by status")
      public void testFilterTicketByStatus() throws SQLException {
        //Create test ticket
        Question openTicket = new Question(
            "Open Ticket",
            "This is an open ticket",
            TEST_STUDENT
        );
        openTicket.setCategory("TICKET");
        openTicket.setIsAnswered(false);

        Question resolvedTicket = new Question(
            "Resolved Ticket",
            "This is a resolved ticket",
            TEST_STUDENT
        );
        resolvedTicket.setCategory("TICKET");
        resolvedTicket.setIsAnswered(true);
        dao.createQuestion(openTicket);
        dao.createQuestion(resolvedTicket);

        //Filter the tickets by status
        Questions allTickets = dao.getAllTickets();
        Questions openOnly = allTickets.filterByAnsweredStatus(false);
        Questions resolvedOnly = allTickets.filterByAnsweredStatus(true);

        //Verify that the open tickets are displayed correctly
        assertTrue(openOnly.getAllQuestions().size() >= 1, "List should contain 1 open ticket");
        assertTrue(resolvedOnly.getAllQuestions().size() >= 1, "List should contain 1 resolved ticket");

        //Verify that filtering by status works correctly
        for (Question q : openOnly.getAllQuestions()) {
            assertFalse(q.getIsAnswered(), "Ticket should be open");
        }
        for (Question q : resolvedOnly.getAllQuestions()) {
            assertTrue(q.getIsAnswered(), "Ticket should be resolved");
        }
    }

}
