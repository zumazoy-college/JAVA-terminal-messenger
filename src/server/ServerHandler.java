package server;

import shared.*;
import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServerHandler implements Runnable {
    private static final Map<String, ClientInfo> connectedClients = new ConcurrentHashMap<>();
    private final Socket clientSocket;
    private ObjectInputStream input;
    private ObjectOutputStream output;
    private final UserManager userManager;
    private final ChannelManager channelManager;
    private final MessageManager messageManager;
    private User currentUser;

    public ServerHandler(Socket socket, UserManager userManager, ChannelManager channelManager, MessageManager messageManager) {
        this.clientSocket = socket;
        this.userManager = userManager;
        this.channelManager = channelManager;
        this.messageManager = messageManager;
    }

    @Override
    public void run() {
        try {
            output = new ObjectOutputStream(clientSocket.getOutputStream());
            input = new ObjectInputStream(clientSocket.getInputStream());

            while (true) {
                String command = (String) input.readObject();
                switch (command) {
                    case "REGISTER":
                        handleRegister();
                        break;
                    case "LOGIN":
                        handleLogin();
                        break;
                    case "GET_CHANNELS":
                        sendChannels();
                        break;
                    case "GET_CHANNEL_USERS":
                        handleGetChannelUsers();
                        break;
                    case "JOIN_CHANNEL":
                        handleJoinChannel();
                        break;
                    case "LEAVE_CHANNEL":
                        handleLeaveChannel();
                        break;
                    case "SEND_MESSAGE":
                        handleSendMessage();
                        break;
                    case "GET_MESSAGES":
                        handleGetMessages();
                        break;
                    case "START_PRIVATE_CHAT":
                        handleStartPrivateChat();
                        break;
                    case "GET_USERS":
                        sendUserList();
                        break;
                    case "EXIT":
                        return;
                    default:
                        output.writeObject("ERROR Unknown command");
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client disconnected: " + (currentUser != null ? currentUser.getUsername() : "unknown"));
        } finally {
            try {
                if (currentUser != null) {
                    leaveAllChannels();
                    connectedClients.remove(currentUser.getUsername());
                }
                if (input != null) input.close();
                if (output != null) output.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void handleRegister() throws IOException, ClassNotFoundException {
        User user = (User) input.readObject();
        if (userManager.userExists(user.getUsername())) {
            output.writeObject("ERROR Username already exists");
        } else {
            userManager.registerUser(user);
            output.writeObject("OK Registration successful");
        }
    }

    private void handleLogin() throws IOException, ClassNotFoundException {
        User user = (User) input.readObject();
        if (userManager.validateUser(user.getUsername(), user.getPassword())) {
            currentUser = user;
            connectedClients.put(user.getUsername(), new ClientInfo(output, user.getUsername()));
            output.writeObject("OK Login successful");
        } else {
            output.writeObject("ERROR Invalid username or password");
        }
    }

    private void sendChannels() throws IOException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }

        List<Channel> channels = channelManager.getChannels();
        long publicChannelCount = channels.stream()
                .filter(c -> !c.getName().startsWith("private_"))
                .count();

        output.writeObject("OK " + publicChannelCount);

        for (Channel channel : channels) {
            if (!channel.getName().startsWith("private_")) {
                output.writeObject(channel.getName());
                output.writeObject(channel.getUsers().size());
            }
        }
    }

    private void handleGetChannelUsers() throws IOException, ClassNotFoundException {
        String channelName = (String) input.readObject();
        Channel channel = channelManager.getChannel(channelName);
        if (channel == null) {
            output.writeObject("ERROR Channel not found");
            return;
        }

        List<String> activeUsers = new ArrayList<>();

        for (String user : channel.getUsers()) {
            ClientInfo clientInfo = connectedClients.get(user);
            if (clientInfo != null) {
                activeUsers.add(user);
            }
        }

        output.writeObject("OK " + activeUsers.size());
        for (String user : activeUsers) {
            output.writeObject(user);
        }
        output.flush();
    }

    private void handleJoinChannel() throws IOException, ClassNotFoundException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        String channelName = (String) input.readObject();
        Channel channel = channelManager.getChannel(channelName);

        if (channel != null) {
            if (channelName.startsWith("private_")) {
                String[] users = channelName.substring(8).split("_");
                if (!users[0].equals(currentUser.getUsername()) && !users[1].equals(currentUser.getUsername())) {
                    output.writeObject("ERROR Access denied to private channel");
                    return;
                }
            }

            if (!channel.getUsers().contains(currentUser.getUsername())) {
                channel.addUser(currentUser.getUsername());
                channelManager.saveChannels();
            }

            ClientInfo clientInfo = connectedClients.get(currentUser.getUsername());
            if (clientInfo != null) {
                clientInfo.setCurrentChannel(channelName);
                output.writeObject("OK Joined channel " + channelName);
            } else {
                output.writeObject("ERROR Client connection lost");
            }
        } else {
            output.writeObject("ERROR Channel not found");
        }
    }

    private void handleLeaveChannel() throws IOException, ClassNotFoundException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        String channelName = (String) input.readObject();
        Channel channel = channelManager.getChannel(channelName);
        if (channel != null) {
            channel.removeUser(currentUser.getUsername());
            output.writeObject("OK Left channel " + channelName);
        } else {
            output.writeObject("ERROR Channel not found");
        }
    }

    private void handleSendMessage() throws IOException, ClassNotFoundException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        Message message = (Message) input.readObject();
        messageManager.saveMessage(message);

        broadcastMessage(message);
        output.writeObject("OK Message sent");
    }

    private void handleGetMessages() throws IOException, ClassNotFoundException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        String channelName = (String) input.readObject();
        List<Message> messages = messageManager.getRecentMessages(channelName);

        if (messages.isEmpty()) {
            output.writeObject("OK 0");
        } else {
            output.writeObject("OK " + messages.size());
            for (Message message : messages) {
                output.writeObject(message);
            }
        }
    }

    private void handleStartPrivateChat() throws IOException, ClassNotFoundException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        String otherUser = (String) input.readObject();
        if (!userManager.userExists(otherUser)) {
            output.writeObject("ERROR User not found");
            return;
        }
        String channelName = getPrivateChannelName(currentUser.getUsername(), otherUser);

        Channel privateChannel = channelManager.getChannel(channelName);
        if (privateChannel == null) {
            privateChannel = new Channel(channelName);
            channelManager.addChannel(privateChannel);
        }

        if (!privateChannel.getUsers().contains(currentUser.getUsername())) {
            privateChannel.addUser(currentUser.getUsername());
        }

        if (!privateChannel.getUsers().contains(otherUser)) {
            privateChannel.addUser(otherUser);
        }

        channelManager.saveChannels();

        output.writeObject("OK " + channelName);
    }

    private void sendUserList() throws IOException {
        if (currentUser == null) {
            output.writeObject("ERROR Not authenticated");
            return;
        }
        List<String> users = userManager.getAllUsernames();
        output.writeObject("OK " + users.size());
        for (String username : users) {
            output.writeObject(username);
        }
    }

    private String getPrivateChannelName(String user1, String user2) {
        return user1.compareTo(user2) < 0 ?
                "private_" + user1 + "_" + user2 :
                "private_" + user2 + "_" + user1;
    }

    private void leaveAllChannels() {
        for (Channel channel : channelManager.getChannels()) {
            channel.removeUser(currentUser.getUsername());
        }
    }

    private void broadcastMessage(Message message) {
        for (ClientInfo client : connectedClients.values()) {
            if (message.getChannel().startsWith("private_")) {
                String[] users = message.getChannel().substring(8).split("_");
                if (client.getUsername().equals(users[0]) || client.getUsername().equals(users[1])) {
                    try {
                        client.getOutput().writeObject(message);
                        client.getOutput().flush();
                    } catch (IOException e) {
                        System.err.println("Error broadcasting private message to " + client.getUsername());
                    }
                }
            } else if (message.getChannel().equals(client.getCurrentChannel())) {
                try {
                    client.getOutput().writeObject(message);
                    client.getOutput().flush();
                } catch (IOException e) {
                    System.err.println("Error broadcasting message to " + client.getUsername());
                }
            }
        }
    }
}