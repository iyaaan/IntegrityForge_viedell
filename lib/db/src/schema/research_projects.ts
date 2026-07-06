import { pgTable, text, serial, timestamp, jsonb } from "drizzle-orm/pg-core";
import { createInsertSchema } from "drizzle-zod";
import { z } from "zod/v4";

export const researchProjectsTable = pgTable("research_projects", {
  id: serial("id").primaryKey(),
  clerkId: text("clerk_id"),
  projectName: text("project_name").notNull(),
  papers: jsonb("papers").notNull().$type<Array<{
    id: string;
    filename?: string;
    title: string;
    abstract: string;
    year?: number;
  }>>(),
  sharedKnowledge: jsonb("shared_knowledge").notNull().$type<{
    metadata: Array<{ paperId: string; title: string; filename?: string; year: number }>;
    publicationTimeline: Array<{ year: number; papers: string[] }>;
    concepts: Array<{ paperId: string; list: string[] }>;
    methodologies: Array<{ paperId: string; list: string[] }>;
    claims: Array<{ paperId: string; list: Array<{ sentence: string; label: string }> }>;
    evidenceSignals: Array<{ paperId: string; list: Array<{ signal: string; sentence: string }> }>;
    limitations: Array<{ paperId: string; list: Array<{ sentence: string; cluster: string }> }>;
    futureDirections: Array<{ paperId: string; list: Array<{ sentence: string; direction: string }> }>;
    contributions: Array<{ paperId: string; list: string[] }>;
    keywords: Array<{ paperId: string; list: string[] }>;
    domainScores: Array<{ paperId: string; domain: string; score: number }>;
  }>(),
  analyses: jsonb("analyses").notNull().$type<Record<string, any>>(),
  analysisVersions: jsonb("analysis_versions").notNull().$type<Record<string, string>>(),
  diagnostics: jsonb("diagnostics").notNull().$type<{
    startedAt: string;
    finishedAt: string;
    durationMs: number;
    sharedKnowledgeDuration: number;
    analyzers: Record<string, {
      version: string;
      durationMs: number;
      success: boolean;
      cacheHit: boolean;
      error?: string;
    }>;
  }>(),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
});

export const insertResearchProjectSchema = createInsertSchema(researchProjectsTable).omit({
  id: true,
  createdAt: true,
});
export type InsertResearchProject = z.infer<typeof insertResearchProjectSchema>;
export type ResearchProject = typeof researchProjectsTable.$inferSelect;
