package fi.tamk.swarch.alert.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** The time source, so that tests can use a fixed time. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
