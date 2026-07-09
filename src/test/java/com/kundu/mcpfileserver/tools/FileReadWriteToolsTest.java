package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileReadWriteToolsTest {

    private final FileReadWriteTools tools = new FileReadWriteTools();

    @Test
    void readFile_returnsContentForExistingFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("a.txt");
        Files.writeString(file, "hello");

        OperationResult<String> result = tools.readFile(file.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(((OperationResult.Success<String>) result).data()).isEqualTo("hello");
    }

    @Test
    void readFile_returnsNotFoundForMissingFile(@TempDir Path tempDir) {
        OperationResult<String> result = tools.readFile(tempDir.resolve("missing.txt").toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.NOT_FOUND);
    }

    @Test
    void readFile_returnsNotAFileForDirectory(@TempDir Path tempDir) {
        OperationResult<String> result = tools.readFile(tempDir.toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.NOT_A_FILE);
    }

    @Test
    void writeFile_createsFileAndParentDirectories(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("nested/dir/b.txt");

        OperationResult<String> result = tools.writeFile(file.toString(), "world", null);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.readString(file)).isEqualTo("world");
    }

    @Test
    void writeFile_overwritesByDefault(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("c.txt");
        Files.writeString(file, "old content");

        tools.writeFile(file.toString(), "new", false);

        assertThat(Files.readString(file)).isEqualTo("new");
    }

    @Test
    void writeFile_appendsWhenRequested(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("d.txt");
        Files.writeString(file, "foo");

        tools.writeFile(file.toString(), "bar", true);

        assertThat(Files.readString(file)).isEqualTo("foobar");
    }

    @Test
    void writeFile_returnsNotAFileWhenPathIsDirectory(@TempDir Path tempDir) {
        OperationResult<String> result = tools.writeFile(tempDir.toString(), "x", null);

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.NOT_A_FILE);
    }
}
