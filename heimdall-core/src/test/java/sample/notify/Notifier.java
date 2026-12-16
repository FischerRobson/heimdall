package sample.notify;

/** Two implementations: one default, one qualified — exercises CDI resolution in the bean graph. */
public interface Notifier {
    String send(String message);
}
