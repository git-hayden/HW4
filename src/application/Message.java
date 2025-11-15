package application;

import java.time.LocalDateTime;

/**
 * The Message class represents a staff chat message in the system.
 * Staff messages are announcements or important information posted by staff members
 * (Admin/Instructor) that are visible to all other staff members.
 */
public class Message {
    private int messageId;
    private String content;
    private String authorUserName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Constructor for creating a new staff message.
     * Automatically sets the creation and update timestamps to the current time.
     * 
     * @param content the text content of the message
     * @param authorUserName the username of the staff member posting the message
     */
    public Message(String content, String authorUserName) {
        this.content = content;
        this.authorUserName = authorUserName;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Full constructor for creating a Message object from database data.
     * Used when retrieving existing messages from the database.
     * 
     * @param messageId the identifier for this message in the db
     * @param content the content of the message
     * @param authorUserName the username of the staff member who posted the message
     * @param createdAt the time the message was created
     * @param updatedAt the time the message was last updated
     */
    public Message(int messageId, String content, String authorUserName, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.messageId = messageId;
        this.content = content;
        this.authorUserName = authorUserName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // getters
    public int getMessageId() { return messageId; }
    public String getContent() { return content; }
    public String getAuthorUserName() { return authorUserName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // setters
    public void setMessageId(int messageId) { this.messageId = messageId; }
    
    /**
     * Sets the content of the message and updates the updatedAt time.
     * 
     * @param content the new content for this message
     */
    public void setContent(String content) {
        this.content = content;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Returns a string representation of the message.
     * 
     * @return a string representation of the message
     */
    @Override
    public String toString() {
        return "Message{" +
                "messageId=" + messageId +
                ", content='" + content + '\'' +
                ", authorUserName='" + authorUserName + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}