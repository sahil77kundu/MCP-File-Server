package com.kundu.mcpfileserver.model;

public record FileEntry(String name, String path, boolean directory, long sizeBytes, String lastModified) {
}
