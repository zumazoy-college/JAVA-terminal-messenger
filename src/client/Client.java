package client;

import shared.*;
import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;
    private String currentUser;
    private String currentChannel;
    private final Scanner scanner;

    public Client() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        try {
            socket = new Socket(Constants.SERVER_HOST, Constants.SERVER_PORT);
            output = new ObjectOutputStream(socket.getOutputStream());
            input = new ObjectInputStream(socket.getInputStream());

            showAuthMenu();

            if (currentUser != null) {
                showMainMenu();
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error connecting to server: " + e.getMessage());
        } finally {
            try {
                if (output != null) output.close();
                if (input != null) input.close();
                if (socket != null) socket.close();
                scanner.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void showAuthMenu() throws IOException, ClassNotFoundException {
        while (true) {
            System.out.println("\n1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine();
            switch (choice) {
                case "1":
                    handleRegister();
                    break;
                case "2":
                    if (handleLogin()) return;
                    break;
                case "3":
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private void handleRegister() throws IOException, ClassNotFoundException {
        System.out.print("Enter username: ");
        String username = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();

        output.writeObject("REGISTER");
        output.writeObject(new User(username, password));

        while (true) {
            Object response = input.readObject();
            if (response instanceof String) {
                System.out.println((String) response);
                break;
            }
        }
    }

    private boolean handleLogin() throws IOException, ClassNotFoundException {
        System.out.print("Enter username: ");
        String username = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();

        output.writeObject("LOGIN");
        output.writeObject(new User(username, password));

        while (true) {
            Object response = input.readObject();
            if (response instanceof String strResponse) {
                if (strResponse.startsWith("OK")) {
                    currentUser = username;
                    System.out.println("Login successful");
                    return true;
                } else {
                    System.out.println(strResponse);
                    return false;
                }
            }
        }
    }

    private void showMainMenu() throws IOException, ClassNotFoundException {
        while (true) {
            System.out.println("\nMain Menu");
            System.out.println("1. List channels");
            System.out.println("2. Join channel");
            System.out.println("3. Start private chat");
            System.out.println("4. List users");
            System.out.println("5. Exit");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine();
            switch (choice) {
                case "1":
                    listChannels();
                    break;
                case "2":
                    joinChannel();
                    break;
                case "3":
                    startPrivateChat();
                    break;
                case "4":
                    listUsers();
                    break;
                case "5":
                    output.writeObject("EXIT");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private void listChannels() throws IOException, ClassNotFoundException {
        output.writeObject("GET_CHANNELS");

        while (true) {
            Object response = input.readObject();
            if (response instanceof String strResponse) {
                if (strResponse.startsWith("OK")) {
                    int count = Integer.parseInt(strResponse.split(" ")[1]);
                    System.out.println("\nAvailable public channels:");

                    for (int i = 0; i < count; i++) {
                        String channelName = (String) input.readObject();
                        int userCount = (int) input.readObject();
                        if (!channelName.startsWith("private_")) {
                            System.out.println("- " + channelName + " (" + userCount + " users)");
                        }
                    }
                } else {
                    System.out.println(strResponse);
                }
                break;
            } else if (response instanceof Message) {
                System.out.println("\nNew message while in menu: " + response);
                System.out.print("> ");
            }
        }
    }

    private void joinChannel() throws IOException, ClassNotFoundException {
        System.out.print("Enter channel name: ");
        String channelName = scanner.nextLine();

        output.writeObject("JOIN_CHANNEL");
        output.writeObject(channelName);

        while (true) {
            Object response = input.readObject();
            if (response instanceof String strResponse) {
                System.out.println(strResponse);

                if (strResponse.startsWith("OK Joined")) {
                    currentChannel = channelName;
                    showChannelChat();
                }
                break;
            } else if (response instanceof Message) {
                System.out.println("\nNew message while in menu: " + response);
                System.out.print("> ");
            }
        }
    }

    private void startPrivateChat() throws IOException, ClassNotFoundException {
        System.out.print("Enter username to chat with: ");
        String otherUser = scanner.nextLine();

        if (otherUser.equals(currentUser)) {
            System.out.println("ERROR Cannot start private chat with yourself");
            return;
        }

        output.writeObject("START_PRIVATE_CHAT");
        output.writeObject(otherUser);

        while (true) {
            Object response = input.readObject();
            if (response instanceof String strResponse) {
                if (strResponse.startsWith("OK")) {
                    currentChannel = strResponse.split(" ")[1];
                    System.out.println("Started private chat with " + otherUser);
                    showChannelChat();
                } else {
                    System.out.println(strResponse);
                }
                break;
            } else if (response instanceof Message) {
                System.out.println("\nNew message while in menu: " + response);
                System.out.print("> ");
            }
        }
    }

    private void listUsers() throws IOException, ClassNotFoundException {
        output.writeObject("GET_USERS");

        while (true) {
            Object response = input.readObject();
            if (response instanceof String strResponse) {
                if (strResponse.startsWith("OK")) {
                    int count = Integer.parseInt(strResponse.split(" ")[1]);
                    System.out.println("\nRegistered users:");
                    for (int i = 0; i < count; i++) {
                        String username = (String) input.readObject();
                        System.out.println("- " + username);
                    }
                } else {
                    System.out.println(strResponse);
                }
                break;
            } else if (response instanceof Message) {
                System.out.println("\nNew message while in menu: " + response);
                System.out.print("> ");
            }
        }
    }

    private void showChannelChat() throws IOException, ClassNotFoundException {
        System.out.println("\nChat: " + currentChannel);
        System.out.println("Type '/exit' to leave chat");

        output.writeObject("GET_CHANNEL_USERS");
        output.writeObject(currentChannel);
        String usersResponse = (String) input.readObject();

        if (usersResponse.startsWith("OK")) {
            int userCount = Integer.parseInt(usersResponse.split(" ")[1]);
            System.out.println("\nUsers in channel (" + userCount + "):");
            for (int i = 0; i < userCount; i++) {
                String username = (String) input.readObject();
                System.out.println("- " + username);
            }
        }

        File messagesFile = new File(Constants.MESSAGES_DIR + currentChannel + ".txt");
        boolean fileExists = messagesFile.exists() && messagesFile.length() > 0;

        if (fileExists) {
            output.writeObject("GET_MESSAGES");
            output.writeObject(currentChannel);
            String response = (String) input.readObject();

            if (response.startsWith("OK")) {
                int messageCount = Integer.parseInt(response.split(" ")[1]);
                if (messageCount > 0) {
                    System.out.println("\nMessage history:");
                    for (int i = 0; i < messageCount; i++) {
                        Message message = (Message) input.readObject();
                        System.out.println(message);
                    }
                } else {
                    System.out.println("\nMessage history:\nOld messages that are more than " +
                            Constants.MESSAGE_HISTORY_DAYS + " days old have not been uploaded");
                }
            }
        }

        ClientHandler chatHandler = new ClientHandler(input);
        Thread chatThread = new Thread(chatHandler);
        chatThread.setDaemon(true);
        chatThread.start();

        System.out.println();
        while (true) {
            System.out.print("> ");
            String inputLine = scanner.nextLine();

            if (inputLine.equals("/exit")) {
                chatHandler.stop();
                output.writeObject("LEAVE_CHANNEL");
                output.writeObject(currentChannel);
                currentChannel = null;
                return;
            } else {
                sendMessage(inputLine);
            }
        }
    }

    private void sendMessage(String text) throws IOException {
        if (text.trim().isEmpty()) return;

        Message message = new Message(currentUser, text, currentChannel);
        output.writeObject("SEND_MESSAGE");
        output.writeObject(message);
        output.flush();
    }

    public static void main(String[] args) {
        new Client().start();
    }
}