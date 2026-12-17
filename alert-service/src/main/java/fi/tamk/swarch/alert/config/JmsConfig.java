package fi.tamk.swarch.alert.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import fi.tamk.swarch.event.PriceLimitCrossed;
import fi.tamk.swarch.event.PricesPublished;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import java.util.Map;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.support.converter.MappingJackson2MessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

/**
 * Broker setup. The course has separate accounts for receiving and sending,
 * so there are two connection factories. Spring Boot's automatic connection
 * factory and JmsTemplate are not used.
 */
@Configuration
@EnableJms
public class JmsConfig {

    /** Durable subscription name and client id of the prices listener, see CONTRACT.md section 4. */
    public static final String PRICES_SUBSCRIPTION = "alert-prices";

    /** JSON text messages with the event type in the _type property, see CONTRACT.md section 3. */
    @Bean
    public MessageConverter jacksonJmsMessageConverter(ObjectMapper objectMapper) {
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName("_type");
        converter.setTypeIdMappings(Map.of(
                "PricesPublished", PricesPublished.class,
                "PriceLimitCrossed", PriceLimitCrossed.class));
        return converter;
    }

    /** Receiving account. Its client id identifies the durable subscription. */
    @Bean
    public ConnectionFactory consumerConnectionFactory(
            @Value("${ARTEMIS_URL}") String url,
            @Value("${ARTEMIS_CONSUMER_USER}") String user,
            @Value("${ARTEMIS_CONSUMER_PASSWORD}") String password,
            @Value("${APP_NAMESPACE}") String namespace) throws JMSException {
        ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(url, user, password);
        factory.setClientID("alert-service-" + namespace);
        return factory;
    }

    /**
     * Listener container for topics. Durable, one consumer, and transacted: if the
     * listener throws, the message is delivered again instead of being lost.
     */
    @Bean
    public DefaultJmsListenerContainerFactory pricesListenerFactory(
            @Qualifier("consumerConnectionFactory") ConnectionFactory consumerConnectionFactory,
            MessageConverter messageConverter) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        factory.setConnectionFactory(consumerConnectionFactory);
        factory.setMessageConverter(messageConverter);
        factory.setPubSubDomain(true);
        factory.setSubscriptionDurable(true);
        factory.setSessionTransacted(true);
        factory.setConcurrency("1");
        return factory;
    }

    /** Sending account. A separate connection factory, because the course splits sending and receiving. */
    @Bean
    public ConnectionFactory producerConnectionFactory(
            @Value("${ARTEMIS_URL}") String url,
            @Value("${ARTEMIS_PRODUCER_USER}") String user,
            @Value("${ARTEMIS_PRODUCER_PASSWORD}") String password) throws JMSException {
        return new ActiveMQConnectionFactory(url, user, password);
    }

    /** Declared by hand: an automatic JmsTemplate would pick the wrong account or not start. */
    @Bean
    public JmsTemplate jmsTemplate(
            @Qualifier("producerConnectionFactory") ConnectionFactory producerConnectionFactory,
            MessageConverter messageConverter) {
        JmsTemplate template = new JmsTemplate(producerConnectionFactory);
        template.setPubSubDomain(true);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
