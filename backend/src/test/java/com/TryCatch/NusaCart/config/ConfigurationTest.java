package com.TryCatch.NusaCart.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ConfigurationTest {

    @Autowired
    JwtConfig jwtConfig;

    @Autowired
    AppProperties appProperties;

    @Test
    void contextLoadsWithTestProfile() {
        assertTrue(jwtConfig.secretKey().getEncoded().length >= 64);
    }

    @Test
    void appPropertiesHaveSafeDefaults() {
        assertEquals(24, appProperties.getOrder().getPaymentDeadlineHours());
        assertFalse(appProperties.getCookie().isSecure());
        assertEquals(java.util.List.of("http://localhost:5173"), appProperties.getCors().getAllowedOrigins());
        assertTrue(appProperties.getAdmin().getEmails().isEmpty());
    }

    @Test
    void orderExpiryJobOnByDefaultButOffInTestProfile() {
        assertTrue(new AppProperties().getOrder().isExpiryEnabled());
        assertFalse(appProperties.getOrder().isExpiryEnabled());
    }
}
