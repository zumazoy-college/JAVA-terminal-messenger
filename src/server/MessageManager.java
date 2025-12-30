package server;

import shared.Message;
import shared.Constants;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MessageManager {
    private static final SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FORMAT);

    public void saveMessage(Message message) {
        String filename = Constants.MESSAGES_DIR + message.getChannel() + ".txt";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename, true))) {
            writer.write(message.toString());
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Error saving message: " + e.getMessage());
        }
    }

    public List<Message> getRecentMessages(String channelName) {
        List<Message> messages = new ArrayList<>();
        String filename = Constants.MESSAGES_DIR + channelName + ".txt";
        File file = new File(filename);

        if (!file.exists()) {
            return messages;
        }

        long cutoff = System.currentTimeMillis() - (Constants.MESSAGE_HISTORY_DAYS * 24 * 60 * 60 * 1000);

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;

            while ((line = reader.readLine()) != null) {
                try {
                    if (line.startsWith("[PRIVATE] ")) {
                        line = line.substring(10);
                    }

                    int dateEnd = line.indexOf("]");
                    if (dateEnd == -1) continue;

                    String dateStr = line.substring(line.indexOf("[") + 1, dateEnd);
                    Date date = sdf.parse(dateStr);

                    if (date.getTime() >= cutoff) {
                        int authorStart = dateEnd + 2;
                        int authorEnd = line.indexOf(" - ", authorStart);
                        if (authorEnd == -1) continue;

                        String author = line.substring(authorStart, authorEnd);
                        String content = line.substring(authorEnd + 3);

                        Message message = new Message(author, content, channelName);
                        message.getTimestamp().setTime(date.getTime());
                        messages.add(message);
                    }
                } catch (Exception e) {
                    System.err.println("Error parsing message: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading messages: " + e.getMessage());
        }

        return messages;
    }
}