package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.FileMetadata;
import com.kundu.mcpfileserver.model.OperationResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.format.DateTimeFormatter;

@Service
public class MetadataTools {

    @Tool(description = "Retrieve metadata about a file or directory: size in bytes, last modified time, whether "
            + "it is a directory, and whether it is readable, writable, and executable by this process.")
    public OperationResult<FileMetadata> getMetadata(
            @ToolParam(description = "Path of the file or directory to inspect") String path) {
        Path p = Paths.get(path);
        try {
            if (!Files.exists(p)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "Path does not exist", path);
            }
            boolean isDirectory = Files.isDirectory(p);
            long size = isDirectory ? 0L : Files.size(p);
            FileTime lastModified = Files.getLastModifiedTime(p);
            FileMetadata metadata = new FileMetadata(
                    p.toString(),
                    size,
                    DateTimeFormatter.ISO_INSTANT.format(lastModified.toInstant()),
                    isDirectory,
                    Files.isReadable(p),
                    Files.isWritable(p),
                    Files.isExecutable(p));
            return OperationResult.success(metadata);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }
}
