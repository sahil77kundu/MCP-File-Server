package com.kundu.mcpfileserver.model;

public record FileMetadata(
        String path,
        long sizeBytes,
        String lastModified,
        boolean directory,
        boolean readable,
        boolean writable,
        boolean executable) {
}
