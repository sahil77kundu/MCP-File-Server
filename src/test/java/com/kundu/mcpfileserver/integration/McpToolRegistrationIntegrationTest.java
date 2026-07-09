package com.kundu.mcpfileserver.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kundu.mcpfileserver.McpFileServerApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = McpFileServerApplication.class, properties = "spring.ai.mcp.server.stdio=false")
class McpToolRegistrationIntegrationTest {

    @Autowired
    private ToolCallbackProvider toolCallbackProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void allNineToolsAreRegistered() {
        List<String> toolNames = Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .map(tc -> tc.getToolDefinition().name())
                .toList();

        assertThat(toolNames).containsExactlyInAnyOrder(
                "readFile", "writeFile", "listDirectory", "createDirectory",
                "deletePath", "movePath", "copyPath", "searchFiles", "getMetadata");
    }

    @Test
    void readFileToolIsInvokableThroughCallback(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("x.txt");
        Files.writeString(file, "abc");

        ToolCallback callback = findCallback("readFile");
        String argsJson = toJson(Map.of("path", file.toString()));

        String result = callback.call(argsJson);

        assertThat(result).contains("abc");
    }

    private ToolCallback findCallback(String name) {
        return Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .filter(tc -> tc.getToolDefinition().name().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private String toJson(Map<String, Object> args) {
        try {
            return objectMapper.writeValueAsString(args);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
