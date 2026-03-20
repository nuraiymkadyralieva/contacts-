package com.example.corpcontactharvester.service;

import org.springframework.stereotype.Service;

import java.net.IDN;
import java.util.Locale;
import java.util.Optional;

@Service
public class UrlNormalizerService {

    public Optional<String> normalize(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }
        try {
            UrlParts parts = parse(rawUrl);
            if (parts.host().isBlank()) {
                return Optional.empty();
            }
            String asciiHost = IDN.toASCII(parts.host(), IDN.ALLOW_UNASSIGNED).toLowerCase(Locale.ROOT);
            return Optional.of(parts.scheme() + "://" + asciiHost + parts.suffix());
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    public Optional<String> baseUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }
        try {
            UrlParts parts = parse(rawUrl);
            if (parts.host().isBlank()) {
                return Optional.empty();
            }
            String asciiHost = IDN.toASCII(parts.host(), IDN.ALLOW_UNASSIGNED).toLowerCase(Locale.ROOT);
            return Optional.of(parts.scheme() + "://" + asciiHost);
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private UrlParts parse(String rawUrl) {
        String trimmed = rawUrl.trim();
        String withScheme = trimmed.startsWith("http://") || trimmed.startsWith("https://")
                ? trimmed
                : "https://" + trimmed;

        int schemeSeparator = withScheme.indexOf("://");
        String scheme = schemeSeparator > 0
                ? withScheme.substring(0, schemeSeparator).toLowerCase(Locale.ROOT)
                : "https";
        String remainder = schemeSeparator > 0
                ? withScheme.substring(schemeSeparator + 3)
                : withScheme;

        int slashIndex = indexOfAny(remainder, '/', '?', '#');
        String authority = slashIndex >= 0 ? remainder.substring(0, slashIndex) : remainder;
        String suffix = slashIndex >= 0 ? remainder.substring(slashIndex) : "";

        int atIndex = authority.lastIndexOf('@');
        String hostPort = atIndex >= 0 ? authority.substring(atIndex + 1) : authority;
        int colonIndex = hostPort.indexOf(':');
        String host = colonIndex >= 0 ? hostPort.substring(0, colonIndex) : hostPort;

        return new UrlParts(scheme, host, suffix);
    }

    private int indexOfAny(String value, char... chars) {
        int best = -1;
        for (char candidate : chars) {
            int index = value.indexOf(candidate);
            if (index >= 0 && (best < 0 || index < best)) {
                best = index;
            }
        }
        return best;
    }

    private record UrlParts(String scheme, String host, String suffix) {
    }
}
