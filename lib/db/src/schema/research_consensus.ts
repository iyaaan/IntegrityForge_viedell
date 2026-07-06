import { pgTable, text, serial, timestamp, jsonb } from "drizzle-orm/pg-core";
import { createInsertSchema } from "drizzle-zod";
import { z } from "zod/v4";

export const researchConsensusTable = pgTable("research_consensus", {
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
  analysis: jsonb("analysis").notNull().$type<{
    consensus: Array<{
      concept: string;
      supportingPapers: string[];
      evidenceSnippets: string[];
      count: number;
    }>;
    divergence: Array<{
      concept: string;
      paperATitle: string;
      claimA: string;
      paperBTitle: string;
      claimB: string;
      reason: string;
    }>;
    trends: Array<{
      year: number;
      papers: string[];
      description: string;
    }>;
    methodologies: Array<{
      methodology: string;
      count: number;
      contributingPapers: string[];
    }>;
    concepts: Array<{
      concept: string;
      count: number;
      contributingPapers: string[];
    }>;
    limitations: Array<{
      limitation: string;
      count: number;
      contributingPapers: string[];
      evidenceSnippets: string[];
    }>;
    futureDirections: Array<{
      direction: string;
      count: number;
      contributingPapers: string[];
      evidenceSnippets: string[];
    }>;
    maturity: {
      level: "Emerging" | "Growing" | "Mature";
      score: number;
      reasons: string[];
    };
    summary: string;
  }>(),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
});

export const insertResearchConsensusSchema = createInsertSchema(researchConsensusTable).omit({
  id: true,
  createdAt: true,
});
export type InsertResearchConsensus = z.infer<typeof insertResearchConsensusSchema>;
export type ResearchConsensus = typeof researchConsensusTable.$inferSelect;
