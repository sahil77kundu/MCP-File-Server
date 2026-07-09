package com.kundu.mcpfileserver.tools;

import com.kundu.mcpfileserver.model.ErrorType;
import com.kundu.mcpfileserver.model.OperationResult;
import com.kundu.mcpfileserver.model.SearchMatch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchToolsTest {

    private final SearchTools tools = new SearchTools();

    @Test
    void searchFiles_matchesByNamePatternOnly(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("a.txt"), "irrelevant");
        Files.writeString(tempDir.resolve("b.java"), "irrelevant");
        Files.createDirectory(tempDir.resolve("sub"));
        Files.writeString(tempDir.resolve("sub/c.txt"), "irrelevant");

        OperationResult<List<SearchMatch>> result = tools.searchFiles(tempDir.toString(), "*.txt", null, null);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        List<SearchMatch> matches = ((OperationResult.Success<List<SearchMatch>>) result).data();
        assertThat(matches).hasSize(2);
        assertThat(matches).allSatisfy(m -> assertThat(m.path()).endsWith(".txt"));
    }

    @Test
    void searchFiles_matchesByContentQueryOnly(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("a.txt"), "line one\ntarget line\nline three");
        Files.writeString(tempDir.resolve("b.txt"), "no match here");

        OperationResult<List<SearchMatch>> result = tools.searchFiles(tempDir.toString(), null, "target", null);

        assertThat(result).isInstanceOf(OperationResult.Success.class);
        List<SearchMatch> matches = ((OperationResult.Success<List<SearchMatch>>) result).data();
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).lineNumber()).isEqualTo(2);
        assertThat(matches.get(0).matchedLine()).isEqualTo("target line");
    }

    @Test
    void searchFiles_combinesNameAndContentFilters(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("a.txt"), "target");
        Files.writeString(tempDir.resolve("a.java"), "target");

        OperationResult<List<SearchMatch>> result = tools.searchFiles(tempDir.toString(), "*.txt", "target", null);

        List<SearchMatch> matches = ((OperationResult.Success<List<SearchMatch>>) result).data();
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).path()).endsWith("a.txt");
    }

    @Test
    void searchFiles_requiresAtLeastOneFilter(@TempDir Path tempDir) {
        OperationResult<List<SearchMatch>> result = tools.searchFiles(tempDir.toString(), null, null, null);

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<List<SearchMatch>>) result).errorType())
                .isEqualTo(ErrorType.INVALID_ARGUMENT);
    }

    @Test
    void searchFiles_respectsMaxResults(@TempDir Path tempDir) throws IOException {
        for (int i = 0; i < 5; i++) {
            Files.writeString(tempDir.resolve("file" + i + ".txt"), "x");
        }

        OperationResult<List<SearchMatch>> result = tools.searchFiles(tempDir.toString(), "*.txt", null, 2);

        List<SearchMatch> matches = ((OperationResult.Success<List<SearchMatch>>) result).data();
        assertThat(matches).hasSize(2);
    }

    @Test
    void searchFiles_returnsNotFoundForMissingRoot(@TempDir Path tempDir) {
        OperationResult<List<SearchMatch>> result =
                tools.searchFiles(tempDir.resolve("missing").toString(), "*.txt", null, null);

        assertThat(result).isInstanceOf(OperationResult.Failure.class);
        assertThat(((OperationResult.Failure<List<SearchMatch>>) result).errorType()).isEqualTo(ErrorType.NOT_FOUND);
    }
}
