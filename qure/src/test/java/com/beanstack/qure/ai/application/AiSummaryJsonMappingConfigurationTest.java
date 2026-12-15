package com.beanstack.qure.ai.application;

import org.hibernate.type.format.jackson.Jackson3JsonFormatMapper;
import org.hibernate.type.format.jackson.JacksonJsonFormatMapper;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class AiSummaryJsonMappingConfigurationTest {

    @Test
    void applicationSelectsTheJackson3HibernateJsonMapper() throws IOException {
        Properties properties = new Properties();
        try (var input = getClass().getResourceAsStream("/application.properties")) {
            properties.load(input);
        }

        assertEquals(
                Jackson3JsonFormatMapper.SHORT_NAME,
                properties.getProperty(
                        "spring.jpa.properties.hibernate.type.json_format_mapper"
                )
        );
    }

    @Test
    void jackson3MapperSerializesTheJsonNodeUsedBySummaryEntities() {
        JsonNode content = new ObjectMapper().valueToTree(
                Map.of("summary", "draft")
        );

        Jackson3JsonFormatMapper mapper = new Jackson3JsonFormatMapper();
        String serialized = mapper.toString(content, JsonNode.class);
        JsonNode restored = mapper.fromString(serialized, JsonNode.class);
        String jackson2Serialized = new JacksonJsonFormatMapper()
                .toString(content, JsonNode.class);

        assertEquals(content, restored);
        assertNotEquals(serialized, jackson2Serialized);
    }
}
