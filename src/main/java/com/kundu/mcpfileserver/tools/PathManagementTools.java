package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.CopyOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Comparator;

@Service
public class PathManagementTools {

    @Tool(description = "Delete a file or directory at the given path. If the path is a non-empty directory, it is "
            + "only deleted when recursive=true; otherwise the operation fails with a clear error rather than "
            + "silently deleting unintended contents.")
    public OperationResult<String> deletePath(
            @ToolParam(description = "Path of the file or directory to delete") String path,
            @ToolParam(description = "Required to be true to delete a non-empty directory and all of its "
                    + "contents; ignored for files or empty directories", required = false) Boolean recursive) {
        Path p = Paths.get(path);
        try {
            if (!Files.exists(p)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "Path does not exist", path);
            }
            if (Files.isDirectory(p) && isNonEmptyDirectory(p) && !Boolean.TRUE.equals(recursive)) {
                return OperationResult.failure(ErrorType.DIRECTORY_NOT_EMPTY,
                        "Directory is not empty; pass recursive=true to delete it and all of its contents", path);
            }
            if (Files.isDirectory(p)) {
                deleteRecursively(p);
            } else {
                Files.delete(p);
            }
            return OperationResult.success("Deleted: " + path);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), path);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), path);
        }
    }

    @Tool(description = "Move or rename a file or directory from sourcePath to destinationPath. Fails if "
            + "destinationPath already exists.")
    public OperationResult<String> movePath(
            @ToolParam(description = "Path of the existing file or directory to move") String sourcePath,
            @ToolParam(description = "Target path to move/rename the file or directory to") String destinationPath) {
        Path source = Paths.get(sourcePath);
        Path destination = Paths.get(destinationPath);
        try {
            if (!Files.exists(source)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "Source path does not exist", sourcePath);
            }
            if (Files.exists(destination)) {
                return OperationResult.failure(ErrorType.ALREADY_EXISTS, "Destination path already exists",
                        destinationPath);
            }
            Path parent = destination.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.move(source, destination);
            return OperationResult.success("Moved " + sourcePath + " to " + destinationPath);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), sourcePath);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), sourcePath);
        }
    }

    @Tool(description = "Copy a file or directory from sourcePath to destinationPath. If sourcePath is a "
            + "directory, its entire contents are copied recursively. Fails if destinationPath already exists.")
    public OperationResult<String> copyPath(
            @ToolParam(description = "Path of the existing file or directory to copy") String sourcePath,
            @ToolParam(description = "Target path to copy the file or directory to") String destinationPath) {
        Path source = Paths.get(sourcePath);
        Path destination = Paths.get(destinationPath);
        try {
            if (!Files.exists(source)) {
                return OperationResult.failure(ErrorType.NOT_FOUND, "Source path does not exist", sourcePath);
            }
            if (Files.exists(destination)) {
                return OperationResult.failure(ErrorType.ALREADY_EXISTS, "Destination path already exists",
                        destinationPath);
            }
            if (Files.isDirectory(source)) {
                copyRecursively(source, destination);
            } else {
                Path parent = destination.toAbsolutePath().getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.copy(source, destination, StandardCopyOption.COPY_ATTRIBUTES);
            }
            return OperationResult.success("Copied " + sourcePath + " to " + destinationPath);
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), sourcePath);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), sourcePath);
        }
    }

    private boolean isNonEmptyDirectory(Path dir) throws IOException {
        try (var stream = Files.list(dir)) {
            return stream.findAny().isPresent();
        }
    }

    private void deleteRecursively(Path root) throws IOException {
        try (var stream = Files.walk(root)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    private void copyRecursively(Path source, Path destination) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(destination.resolve(source.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                CopyOption[] options = { StandardCopyOption.COPY_ATTRIBUTES };
                Files.copy(file, destination.resolve(source.relativize(file)), options);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
