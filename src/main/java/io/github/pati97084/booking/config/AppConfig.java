package io.github.pati97084.booking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public OpenAPI bookingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Hotel Booking API")
                .version("v1")
                .description("Room inventory, seasonal pricing, availability search and reservations.")
                .license(new License().name("MIT")));
    }
}
