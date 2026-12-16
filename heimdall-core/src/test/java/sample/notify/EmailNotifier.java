package sample.notify;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class EmailNotifier implements Notifier {
    @Override
    public String send(String message) {
        return "email: " + message;
    }
}
