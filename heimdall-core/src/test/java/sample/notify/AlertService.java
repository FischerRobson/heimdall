package sample.notify;

import io.quarkus.arc.Unremovable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@ApplicationScoped
@Unremovable
public class AlertService {
    @Inject
    @Named("sms")
    Notifier notifier;
}
