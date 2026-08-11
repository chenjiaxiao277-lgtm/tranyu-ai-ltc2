package com.tranyu.ltc.metadata.definition;

import com.tranyu.ltc.metadata.definition.domain.MetadataModel;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class MetadataJsonContractTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldSerializeSnowflakeIdsAsStringsForBrowserSafety() throws Exception {
        MetadataModel model = new MetadataModel(
                8070450532247928832L,
                1L,
                "EquipmentShipment",
                "设备发运单",
                "EXTENSION",
                null,
                "ACTIVE",
                8070450532247928833L,
                null,
                null);

        String json = objectMapper.writeValueAsString(model);

        assertThat(json).contains("\"id\":\"8070450532247928832\"");
        assertThat(json).contains("\"tenantId\":\"1\"");
        assertThat(json).contains("\"currentPublishedVersionId\":\"8070450532247928833\"");
    }
}
