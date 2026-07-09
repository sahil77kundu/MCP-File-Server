package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.FileEntry;
import com.kundu.mcpfileserver.model.OperationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DirectoryToolsTest {

    private final DirectoryTools tools = new DirectoryTools();

    @Test
    void listDirectory_returnsEntriesWithMetadata(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("file.txt"), "abc");
        Files.createDirectory(tempDir.resolve("subdir"));

        OperationResult<List<FileEntry>> result = tools.listDirectory(tempDir.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        List<FileEntry> entries = ((OperationResult.Success<List<FileEntry>>) result).data();
        assertThat(entries).hasSize(2);
        assertThat(entries).anySatisfy(e -> {
            assertThat(e.name()).isEqualTo("file.txt");
            assertThat(e.directory()).isFalse();
            assertThat(e.sizeBytes()).isEqualTo(3L);
        });
        assertThat(entries).anySatisfy(e -> {
            assertThat(e.name()).isEqualTo("subdir");
            assertThat(e.directory()).isTrue();
        });
    }

    @Test
    void listDirectory_returnsNotFoundForMissingPath(@TempDir Path tempDir) {
        OperationResult<List<FileEntry>> result = tools.listDirectory(tempDir.resolve("missing").toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<List<FileEntry>>) result).errorType()).isEqualTo(ErrorType.NOT_FOUND);
    }

    @Test
    void listDirectory_returnsNotADirectoryForFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("a.txt");
        Files.writeString(file, "x");

        OperationResult<List<FileEntry>> result = tools.listDirectory(file.toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<List<FileEntry>>) result).errorType())
                .isEqualTo(ErrorType.NOT_A_DIRECTORY);
    }

    @Test
    void createDirectory_createsNestedDirectories(@TempDir Path tempDir) {
        Path nested = tempDir.resolve("a/b/c");

        OperationResult<String> result = tools.createDirectory(nested.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.isDirectory(nested)).isTrue();
    }

    @Test
    void createDirectory_returnsNotADirectoryWhenFileExistsAtPath(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("existing.txt");
        Files.writeString(file, "x");

        OperationResult<String> result = tools.createDirectory(file.toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.NOT_A_DIRECTORY);
    }
}
