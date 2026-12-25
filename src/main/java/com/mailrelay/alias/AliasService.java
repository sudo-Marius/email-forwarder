package com.mailrelay.alias;

import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class AliasService {

    private final Map<String, String> aliases =
            Map.of(
                    "amazon@mailrelay.test", "personal@example.com",
                    "yodobashi@mailrelay.test", "personal@example.com");

    public Optional<String> findDestination(String alias) {
        return Optional.ofNullable(aliases.get(alias));
    }
}
