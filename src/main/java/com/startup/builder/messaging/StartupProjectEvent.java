package com.startup.builder.messaging;

import java.io.Serializable;
import java.time.Instant;

public record StartupProjectEvent(Long projectId, Integer ownerId, String projectName,
                                  String action, Instant occurredAt) implements Serializable {
}
