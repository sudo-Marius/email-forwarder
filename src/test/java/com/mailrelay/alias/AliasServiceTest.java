package com.mailrelay.alias;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class AliasServiceTest {
    private final AliasService aliasService = new AliasService();

    @Test
    void shouldResolveAmazonAlias() {
        var result = aliasService.findDestination("amazon@mailrelay.test");

        assertTrue(result.isPresent());
        assertEquals("personal@example.com", result.get());
    }

    @Test
    void shouldReturnEmptyForUnknownAlias() {
        var result = aliasService.findDestination("unknown@mailrelay.test");

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturnEmptyForEmptyAlias() {
        var result = aliasService.findDestination("");

        assertTrue(result.isEmpty());
    }
}
