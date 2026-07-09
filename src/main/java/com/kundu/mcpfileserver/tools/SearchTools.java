package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import com.kundu.mcpfileserver.model.SearchMatch;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SearchTools {

    private static final int DEFAULT_MAX_RESULTS = 100;

    @Tool(description = "Recursively search a directory tree for files. Supports matching by filename glob "
            + "pattern (e.g. '*.java'), by literal substring found inside file contents, or both filters combined. "
            + "At least one of namePattern or contentQuery must be provided. Returns a list of matching file "
            + "paths; when searching by content, each match also includes the first matching line's number and "
            + "text.")
    public OperationResult<List<SearchMatch>> searchFiles(
            @ToolParam(description = "Root directory path to start the recursive search from") String rootPath,
            @ToolParam(description = "Glob pattern to match file names against (e.g. '*.txt'); omit to match all "
                    + "file names", required = false) String namePattern,
            @ToolParam(description = "Case-sensitive substring to search for within file contents; omit to skip "
                    + "content search", required = false) String contentQuery,
            @ToolParam(description = "Maximum number of matches to return before stopping the search; defaults to "
                    + "100 if not specified", required = false) Integer maxResults) {
        Path root = Paths.get(rootPath);
        if (!Files.exists(root)) {
            return OperationResult.failure(ErrorType.NOT_FOUND, "Root path does not exist", rootPath);
        }
        if (!Files.isDirectory(root)) {
            return OperationResult.failure(ErrorType.NOT_A_DIRECTORY, "Root path is not a directory", rootPath);
        }
        boolean hasNamePattern = namePattern != null && !namePattern.isBlank();
        boolean hasContentQuery = contentQuery != null && !contentQuery.isBlank();
        if (!hasNamePattern && !hasContentQuery) {
            return OperationResult.failure(ErrorType.INVALID_ARGUMENT,
                    "At least one of namePattern or contentQuery must be provided", rootPath);
        }

        int limit = maxResults != null && maxResults > 0 ? maxResults : DEFAULT_MAX_RESULTS;
        PathMatcher nameMatcher = hasNamePattern
                ? FileSystems.getDefault().getPathMatcher("glob:" + namePattern)
                : null;

        List<SearchMatch> matches = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (nameMatcher != null && !nameMatcher.matches(file.getFileName())) {
                        return FileVisitResult.CONTINUE;
                    }
                    if (!hasContentQuery) {
                        matches.add(new SearchMatch(file.toString(), null, null));
                    } else {
                        findFirstMatchingLine(file, contentQuery)
                                .ifPresent(matchedLine -> matches.add(new SearchMatch(
                                        file.toString(), matchedLine.lineNumber(), matchedLine.text())));
                    }
                    return matches.size() >= limit ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            return OperationResult.failure(ErrorType.IO_ERROR, e.getMessage(), rootPath);
        } catch (SecurityException e) {
            return OperationResult.failure(ErrorType.PERMISSION_DENIED, e.getMessage(), rootPath);
        }

        return OperationResult.success(matches);
    }

    private Optional<MatchedLine> findFirstMatchingLine(Path file, String contentQuery) {
        try (var lines = Files.lines(file)) {
            int[] lineNumber = { 0 };
            return lines.peek(l -> lineNumber[0]++)
                    .filter(line -> line.contains(contentQuery))
                    .findFirst()
                    .map(line -> new MatchedLine(lineNumber[0], line));
        } catch (IOException e) {
            // Not a readable text file (binary content or decoding error) - skip silently.
            return Optional.empty();
        } catch (UncheckedIOException e) {
            return Optional.empty();
        }
    }

    private record MatchedLine(int lineNumber, String text) {
    }
}
