package server;

import java.io.ObjectOutputStream;
import java.util.Objects;

public class ClientInfo {
    private final ObjectOutputStream output;
    private String currentChannel;
    private final String username;

    public ClientInfo(ObjectOutputStream output, String username) {
        this.output = Objects.requireNonNull(output);
        this.username = Objects.requireNonNull(username);
    }

    public ObjectOutputStream getOutput() {
        return output;
    }

    public String getCurrentChannel() {
        return currentChannel;
    }

    public void setCurrentChannel(String channel) {
        this.currentChannel = channel;
    }

    public String getUsername() {
        return username;
    }
}