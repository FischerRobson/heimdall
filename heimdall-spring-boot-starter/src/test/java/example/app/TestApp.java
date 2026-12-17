package example.app;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class TestApp {

    @Service
    public static class GreetingService {
        public String greet() { return "hello"; }
    }

    @RestController
    public static class GreetingController {
        private final GreetingService service;
        public GreetingController(GreetingService service) { this.service = service; }
        @GetMapping("/hello")
        public String hello() { return service.greet(); }
    }
}
