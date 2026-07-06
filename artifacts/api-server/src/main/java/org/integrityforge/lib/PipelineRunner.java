package org.integrityforge.lib;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public class PipelineRunner {
    private static final ObjectMapper mapper = new ObjectMapper();

    @SuppressWarnings("unchecked")
    public static Map<String, Object> runPipeline(String projectName, List<Map<String, Object>> papers) {
        try {
            File tempInputFile = File.createTempFile("pipeline-input-", ".json");
            tempInputFile.deleteOnExit();

            Map<String, Object> inputData = Map.of(
                "projectName", projectName != null ? projectName : "",
                "papers", papers
            );
            mapper.writeValue(tempInputFile, inputData);

            String scriptPath = "C:/Users/ardia/Downloads/Integrity-Forge-1/Integrity-Forge-1/artifacts/api-server/run_pipeline.ts";
            
            ProcessBuilder pb = new ProcessBuilder(
                "npx", "tsx", scriptPath, tempInputFile.getAbsolutePath()
            );
            pb.directory(new File("C:/Users/ardia/Downloads/Integrity-Forge-1/Integrity-Forge-1/artifacts/api-server"));
            
            Process process = pb.start();

            InputStream is = process.getInputStream();
            Map<String, Object> result = mapper.readValue(is, Map.class);

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("Pipeline process exited with non-zero code: " + exitCode);
            }

            tempInputFile.delete();
            return result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to run research pipeline", e);
        }
    }
}
