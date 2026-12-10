package io.cribest7890.easyclient.module;

import io.cribest7890.easyclient.api.ModuleCategory;

public record ModuleDescriptor(
        String id,
        String name,
        String description,
        String author,
        String version,
        ModuleCategory category,
        String type,
        String entrypoint
) {
}
