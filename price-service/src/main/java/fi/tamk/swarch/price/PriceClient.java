package fi.tamk.swarch.price;

import fi.tamk.swarch.event.Price;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;

/** The only class that knows about the outside price API. */
@Component
public class PriceClient {

    record ApiResponse(List<Price> prices) {
    }

    private final RestTemplate restTemplate;
    private final String url;

    public PriceClient(RestTemplateBuilder builder, @Value("${app.price.url}") String url) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(20))
                .build();
        this.url = url;
    }

    public List<Price> fetch() {
        ApiResponse response = restTemplate.getForObject(url, ApiResponse.class);
        if (response == null || response.prices() == null) {
            throw new IllegalStateException("Price API returned no prices");
        }
        return response.prices();
    }
}
