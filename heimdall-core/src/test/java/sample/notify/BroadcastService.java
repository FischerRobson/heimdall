package sample.notify;

import io.quarkus.arc.Unremovable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

@ApplicationScoped
@Unremovable
public class BroadcastService {
    @Inject
    @Any
    Instance<Notifier> notifiers;
}
