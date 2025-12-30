package server;

import shared.Channel;
import shared.Constants;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class ChannelManager {
    private List<Channel> channels;

    public ChannelManager() {
        this.channels = new ArrayList<>();
        loadChannels();
    }

    public List<Channel> getChannels() {
        return new ArrayList<>(channels);
    }

    public Channel getChannel(String name) {
        return channels.stream()
                .filter(c -> c.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    public void addChannel(Channel channel) {
        channels.add(channel);
        saveChannels();
    }

    private void loadChannels() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(Constants.CHANNELS_FILE))) {
            channels = (List<Channel>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading channels: " + e.getMessage());
        }
    }

    public void saveChannels() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(Constants.CHANNELS_FILE))) {
            oos.writeObject(channels);
        } catch (IOException e) {
            System.err.println("Error saving channels: " + e.getMessage());
        }
    }
}