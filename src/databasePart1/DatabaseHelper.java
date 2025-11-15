package databasePart1;
import java.sql.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.List;
import application.User;
import java.util.ArrayList; 
import application.Message;


/**
 * The DatabaseHelper class is responsible for managing the connection to the database,
 * performing operations such as user registration, login validation, and handling invitation codes.
 */
public class DatabaseHelper {

	// JDBC driver name and database URL 
	static final String JDBC_DRIVER = "org.h2.Driver";   
	static final String DB_URL = "jdbc:h2:~/FoundationDatabase";  

	//  Database credentials 
	static final String USER = "sa"; 
	static final String PASS = ""; 

	private Connection connection = null;
	private Statement statement = null; 
	//	PreparedStatement pstmt

	public void connectToDatabase() throws SQLException {
		try {
			Class.forName(JDBC_DRIVER); // Load the JDBC driver
			System.out.println("Connecting to database...");
			connection = DriverManager.getConnection(DB_URL, USER, PASS);
			statement = connection.createStatement(); 
			// You can use this command to clear the database and restart from fresh.
			//statement.execute("DROP ALL OBJECTS");

		createTables();  // create tables if they don't exist
		migrateDatabase();  // add missing columns to existing tables
	} catch (ClassNotFoundException e) {
		System.err.println("JDBC Driver not found: " + e.getMessage());
	}
}

	private void createTables() throws SQLException {
		String userTable = "CREATE TABLE IF NOT EXISTS cse360users ("
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				+ "userName VARCHAR(255) UNIQUE, "
				+ "password VARCHAR(255), "
				+ "role VARCHAR(20), "
				+ "reviewerRequestPending BOOLEAN DEFAULT FALSE)";
		statement.execute(userTable);
		
		// Create the invitation codes table
	    String invitationCodesTable = "CREATE TABLE IF NOT EXISTS InvitationCodes ("
	            + "code VARCHAR(10) PRIMARY KEY, "
	            + "isUsed BOOLEAN DEFAULT FALSE)";
	    statement.execute(invitationCodesTable);


		// Create the staff messages table
		createStaffMessagesTable();
	}

	// migration
	private void migrateDatabase() throws SQLException {
		try {
			// add reviewer request pending column if it doesn't exist
			statement.execute("ALTER TABLE cse360users ADD COLUMN IF NOT EXISTS reviewerRequestPending BOOLEAN DEFAULT FALSE");
			System.out.println("Database migration: reviewerRequestPending column added/verified");
		} catch (SQLException e) {
			// column might already exist
			System.out.println("Database migration: reviewerRequestPending column already exists");
		}
	}


	// Check if the database is empty
	public boolean isDatabaseEmpty() throws SQLException {
		String query = "SELECT COUNT(*) AS count FROM cse360users";
		ResultSet resultSet = statement.executeQuery(query);
		if (resultSet.next()) {
			return resultSet.getInt("count") == 0;
		}
		return true;
	}

	// Registers a new user in the database.
	public void register(User user) throws SQLException {
		String insertUser = "INSERT INTO cse360users (userName, password, role) VALUES (?, ?, ?)";
		try (PreparedStatement pstmt = connection.prepareStatement(insertUser)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			pstmt.setString(3, user.getRole());
			pstmt.executeUpdate();
		}
	}

