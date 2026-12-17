package fi.tamk.swarch.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import fi.tamk.swarch.event.PriceLimitCrossed;
import fi.tamk.swarch.event.PricesPublished;
import jakarta.jms.ConnectionFactory;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.support.converter.MappingJackson2MessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

import java.util.Map;

@Configuration
@EnableJms
public class JmsConfig {

    @Value("${app.artemis.url}")
    private String url;
    @Value("${app.artemis.user}")
    private String user;
    @Value("${app.artemis.password}")
    private String password;
    @Value("${app.namespace}")
    private String namespace;

    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName("_type");
        converter.setTypeIdMappings(Map.of(
                "PricesPublished", PricesPublished.class,
                "PriceLimitCrossed", PriceLimitCrossed.class));
        return converter;
    }

    // A durable subscription is identified by client id + name,
    // and one client id allows one connection. Hence one factory per subscription.

    @Bean
    public ConnectionFactory alertsConnectionFactory() {
        return connectionFactory("notification-alerts-" + namespace);
    }

    @Bean
    public ConnectionFactory pricesConnectionFactory() {
        return connectionFactory("notification-prices-" + namespace);
    }

    @Bean
    public DefaultJmsListenerContainerFactory alertsListenerFactory(MessageConverter messageConverter) {
        return listenerFactory(alertsConnectionFactory(), messageConverter);
    }

    @Bean
    public DefaultJmsListenerContainerFactory pricesListenerFactory(MessageConverter messageConverter) {
        return listenerFactory(pricesConnectionFactory(), messageConverter);
    }

    private ConnectionFactory connectionFactory(String clientId) {
        ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(url, user, password);
        factory.setClientID(clientId);
        return factory;
    }

    private DefaultJmsListenerContainerFactory listenerFactory(ConnectionFactory connectionFactory,
                                                               MessageConverter messageConverter) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);
        factory.setPubSubDomain(true);
        factory.setSubscriptionDurable(true);
        factory.setSessionTransacted(true);
        factory.setConcurrency("1");
        return factory;
    }
}
