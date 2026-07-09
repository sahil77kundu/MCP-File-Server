package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.FileMetadata;
import com.kundu.mcpfileserver.model.OperationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class MetadataToolsTest {

    private final MetadataTools tools = new MetadataTools();

    @Test
    void getMetadata_returnsMetadataForFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("a.txt");
        Files.writeString(file, "hello");

        OperationResult<FileMetadata> result = tools.getMetadata(file.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        FileMetadata metadata = ((OperationResult.Success<FileMetadata>) result).data();
        assertThat(metadata.directory()).isFalse();
        assertThat(metadata.sizeBytes()).isEqualTo(5L);
        assertThat(metadata.readable()).isTrue();
    }

    @Test
    void getMetadata_returnsMetadataForDirectory(@TempDir Path tempDir) {
        OperationResult<FileMetadata> result = tools.getMetadata(tempDir.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        FileMetadata metadata = ((OperationResult.Success<FileMetadata>) result).data();
        assertThat(metadata.directory()).isTrue();
    }

    @Test
    void getMetadata_returnsNotFoundForMissingPath(@TempDir Path tempDir) {
        OperationResult<FileMetadata> result = tools.getMetadata(tempDir.resolve("missing").toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<FileMetadata>) result).errorType()).isEqualTo(ErrorType.NOT_FOUND);
    }
}
