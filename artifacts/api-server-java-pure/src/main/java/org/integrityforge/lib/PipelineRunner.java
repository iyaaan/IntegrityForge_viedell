package org.integrityforge.lib;

import java.util.List;
import java.util.Map;
import org.integrityforge.lib.analysis.JavaPipelineRunner;

public class PipelineRunner {

    public static Map<String, Object> runPipeline(String projectName, List<Map<String, Object>> papers) {
        // Natively run the complete pipeline in pure Java without spawning Node.js
        return JavaPipelineRunner.runPipeline(projectName, papers);
    }
}
