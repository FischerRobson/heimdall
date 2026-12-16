package sample.notify;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

@ApplicationScoped
@Named("sms")
public class SmsNotifier implements Notifier {
    @Override
    public String send(String message) {
        return "sms: " + message;
    }
}
