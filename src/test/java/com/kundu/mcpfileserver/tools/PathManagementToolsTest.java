package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class PathManagementToolsTest {

    private final PathManagementTools tools = new PathManagementTools();

    @Test
    void deletePath_deletesFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("a.txt");
        Files.writeString(file, "x");

        OperationResult<String> result = tools.deletePath(file.toString(), null);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    void deletePath_deletesEmptyDirectoryWithoutRecursiveFlag(@TempDir Path tempDir) throws IOException {
        Path dir = tempDir.resolve("emptyDir");
        Files.createDirectory(dir);

        OperationResult<String> result = tools.deletePath(dir.toString(), null);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.exists(dir)).isFalse();
    }

    @Test
    void deletePath_failsOnNonEmptyDirectoryWithoutRecursiveFlag(@TempDir Path tempDir) throws IOException {
        Path dir = tempDir.resolve("dir");
        Files.createDirectory(dir);
        Files.writeString(dir.resolve("child.txt"), "x");

        OperationResult<String> result = tools.deletePath(dir.toString(), null);

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.DIRECTORY_NOT_EMPTY);
        assertThat(Files.exists(dir)).isTrue();
    }

    @Test
    void deletePath_deletesNonEmptyDirectoryWhenRecursive(@TempDir Path tempDir) throws IOException {
        Path dir = tempDir.resolve("dir");
        Files.createDirectory(dir);
        Files.writeString(dir.resolve("child.txt"), "x");

        OperationResult<String> result = tools.deletePath(dir.toString(), true);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.exists(dir)).isFalse();
    }

    @Test
    void deletePath_returnsNotFoundForMissingPath(@TempDir Path tempDir) {
        OperationResult<String> result = tools.deletePath(tempDir.resolve("missing").toString(), null);

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.NOT_FOUND);
    }

    @Test
    void movePath_movesFile(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source.txt");
        Files.writeString(source, "content");
        Path destination = tempDir.resolve("nested/destination.txt");

        OperationResult<String> result = tools.movePath(source.toString(), destination.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.exists(source)).isFalse();
        assertThat(Files.readString(destination)).isEqualTo("content");
    }

    @Test
    void movePath_failsWhenDestinationExists(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source.txt");
        Files.writeString(source, "content");
        Path destination = tempDir.resolve("destination.txt");
        Files.writeString(destination, "existing");

        OperationResult<String> result = tools.movePath(source.toString(), destination.toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.ALREADY_EXISTS);
    }

    @Test
    void copyPath_copiesFile(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source.txt");
        Files.writeString(source, "content");
        Path destination = tempDir.resolve("destination.txt");

        OperationResult<String> result = tools.copyPath(source.toString(), destination.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.readString(source)).isEqualTo("content");
        assertThat(Files.readString(destination)).isEqualTo("content");
    }

    @Test
    void copyPath_copiesDirectoryRecursively(@TempDir Path tempDir) throws IOException {
        Path sourceDir = tempDir.resolve("sourceDir");
        Files.createDirectory(sourceDir);
        Files.createDirectory(sourceDir.resolve("nested"));
        Files.writeString(sourceDir.resolve("nested/file.txt"), "abc");
        Path destDir = tempDir.resolve("destDir");

        OperationResult<String> result = tools.copyPath(sourceDir.toString(), destDir.toString());

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        assertThat(Files.readString(destDir.resolve("nested/file.txt"))).isEqualTo("abc");
        assertThat(Files.exists(sourceDir.resolve("nested/file.txt"))).isTrue();
    }

    @Test
    void copyPath_failsWhenDestinationExists(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source.txt");
        Files.writeString(source, "content");
        Path destination = tempDir.resolve("destination.txt");
        Files.writeString(destination, "existing");

        OperationResult<String> result = tools.copyPath(source.toString(), destination.toString());

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<String>) result).errorType()).isEqualTo(ErrorType.ALREADY_EXISTS);
    }
}
