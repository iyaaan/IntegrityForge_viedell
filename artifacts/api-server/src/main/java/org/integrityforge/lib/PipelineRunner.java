package org.integrityforge.lib;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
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
                "C:/Program Files/nodejs/npx.cmd", "tsx", scriptPath, tempInputFile.getAbsolutePath()
            );
            pb.directory(new File("C:/Users/ardia/Downloads/Integrity-Forge-1/Integrity-Forge-1/artifacts/api-server"));
            // Keep stderr separate so we only parse stdout as JSON
            pb.redirectErrorStream(false);

            Process process = pb.start();

            // Read all stdout lines, skip npm warning lines, find the JSON line
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                // Skip npm/npx warning/info lines
                if (trimmed.startsWith("npm ") || trimmed.startsWith("npx ") || trimmed.isEmpty()) {
                    continue;
                }
                jsonBuilder.append(trimmed);
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("Pipeline process exited with non-zero code: " + exitCode);
            }

            String jsonOutput = jsonBuilder.toString();
            if (jsonOutput.isEmpty()) {
                throw new RuntimeException("Pipeline produced no output");
            }

            Map<String, Object> result = mapper.readValue(jsonOutput, Map.class);
            tempInputFile.delete();
            return result;

        } catch (Exception e) {
            throw new RuntimeException("Failed to run research pipeline", e);
        }
    }
}
