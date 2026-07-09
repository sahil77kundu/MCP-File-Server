package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Service
public class FileReadWriteTools {

    @Tool(description = "Read the full text contents of a file at the given path. Returns the file content as a "
            + "UTF-8 string, or an error result if the file does not exist, is a directory, or cannot be read.")
    public OperationResult<String> readFile(
            @ToolParam(description = "Absolute or relative file system path to the file to read") String path) {
        Path p = Paths.get(path);
        try {
            if (!Files.exists(p)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "File does not exist", path);
            }
            if (Files.isDirectory(p)) {
                return OperationResult.failure(ErrorType.NOT_A_FILE, "Path is a directory, not a file", path);
            }
            if (!Files.isReadable(p)) {
                return OperationResult.failure(ErrorType.PERMISSION_DENIED, "File is not readable", path);
            }
            return OperationResult.success(Files.readString(p));
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }

    @Tool(description = "Write text content to a file at the given path. Creates the file (and any missing parent "
            + "directories) if it does not exist. If append is true, content is added to the end of the existing "
            + "file; otherwise the file is overwritten.")
    public OperationResult<String> writeFile(
            @ToolParam(description = "Absolute or relative file system path to write to") String path,
            @ToolParam(description = "Text content to write to the file") String content,
            @ToolParam(description = "If true, append content to the end of the file instead of overwriting it",
                    required = false) Boolean append) {
        Path p = Paths.get(path);
        try {
            if (Files.exists(p) && Files.isDirectory(p)) {
                return OperationResult.failure(ErrorType.NOT_A_FILE, "Path is a directory, not a file", path);
            }
            Path parent = p.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            boolean shouldAppend = Boolean.TRUE.equals(append);
            if (shouldAppend) {
                Files.writeString(p, content, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.writeString(p, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            return OperationResult.success("Wrote " + content.length() + " characters to " + path);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }
}
