package shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Channel implements Serializable {
    private final String name;
    private final List<String> users;

    public Channel(String name) {
        this.name = name;
        this.users = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public List<String> getUsers() {
        return new ArrayList<>(users);
    }

    public int getUserCount() {
        return users.size();
    }

    public void addUser(String username) {
        if (username != null && !users.contains(username)) {
            users.add(username);
        }
    }

    public void removeUser(String username) {
        if (username != null) {
            users.remove(username);
        }
    }

    @Override
    public String toString() {
        return name + " (" + users.size() + " users)";
    }
}