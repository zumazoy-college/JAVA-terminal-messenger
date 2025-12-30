package shared;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Message implements Serializable {
    private final String author;
    private final String content;
    private final Date timestamp;
    private final String channel;
    private static final SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FORMAT);

    public Message(String author, String content, String channel) {
        this.author = author;
        this.content = content;
        this.channel = channel;
        this.timestamp = new Date();
    }

    public String getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public String getChannel() {
        return channel;
    }

    @Override
    public String toString() {
        String prefix = channel.startsWith("private_") ? "[PRIVATE] " : "";
        return prefix + "[" + sdf.format(timestamp) + "] " + author + " - " + content;
    }
}