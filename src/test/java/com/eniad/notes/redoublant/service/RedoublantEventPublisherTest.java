package com.eniad.notes.redoublant.service;

import com.eniad.notes.redoublant.dto.RedoublantDto;
import com.eniad.notes.redoublant.dto.RedoublantsArretesEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = RedoublantEventPublisherTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@EmbeddedKafka(
        partitions = 1,
        topics = {"redoublants-arretes"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
@TestPropertySource(properties = {
        "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
        "spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JacksonJsonSerializer"
})
class RedoublantEventPublisherTest {

	@Configuration
	@Import({KafkaAutoConfiguration.class, RedoublantEventPublisher.class})
	static class TestConfig {

	    @Bean
	    public ProducerFactory<String, Object> producerFactory(KafkaProperties kafkaProperties) {
	        Map<String, Object> props = kafkaProperties.buildProducerProperties();

	        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
	        // Jackson 3 serializer, pas JsonSerializer (Jackson 2)
	        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
	                org.springframework.kafka.support.serializer.JacksonJsonSerializer.class);

	        return new DefaultKafkaProducerFactory<>(props);
	    }
	}

    @Autowired
    private RedoublantEventPublisher publisher;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void publier_envoieMessageSurTopic() {
        RedoublantsArretesEvent event = new RedoublantsArretesEvent(
                "2025-2026", "GINF", Instant.now(), "scolarite",
                List.of(new RedoublantDto("2024001", "Ali", "Ahmed",
                        "2025-2026", "GINF", List.of()))
        );

        publisher.publier(event);

        Map<String, Object> props = KafkaTestUtils.consumerProps(
                "test-group", "true", embeddedKafka);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        DefaultKafkaConsumerFactory<String, String> cf =
                new DefaultKafkaConsumerFactory<>(props,
                        new StringDeserializer(), new StringDeserializer());

        try (Consumer<String, String> consumer = cf.createConsumer()) {
            embeddedKafka.consumeFromAnEmbeddedTopic(consumer, "redoublants-arretes");
            ConsumerRecord<String, String> record =
                    KafkaTestUtils.getSingleRecord(consumer, "redoublants-arretes", Duration.ofSeconds(10));

            assertThat(record.key()).isEqualTo("2025-2026-GINF");
            assertThat(record.value()).contains("2025-2026").contains("GINF");
        }
    }
}