	// Validates a user's login credentials.
	public boolean login(User user) throws SQLException {
		String query = "SELECT * FROM cse360users WHERE userName = ? AND password = ? AND role = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			pstmt.setString(3, user.getRole());
			try (ResultSet rs = pstmt.executeQuery()) {
				return rs.next();
			}
		}
	}
	
	// Checks if a user already exists in the database based on their userName.
	public boolean doesUserExist(String userName) {
	    String query = "SELECT COUNT(*) FROM cse360users WHERE userName = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        
	        pstmt.setString(1, userName);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            // If the count is greater than 0, the user exists
	            return rs.getInt(1) > 0;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return false; // If an error occurs, assume user doesn't exist
	}
	
	// Retrieves the role of a user from the database using their UserName.
	public String getUserRole(String userName) {
	    String query = "SELECT role FROM cse360users WHERE userName = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, userName);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("role"); // Return the role if user exists
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return null; // If no user exists or an error occurs
	}
	
	//get user with details
	public User getUserWithDetails(String userName) throws SQLException {
		String query = "Select * from cse360users where userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, userName);
			ResultSet rs = pstmt.executeQuery();
			if (rs.next()) {
				User user = new User(
					rs.getString("userName"),
					rs.getString("password"),
					rs.getString("role")
				);
				user.setReviewerRequestPending(rs.getBoolean("reviewerRequestPending"));
				return user;
			}
		}
		return null;
	}
	
	// Generates a new invitation code and inserts it into the database.
	public String generateInvitationCode() {
	    String code = UUID.randomUUID().toString().substring(0, 4); // Generate a random 4-character code
	    String query = "INSERT INTO InvitationCodes (code) VALUES (?)";

	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        pstmt.executeUpdate();
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }

	    return code;
	}
	
	// Validates an invitation code to check if it is unused.
	public boolean validateInvitationCode(String code) {
	    String query = "SELECT * FROM InvitationCodes WHERE code = ? AND isUsed = FALSE";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	            // Mark the code as used
	            markInvitationCodeAsUsed(code);
	            return true;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return false;
	}
	
	// Marks the invitation code as used in the database.
	private void markInvitationCodeAsUsed(String code) {
	    String query = "UPDATE InvitationCodes SET isUsed = TRUE WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        pstmt.executeUpdate();
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}

	// Closes the database connection and statement.
	public void closeConnection() {
		try{ 
			if(statement!=null) statement.close(); 
		} catch(SQLException se2) { 
			se2.printStackTrace();
		} 
		try { 
			if(connection!=null) connection.close(); 
		} catch(SQLException se){ 
			se.printStackTrace(); 
		} 
	}

	//set request pending for a user
	public void setReviewerRequestPending(String userName, boolean isPending) throws SQLException {
		String query = "UPDATE cse360users SET reviewerRequestPending = ? WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setBoolean(1, isPending);
			pstmt.setString(2, userName);
			pstmt.executeUpdate();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		}

		//change role to reviewer
	public void changeRoleToReviewer(String userName) throws SQLException {
		String query = "UPDATE cse360users SET role = 'Reviewer', reviewerRequestPending = FALSE WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, userName);
			pstmt.executeUpdate();
		} 
	}

	//get all users with reviewer request pending
	public List<User> getUsersWithReviewerRequestPending() throws SQLException {
		java.util.List<User> users = new java.util.ArrayList<>();
		String query = "SELECT userName, password, role, reviewerRequestPending FROM cse360users WHERE reviewerRequestPending = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();

			while (rs.next()) {
				User user = new User(
					rs.getString("userName"),
					rs.getString("password"),
					rs.getString("role")
				);
				user.setReviewerRequestPending(rs.getBoolean("reviewerRequestPending"));
				users.add(user);
			}}
			return users;
		}

		/*Creates staff chat table if it doesn't exist
		* Staff messages are announcments about important information only visible to staff members
		*/
		private void createStaffMessagesTable() throws SQLException {
			String staffMessagesTable = "CREATE TABLE IF NOT EXISTS staffMessages ("
				+ "messageId INT AUTO_INCREMENT PRIMARY KEY,"
				+ "content TEXT NOT NULL,"
				+ "authorUserName VARCHAR(255) NOT NULL,"
				+ "createdAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
				+ "updatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
			statement.execute(staffMessagesTable);
		}

		/*Creates a new staff message in the database
		 * @param message the message to be created
		 * @throws SQLException if there is an error creating the message
		 */
		public void createStaffMessage(Message message) throws SQLException {
			String query = "INSERT INTO staffMessages (content, authorUserName, createdAt, updatedAt) VALUES (?, ?, ?, ?)";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, message.getContent());
				pstmt.setString(2, message.getAuthorUserName());
				pstmt.setTimestamp(3, Timestamp.valueOf(message.getCreatedAt()));
				pstmt.setTimestamp(4, Timestamp.valueOf(message.getUpdatedAt()));
				pstmt.executeUpdate();
			}
		}
		/*Gets all staff messages from the database
		 * @return a list of all staff messages
		 * @throws SQLException if there is an error getting the messages
		 */
		public List<Message> getAllStaffMessages() throws SQLException {
			List<Message> messages = new ArrayList<>();
			String query = "SELECT * FROM staffMessages ORDER BY createdAt DESC";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				ResultSet rs = pstmt.executeQuery();
				while (rs.next()) {
					Message message = new Message(
						rs.getInt("messageId"),
						rs.getString("content"),
						rs.getString("authorUserName"),
						rs.getTimestamp("createdAt").toLocalDateTime(),
						rs.getTimestamp("updatedAt").toLocalDateTime()
					);
					messages.add(message);
				}
			}
			return messages;
		}
		/*Deletes a staff message from the database
		 * @param messageId the id of the message to be deleted
		 * @throws SQLException if there is an error deleting the message
		 */
		public void deleteStaffMessage(int messageId) throws SQLException {
			String deleteQuery = "DELETE FROM staffMessages WHERE messageId = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(deleteQuery)) {
				pstmt.setInt(1, messageId);
				pstmt.executeUpdate();
			}
		}

}
