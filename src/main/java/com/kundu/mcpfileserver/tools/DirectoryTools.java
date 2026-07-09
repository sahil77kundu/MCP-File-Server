package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.FileEntry;
import com.kundu.mcpfileserver.model.OperationResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class DirectoryTools {

    @Tool(description = "List the entries (files and subdirectories) of a directory, including name, type, size in "
            + "bytes, and last modified timestamp for each entry. Does not recurse into subdirectories.")
    public OperationResult<List<FileEntry>> listDirectory(
            @ToolParam(description = "Path of the directory to list") String path) {
        Path dir = Paths.get(path);
        try {
            if (!Files.exists(dir)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "Directory does not exist", path);
            }
            if (!Files.isDirectory(dir)) {
                return OperationResult.failure(ErrorType.NOT_A_DIRECTORY, "Path is not a directory", path);
            }
            List<FileEntry> entries = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path entry : stream) {
                    entries.add(toFileEntry(entry));
                }
            }
            return OperationResult.success(entries);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }

    @Tool(description = "Create a directory at the given path, including any necessary but nonexistent parent "
            + "directories. Succeeds without error if the directory already exists.")
    public OperationResult<String> createDirectory(
            @ToolParam(description = "Path of the directory to create") String path) {
        Path dir = Paths.get(path);
        try {
            if (Files.exists(dir) && !Files.isDirectory(dir)) {
                return OperationResult.failure(ErrorType.NOT_A_DIRECTORY,
                        "Path already exists and is a file, not a directory", path);
            }
            Files.createDirectories(dir);
            return OperationResult.success("Directory created: " + path);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }

    private FileEntry toFileEntry(Path entry) throws IOException {
        boolean isDirectory = Files.isDirectory(entry);
        long size = isDirectory ? 0L : Files.size(entry);
        FileTime lastModified = Files.getLastModifiedTime(entry);
        return new FileEntry(
                entry.getFileName().toString(),
                entry.toString(),
                isDirectory,
                size,
                DateTimeFormatter.ISO_INSTANT.format(lastModified.toInstant()));
    }
}
