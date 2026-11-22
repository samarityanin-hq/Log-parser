package academy.incidentradar.parser;

import java.time.LocalDateTime;

public record LogRecord(
        String remoteAddr,
        String remoteUser,
        LocalDateTime timeLocal,
        String method,
        String resource,
        String protocol,
        int status,
        long bodyBytesSent,
        String httpReferer,
        String httpUserAgent) {}
