package client;

import shared.Message;
import java.io.ObjectInputStream;

public class ClientHandler implements Runnable {
    private final ObjectInputStream input;
    private volatile boolean running = true;
    private final Object lock = new Object();

    public ClientHandler(ObjectInputStream input) {
        this.input = input;
    }

    @Override
    public void run() {
        try {
            while (running) {
                Object obj = input.readObject();
                synchronized (lock) {
                    if (obj instanceof Message message) {
                        System.out.print("\r"); // Очищаем строку с "> "
                        System.out.println(message); // Выводим сообщение
                        System.out.print("> "); // Выводим новую строку ввода
                        System.out.flush();
                    }
                }
            }
        } catch (Exception e) {
            if (running) {
                e.printStackTrace();
            }
        }
    }

    public void stop() {
        running = false;
    }
}