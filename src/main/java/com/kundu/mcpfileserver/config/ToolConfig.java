package com.kundu.mcpfileserver.config;

import com.kundu.mcpfileserver.tools.DirectoryTools;
import com.kundu.mcpfileserver.tools.FileReadWriteTools;
import com.kundu.mcpfileserver.tools.MetadataTools;
import com.kundu.mcpfileserver.tools.PathManagementTools;
import com.kundu.mcpfileserver.tools.SearchTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolConfig {

    @Bean
    public ToolCallbackProvider fileServerTools(
            FileReadWriteTools fileReadWriteTools,
            DirectoryTools directoryTools,
            PathManagementTools pathManagementTools,
            SearchTools searchTools,
            MetadataTools metadataTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(fileReadWriteTools, directoryTools, pathManagementTools, searchTools, metadataTools)
                .build();
    }
}
