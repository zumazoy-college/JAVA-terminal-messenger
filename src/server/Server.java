package server;

import shared.Channel;
import shared.Constants;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    private ServerSocket serverSocket;
    private ExecutorService pool;
    private final UserManager userManager;
    private final ChannelManager channelManager;
    private final MessageManager messageManager;

    public Server() {
        this.userManager = new UserManager();
        this.channelManager = new ChannelManager();
        this.messageManager = new MessageManager();
        initializeDefaultChannels();
    }

    private void initializeDefaultChannels() {
        if (channelManager.getChannels().isEmpty()) {
            channelManager.addChannel(new Channel("general"));
            channelManager.addChannel(new Channel("random"));
            channelManager.addChannel(new Channel("help"));
        }
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(Constants.SERVER_PORT);
            pool = Executors.newCachedThreadPool();
            System.out.println("Server started on port " + Constants.SERVER_PORT);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                ServerHandler handler = new ServerHandler(clientSocket, userManager, channelManager, messageManager);
                pool.execute(handler);
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            stop();
        }
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
            if (pool != null) {
                pool.shutdown();
            }
        } catch (IOException e) {
            System.err.println("Error closing server: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Server server = new Server();
        server.start();
    }
}