import { runResearchIntelligencePipeline } from "../api-server-old/src/lib/research_core/pipeline";
import * as fs from "fs";

try {
  const inputPath = process.argv[2];
  if (!inputPath) {
    console.error("Input path is required");
    process.exit(1);
  }
  const input = JSON.parse(fs.readFileSync(inputPath, "utf-8"));
  const result = runResearchIntelligencePipeline(input.papers, input.projectName);
  console.log(JSON.stringify(result));
} catch (err: any) {
  console.error(err?.message || err);
  process.exit(1);
}
