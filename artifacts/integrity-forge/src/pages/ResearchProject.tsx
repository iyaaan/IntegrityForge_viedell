import { useState, useMemo } from "react";
import { AppLayout } from "@/components/layout/AppLayout";
import {
  useListResearchProjects,
  useCreateResearchProject,
  useDeleteResearchProject,
  getListResearchProjectsQueryKey,
} from "@workspace/api-client-react";
import { Card, CardContent, CardDescription, CardHeader, CardTitle, CardFooter } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { useQueryClient } from "@tanstack/react-query";
import { useToast } from "@/hooks/use-toast";
import { Badge } from "@/components/ui/badge";
import { Progress } from "@/components/ui/progress";
import {
  BookOpen,
  Plus,
  Trash2,
  FileText,
  TrendingUp,
  GitBranch,
  Layers,
  ArrowRight,
  ChevronRight,
  Brain,
  History,
  Network,
  Zap,
  CheckCircle2,
  AlertTriangle,
  Lightbulb,
  Award,
  Globe,
  Sparkles,
  FlaskConical,
  BarChart3,
  Cpu,
  Calendar,
  Clock,
  ShieldCheck,
  AlertCircle,
  Filter,
  Target,
  Activity,
} from "lucide-react";

// ──────────────────────────────────────────────────────────────────────────────
// Types
// ──────────────────────────────────────────────────────────────────────────────

interface Paper {
  id?: string;
  filename?: string;
  title: string;
  abstract: string;
  year?: number;
}

// ──────────────────────────────────────────────────────────────────────────────
// Helper: Tab metadata derived from analyzer registry keys
// ──────────────────────────────────────────────────────────────────────────────

const ANALYZER_TABS: Array<{
  key: string;
  label: string;
  icon: React.ReactNode;
  description: string;
}> = [
  {
    key: "gapAnalysis",
    label: "Research Gaps",
    icon: <Target className="h-4 w-4" />,
    description: "Detected literature gaps, topic coverage, and research opportunities",
  },
  {
    key: "academicInsights",
    label: "Academic Insights",
    icon: <Brain className="h-4 w-4" />,
    description: "Claim networks, reliability signals, and timeline evolution",
  },
  {
    key: "researchConsensus",
    label: "Consensus Engine",
    icon: <Network className="h-4 w-4" />,
    description: "Corpus-level consensus, divergences, trends, and maturity assessment",
  },
];

// ──────────────────────────────────────────────────────────────────────────────
// Utility: badge colour for gap severity
// ──────────────────────────────────────────────────────────────────────────────

function gapSeverityBadge(severity: string) {
  switch (severity?.toLowerCase()) {
    case "critical": return "destructive";
    case "moderate": return "default";
    default: return "secondary";
  }
}

// ──────────────────────────────────────────────────────────────────────────────
// Sub-Panel: Research Gap Finder results
// ──────────────────────────────────────────────────────────────────────────────

function GapAnalysisPanel({ analysis }: { analysis: any }) {
  if (!analysis || analysis.error) {
    return (
      <div className="flex items-center gap-3 p-6 border rounded-lg text-sm text-muted-foreground bg-card italic">
        <AlertCircle className="h-4 w-4 text-amber-500 shrink-0" />
        {analysis?.details || "Gap analysis data unavailable for this project."}
      </div>
    );
  }

  const topics: any[] = analysis.topics ?? [];
  const gaps: any[] = analysis.gaps ?? [];
  const trends: any[] = analysis.trends ?? [];

  return (
    <div className="space-y-6">
      {/* Summary stat row */}
      <div className="grid grid-cols-3 gap-4">
        {[
          { label: "Topics Detected", value: topics.length, icon: <Layers className="h-5 w-5 text-blue-500" /> },
          { label: "Research Gaps", value: gaps.length, icon: <Target className="h-5 w-5 text-red-500" /> },
          { label: "Emerging Trends", value: trends.length, icon: <TrendingUp className="h-5 w-5 text-emerald-500" /> },
        ].map(s => (
          <Card key={s.label} className="bg-accent/10">
            <CardContent className="p-4 flex items-center gap-3">
              {s.icon}
              <div>
                <p className="text-2xl font-bold">{s.value}</p>
                <p className="text-xs text-muted-foreground">{s.label}</p>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Topics */}
      {topics.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <Layers className="h-3.5 w-3.5" /> Topic Coverage Map
          </h3>
          <div className="grid grid-cols-1 gap-3">
            {topics.map((t, idx) => (
              <div key={idx} className="p-4 border rounded-lg bg-card space-y-2">
                <div className="flex items-center justify-between">
                  <span className="font-semibold text-sm">{t.name}</span>
                  <Badge variant="secondary">{t.paperCount ?? t.count ?? 0} papers</Badge>
                </div>
                {(t.coverageScore !== undefined || t.coverage !== undefined) && (
                  <div className="space-y-1">
                    <div className="flex justify-between text-xs text-muted-foreground">
                      <span>Coverage</span>
                      <span>{Math.round((t.coverageScore ?? t.coverage ?? 0) * 100)}%</span>
                    </div>
                    <Progress value={(t.coverageScore ?? t.coverage ?? 0) * 100} className="h-1.5" />
                  </div>
                )}
                {t.keywords && t.keywords.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {t.keywords.map((kw: string, i: number) => (
                      <Badge key={i} variant="outline" className="text-[10px] font-normal">{kw}</Badge>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Gaps */}
      {gaps.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <AlertTriangle className="h-3.5 w-3.5" /> Identified Research Gaps
          </h3>
          <div className="space-y-3">
            {gaps.map((g, idx) => (
              <div key={idx} className="p-4 border rounded-lg bg-card space-y-2">
                <div className="flex items-start justify-between gap-3">
                  <span className="font-medium text-sm leading-snug">{g.description ?? g.gap}</span>
                  {g.severity && <Badge variant={gapSeverityBadge(g.severity) as any}>{g.severity}</Badge>}
                </div>
                {g.relatedTopics && g.relatedTopics.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {g.relatedTopics.map((rt: string, i: number) => (
                      <Badge key={i} variant="outline" className="text-[10px] font-normal">{rt}</Badge>
                    ))}
                  </div>
                )}
                {g.recommendation && (
                  <p className="text-xs text-muted-foreground italic border-l-2 border-primary/30 pl-2">{g.recommendation}</p>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Trends */}
      {trends.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <TrendingUp className="h-3.5 w-3.5" /> Emerging Trends
          </h3>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {trends.map((t, idx) => (
              <div key={idx} className="p-3 border rounded-lg bg-accent/10 text-sm">
                <div className="flex items-center justify-between">
                  <span className="font-medium">{t.trend ?? t.name}</span>
                  {t.momentum && <Badge variant="secondary">{t.momentum}</Badge>}
                </div>
                {t.description && <p className="text-xs text-muted-foreground mt-1">{t.description}</p>}
              </div>
            ))}
          </div>
        </div>
      )}

      {topics.length === 0 && gaps.length === 0 && trends.length === 0 && (
        <div className="text-sm text-muted-foreground italic text-center p-8 border rounded-lg bg-card">
          No gap analysis results found. Try adding more papers with richer abstracts.
        </div>
      )}
    </div>
  );
}

// ──────────────────────────────────────────────────────────────────────────────
// Sub-Panel: Academic Insight Analyzer results
// ──────────────────────────────────────────────────────────────────────────────

function AcademicInsightsPanel({ analysis }: { analysis: any }) {
  if (!analysis || analysis.error) {
    return (
      <div className="flex items-center gap-3 p-6 border rounded-lg text-sm text-muted-foreground bg-card italic">
        <AlertCircle className="h-4 w-4 text-amber-500 shrink-0" />
        {analysis?.details || "Academic insight data unavailable for this project."}
      </div>
    );
  }

  const reliability: any[] = analysis.reliability ?? [];
  const claimNetwork = analysis.claimNetwork ?? { nodes: [], edges: [] };
  const timeline: any[] = analysis.timeline ?? [];
  const rankedConcepts: any[] = analysis.rankedConcepts ?? [];

  return (
    <div className="space-y-6">
      {/* Stats */}
      <div className="grid grid-cols-4 gap-4">
        {[
          { label: "Papers Scored", value: reliability.length, icon: <ShieldCheck className="h-5 w-5 text-blue-500" /> },
          { label: "Claims Mapped", value: claimNetwork.nodes.length, icon: <Brain className="h-5 w-5 text-violet-500" /> },
          { label: "Graph Edges", value: claimNetwork.edges.length, icon: <Network className="h-5 w-5 text-emerald-500" /> },
          { label: "Timeline Points", value: timeline.length, icon: <History className="h-5 w-5 text-amber-500" /> },
        ].map(s => (
          <Card key={s.label} className="bg-accent/10">
            <CardContent className="p-4 flex items-center gap-3">
              {s.icon}
              <div>
                <p className="text-2xl font-bold">{s.value}</p>
                <p className="text-xs text-muted-foreground">{s.label}</p>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Reliability Scores */}
      {reliability.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <ShieldCheck className="h-3.5 w-3.5" /> Reliability Scores
          </h3>
          <div className="space-y-3">
            {reliability.map((r, idx) => {
              const score = r.score ?? r.reliabilityScore ?? 0;
              return (
                <div key={idx} className="p-4 border rounded-lg bg-card space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-medium text-sm truncate max-w-[70%]">{r.paperTitle ?? r.title}</span>
                    <Badge variant={score >= 70 ? "default" : score >= 40 ? "secondary" : "destructive"}>
                      {score}%
                    </Badge>
                  </div>
                  <Progress value={score} className="h-1.5" />
                  {r.signals && r.signals.length > 0 && (
                    <div className="flex flex-wrap gap-1.5">
                      {r.signals.map((sig: string, si: number) => (
                        <Badge key={si} variant="outline" className="text-[10px]">{sig}</Badge>
                      ))}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Ranked Concepts */}
      {rankedConcepts.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <Award className="h-3.5 w-3.5" /> Top Concepts by Paper Frequency
          </h3>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
            {rankedConcepts.slice(0, 12).map((c, idx) => (
              <div key={idx} className="flex items-center justify-between p-2 border rounded-lg bg-accent/10 text-sm">
                <div className="flex items-center gap-2">
                  <span className="text-muted-foreground font-mono text-xs w-5 text-right">{idx + 1}.</span>
                  <span className="font-medium">{c.concept ?? c.label}</span>
                </div>
                <Badge variant="secondary" className="text-xs">{c.count ?? c.frequency} papers</Badge>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Claim Network */}
      {claimNetwork.nodes.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <Brain className="h-3.5 w-3.5" /> Claim Network
          </h3>
          <div className="grid grid-cols-1 gap-2">
            {claimNetwork.nodes.map((node: any, idx: number) => (
              <div key={idx} className="p-3 border rounded-lg bg-accent/10 flex items-center justify-between text-xs">
                <div className="space-y-0.5">
                  <span className="font-mono text-muted-foreground uppercase text-[10px]">{node.id}</span>
                  <p className="font-medium text-foreground">"{node.label}"</p>
                  {node.paperTitle && <p className="text-muted-foreground italic">Paper: "{node.paperTitle}"</p>}
                </div>
                <Badge variant="outline">Claim</Badge>
              </div>
            ))}
          </div>

          {claimNetwork.edges.length > 0 && (
            <div className="space-y-2">
              <h4 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">Graph Edges</h4>
              <div className="space-y-2">
                {claimNetwork.edges.map((edge: any, idx: number) => {
                  const confidence = edge.confidence as number | undefined;
                  return (
                    <div key={idx} className="p-3 border rounded-lg bg-card space-y-2 text-xs">
                      <div className="flex items-center gap-2 justify-between">
                        <div className="flex items-center gap-2">
                          <span className="font-mono bg-muted px-1.5 py-0.5 rounded">{edge.sourceClaimId}</span>
                          <ArrowRight className="h-3 w-3 text-muted-foreground" />
                          <span className="font-mono bg-muted px-1.5 py-0.5 rounded">{edge.targetClaimId}</span>
                        </div>
                        <div className="flex items-center gap-2">
                          <Badge variant={
                            edge.type === "contradicts" ? "destructive" :
                            edge.type === "extends" ? "default" : "secondary"
                          }>
                            {(edge.semanticType ?? edge.type ?? "RELATED").toUpperCase()}
                          </Badge>
                          {confidence !== undefined && (
                            <span className="text-muted-foreground font-mono">{confidence}%</span>
                          )}
                        </div>
                      </div>
                      {edge.explanation && (
                        <p className="text-muted-foreground leading-relaxed bg-muted/50 rounded p-2">{edge.explanation}</p>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Timeline */}
      {timeline.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <History className="h-3.5 w-3.5" /> Research Timeline Evolution
          </h3>
          <div className="space-y-3">
            {timeline.map((entry: any, idx: number) => (
              <div key={idx} className="p-4 border-l-4 border-primary/40 pl-4 bg-card rounded-r-lg space-y-1">
                <div className="flex items-center gap-2">
                  <Calendar className="h-3.5 w-3.5 text-muted-foreground" />
                  <span className="font-semibold text-sm">{entry.year}</span>
                  {entry.shift && <Badge variant="secondary" className="text-[10px]">{entry.shift}</Badge>}
                </div>
                {entry.papers && (
                  <div className="flex flex-wrap gap-1.5">
                    {entry.papers.map((p: string, pi: number) => (
                      <Badge key={pi} variant="outline" className="text-[10px] font-normal">{p}</Badge>
                    ))}
                  </div>
                )}
                {entry.dominantConcepts && entry.dominantConcepts.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {entry.dominantConcepts.map((c: string, ci: number) => (
                      <span key={ci} className="text-xs text-muted-foreground bg-muted px-1.5 py-0.5 rounded">{c}</span>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

// ──────────────────────────────────────────────────────────────────────────────
// Sub-Panel: Research Consensus Engine results
// ──────────────────────────────────────────────────────────────────────────────

function ConsensusPanel({ analysis }: { analysis: any }) {
  if (!analysis || analysis.error) {
    return (
      <div className="flex items-center gap-3 p-6 border rounded-lg text-sm text-muted-foreground bg-card italic">
        <AlertCircle className="h-4 w-4 text-amber-500 shrink-0" />
        {analysis?.details || "Consensus analysis data unavailable for this project."}
      </div>
    );
  }

  const consensus: any[] = analysis.consensus ?? [];
  const divergence: any[] = analysis.divergence ?? [];
  const trends: any[] = analysis.trends ?? [];
  const methodologies: any[] = analysis.methodologies ?? [];
  const concepts: any[] = analysis.concepts ?? [];
  const limitations: any[] = analysis.limitations ?? [];
  const futureDirections: any[] = analysis.futureDirections ?? [];
  const maturity = analysis.maturity;
  const summary: string = analysis.summary ?? "";

  return (
    <div className="space-y-6">
      {/* Summary */}
      {summary && (
        <div className="p-4 border rounded-lg bg-primary/5 border-primary/20">
          <p className="text-sm text-foreground leading-relaxed">{summary}</p>
        </div>
      )}

      {/* Maturity */}
      {maturity && (
        <Card className="bg-accent/10">
          <CardContent className="p-5 flex items-center gap-5">
            <div className="text-center">
              <p className="text-3xl font-bold">{maturity.score}/100</p>
              <Badge className="mt-1" variant={maturity.level === "Mature" ? "default" : maturity.level === "Growing" ? "secondary" : "outline"}>
                {maturity.level}
              </Badge>
            </div>
            <div className="flex-1 space-y-2">
              <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">Field Maturity</p>
              <Progress value={maturity.score} className="h-2" />
              {maturity.reasons && maturity.reasons.length > 0 && (
                <ul className="space-y-0.5">
                  {maturity.reasons.map((r: string, i: number) => (
                    <li key={i} className="text-xs text-muted-foreground flex items-start gap-1.5">
                      <CheckCircle2 className="h-3 w-3 text-emerald-500 mt-0.5 shrink-0" /> {r}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </CardContent>
        </Card>
      )}

      {/* Stats row */}
      <div className="grid grid-cols-3 gap-4">
        {[
          { label: "Consensus Points", value: consensus.length, icon: <CheckCircle2 className="h-5 w-5 text-emerald-500" /> },
          { label: "Divergences", value: divergence.length, icon: <GitBranch className="h-5 w-5 text-amber-500" /> },
          { label: "Emerging Trends", value: trends.length, icon: <TrendingUp className="h-5 w-5 text-blue-500" /> },
        ].map(s => (
          <Card key={s.label} className="bg-accent/10">
            <CardContent className="p-4 flex items-center gap-3">
              {s.icon}
              <div>
                <p className="text-2xl font-bold">{s.value}</p>
                <p className="text-xs text-muted-foreground">{s.label}</p>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Consensus Points */}
      {consensus.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <CheckCircle2 className="h-3.5 w-3.5 text-emerald-500" /> Established Consensus
          </h3>
          <div className="space-y-3">
            {consensus.map((c, idx) => (
              <div key={idx} className="p-4 border rounded-lg bg-card space-y-2">
                <div className="flex items-start justify-between gap-3">
                  <p className="text-sm font-medium">{c.claim ?? c.statement}</p>
                  {c.strength && (
                    <Badge variant="secondary" className="shrink-0">
                      {Math.round((c.strength ?? 0) * 100)}% agreement
                    </Badge>
                  )}
                </div>
                {c.supportingPapers && c.supportingPapers.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {c.supportingPapers.map((p: string, pi: number) => (
                      <Badge key={pi} variant="outline" className="text-[10px]">{p}</Badge>
                    ))}
                  </div>
                )}
                {c.evidenceSnippets && c.evidenceSnippets.length > 0 && (
                  <details className="group">
                    <summary className="cursor-pointer text-xs text-muted-foreground hover:text-foreground transition-colors list-none flex items-center gap-1">
                      <ChevronRight className="h-3 w-3 group-open:rotate-90 transition-transform" /> Evidence
                    </summary>
                    <div className="mt-2 space-y-1 border-t pt-2">
                      {c.evidenceSnippets.map((e: string, ei: number) => (
                        <p key={ei} className="text-xs text-muted-foreground leading-relaxed">"{e}"</p>
                      ))}
                    </div>
                  </details>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Divergences */}
      {divergence.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <GitBranch className="h-3.5 w-3.5 text-amber-500" /> Research Divergences
          </h3>
          <div className="space-y-3">
            {divergence.map((d, idx) => (
              <div key={idx} className="p-4 border rounded-lg bg-card space-y-2">
                <p className="text-sm font-medium">{d.topic ?? d.description}</p>
                {d.positions && d.positions.length > 0 && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {d.positions.map((pos: any, pi: number) => (
                      <div key={pi} className="p-2 border rounded bg-accent/10 text-xs space-y-1">
                        <p className="font-medium">{pos.stance}</p>
                        {pos.papers && (
                          <div className="flex flex-wrap gap-1">
                            {pos.papers.map((p: string, ppi: number) => (
                              <Badge key={ppi} variant="outline" className="text-[10px]">{p}</Badge>
                            ))}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Methodologies */}
      {methodologies.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <FlaskConical className="h-3.5 w-3.5" /> Methodology Distribution
          </h3>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {methodologies.map((m, idx) => (
              <div key={idx} className="p-3 border rounded-lg bg-accent/10 space-y-1">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">{m.methodology ?? m.name}</span>
                  <Badge variant="secondary">{m.count} papers</Badge>
                </div>
                {m.contributingPapers && m.contributingPapers.length > 0 && (
                  <div className="flex flex-wrap gap-1">
                    {m.contributingPapers.map((p: string, pi: number) => (
                      <span key={pi} className="text-[10px] text-muted-foreground bg-muted px-1.5 py-0.5 rounded">{p}</span>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Limitations */}
      {limitations.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <AlertTriangle className="h-3.5 w-3.5 text-amber-500" /> Aggregated Limitations
          </h3>
          <div className="space-y-2">
            {limitations.map((l, idx) => (
              <div key={idx} className="p-3 border rounded-lg bg-card flex items-start justify-between gap-3">
                <p className="text-sm">{l.limitation ?? l.description}</p>
                <Badge variant="outline" className="shrink-0">{l.count ?? 1}×</Badge>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Future Directions */}
      {futureDirections.length > 0 && (
        <div className="space-y-3">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-2">
            <Lightbulb className="h-3.5 w-3.5 text-yellow-500" /> Future Research Directions
          </h3>
          <div className="space-y-2">
            {futureDirections.map((f, idx) => (
              <div key={idx} className="p-3 border rounded-lg bg-card flex items-start justify-between gap-3">
                <p className="text-sm">{f.direction ?? f.description}</p>
                <Badge variant="secondary" className="shrink-0">{f.count ?? 1}×</Badge>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

// ──────────────────────────────────────────────────────────────────────────────
// Diagnostics Panel
// ──────────────────────────────────────────────────────────────────────────────

function DiagnosticsPanel({ diagnostics }: { diagnostics: any }) {
  if (!diagnostics) return null;

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-3 gap-4">
        <div className="p-4 border rounded-lg bg-card">
          <p className="text-xs text-muted-foreground">Total Duration</p>
          <p className="text-xl font-bold">{diagnostics.durationMs}ms</p>
        </div>
        <div className="p-4 border rounded-lg bg-card">
          <p className="text-xs text-muted-foreground">SharedKnowledge Extraction</p>
          <p className="text-xl font-bold">{diagnostics.sharedKnowledgeDuration}ms</p>
        </div>
        <div className="p-4 border rounded-lg bg-card">
          <p className="text-xs text-muted-foreground">Analyzers Run</p>
          <p className="text-xl font-bold">{Object.keys(diagnostics.analyzers ?? {}).length}</p>
        </div>
      </div>

      {diagnostics.analyzers && (
        <div className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">Per-Analyzer Metrics</h3>
          {Object.entries(diagnostics.analyzers).map(([key, meta]: [string, any]) => (
            <div key={key} className="p-3 border rounded-lg bg-card flex items-center justify-between text-sm">
              <div className="flex items-center gap-3">
                {meta.success
                  ? <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                  : <AlertCircle className="h-4 w-4 text-red-500" />
                }
                <span className="font-mono">{key}</span>
                <Badge variant="outline" className="text-[10px]">v{meta.version}</Badge>
              </div>
              <div className="flex items-center gap-3 text-muted-foreground text-xs">
                <span className="flex items-center gap-1"><Clock className="h-3 w-3" />{meta.durationMs}ms</span>
                {meta.error && <span className="text-red-500">{meta.error}</span>}
              </div>
            </div>
          ))}
        </div>
      )}

      <div className="text-xs text-muted-foreground">
        <p>Started: {diagnostics.startedAt}</p>
        <p>Finished: {diagnostics.finishedAt}</p>
      </div>
    </div>
  );
}

// ──────────────────────────────────────────────────────────────────────────────
// Main Page
// ──────────────────────────────────────────────────────────────────────────────

export default function ResearchProject() {
  const { data: projects = [], isLoading: loadingProjects } = useListResearchProjects();
  const createProject = useCreateResearchProject();
  const deleteProject = useDeleteResearchProject();

  const queryClient = useQueryClient();
  const { toast } = useToast();

  // UI state
  const [selectedProjectId, setSelectedProjectId] = useState<string>("");
  const [newProjectOpen, setNewProjectOpen] = useState(false);
  const [newProjectName, setNewProjectName] = useState("");
  const [savedProjectName, setSavedProjectName] = useState("");

  // Paper form state
  const [paperTitle, setPaperTitle] = useState("");
  const [paperAbstract, setPaperAbstract] = useState("");
  const [paperFilename, setPaperFilename] = useState("");
  const [paperYear, setPaperYear] = useState<string>("");
  const [papersList, setPapersList] = useState<Paper[]>([]);

  // Active analyzer tab
  const [activeAnalyzerTab, setActiveAnalyzerTab] = useState<string>(ANALYZER_TABS[0].key);

  // Selected Project
  const selectedProject = projects.find(p => p.id.toString() === selectedProjectId);

  const analysesData: Record<string, any> = useMemo(() => {
    if (!selectedProject) return {};
    return (selectedProject.analyses as any) ?? {};
  }, [selectedProject]);

  const diagnostics = useMemo(() => {
    if (!selectedProject) return null;
    return (selectedProject.diagnostics as any) ?? null;
  }, [selectedProject]);

  const handleCreateProject = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newProjectName.trim()) return;
    setSavedProjectName(newProjectName.trim());
    setPapersList([]);
    setNewProjectName("");
    setNewProjectOpen(false);
    setSelectedProjectId("new-temp");
  };

  const handleAddPaper = (e: React.FormEvent) => {
    e.preventDefault();
    if (!paperTitle.trim() || !paperAbstract.trim()) return;
    const parsedYear = paperYear ? parseInt(paperYear, 10) : undefined;
    const newPaper: Paper = {
      title: paperTitle,
      abstract: paperAbstract,
      filename: paperFilename || `paper_${papersList.length + 1}.txt`,
      year: parsedYear && !isNaN(parsedYear) ? parsedYear : undefined,
    };
    setPapersList(prev => [...prev, newPaper]);
    setPaperTitle("");
    setPaperAbstract("");
    setPaperFilename("");
    setPaperYear("");
    toast({ title: "Paper added", description: `"${newPaper.title}" added to staging.` });
  };

  const handleRemovePaper = (idx: number) => {
    setPapersList(prev => prev.filter((_, i) => i !== idx));
  };

  const handleRunPipeline = async () => {
    if (papersList.length === 0) {
      toast({ title: "No papers", description: "Please add at least one paper first.", variant: "destructive" });
      return;
    }
    try {
      const name = savedProjectName || `Research Project — ${new Date().toLocaleDateString()}`;
      const payload = {
        projectName: name,
        papers: papersList.map(p => ({
          filename: p.filename,
          title: p.title,
          abstract: p.abstract,
          year: p.year,
        })),
      };
      const result = await createProject.mutateAsync({ data: payload });
      toast({ title: "Pipeline complete!", description: `${ANALYZER_TABS.length} analyzers ran successfully.` });
      queryClient.invalidateQueries({ queryKey: getListResearchProjectsQueryKey() });
      setSelectedProjectId(result.id.toString());
      setActiveAnalyzerTab(ANALYZER_TABS[0].key);
    } catch (err: any) {
      toast({ title: "Pipeline failed", description: err.message || "An error occurred.", variant: "destructive" });
    }
  };

  const handleDeleteProject = async (id: number) => {
    if (!confirm("Delete this research project and all its analyses?")) return;
    try {
      await deleteProject.mutateAsync({ id });
      toast({ title: "Project deleted" });
      queryClient.invalidateQueries({ queryKey: getListResearchProjectsQueryKey() });
      if (selectedProjectId === id.toString()) setSelectedProjectId("");
    } catch (err: any) {
      toast({ title: "Delete failed", description: err.message || "Failed to delete.", variant: "destructive" });
    }
  };

  return (
    <AppLayout
      title="Research Intelligence Platform"
      subtitle="Upload papers once — run all analyses through a unified pipeline."
      role="student"
    >
      <div className="grid grid-cols-1 lg:grid-cols-[320px,1fr] gap-6">

        {/* ── Left Sidebar: Project List ── */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold text-sm">Research Projects</h2>
            <Button size="sm" onClick={() => { setNewProjectOpen(true); setSelectedProjectId(""); }}>
              <Plus className="h-4 w-4 mr-1" /> New
            </Button>
          </div>

          {/* New project form */}
          {newProjectOpen && (
            <Card className="border-primary/40 bg-primary/5">
              <CardContent className="p-4">
                <form onSubmit={handleCreateProject} className="space-y-3">
                  <div className="space-y-1">
                    <Label htmlFor="proj-name" className="text-xs">Project Name</Label>
                    <Input
                      id="proj-name"
                      placeholder="e.g. AI in Education"
                      value={newProjectName}
                      onChange={e => setNewProjectName(e.target.value)}
                      className="h-8 text-sm"
                      autoFocus
                    />
                  </div>
                  <div className="flex gap-2">
                    <Button type="submit" size="sm" className="flex-1">Create</Button>
                    <Button type="button" size="sm" variant="ghost" onClick={() => setNewProjectOpen(false)}>Cancel</Button>
                  </div>
                </form>
              </CardContent>
            </Card>
          )}

          {/* Project list */}
          {loadingProjects ? (
            <div className="text-sm text-muted-foreground italic p-4">Loading projects…</div>
          ) : projects.length === 0 ? (
            <div className="text-sm text-muted-foreground italic p-6 border rounded-lg text-center bg-card">
              No research projects yet. Create one to start the unified pipeline.
            </div>
          ) : (
            <div className="space-y-2">
              {projects.map(p => (
                <div
                  key={p.id}
                  onClick={() => setSelectedProjectId(p.id.toString())}
                  className={`p-3 border rounded-lg cursor-pointer transition-all hover:border-primary/40 ${
                    selectedProjectId === p.id.toString() ? "border-primary bg-primary/5" : "bg-card"
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="space-y-0.5 min-w-0">
                      <p className="font-medium text-sm truncate">{p.projectName}</p>
                      <p className="text-xs text-muted-foreground">
                        {(p.papers as any[]).length} papers · {new Date(p.createdAt).toLocaleDateString()}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={e => { e.stopPropagation(); handleDeleteProject(p.id); }}
                      className="text-muted-foreground hover:text-destructive transition-colors shrink-0"
                      title="Delete project"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="flex flex-wrap gap-1 mt-2">
                    {ANALYZER_TABS.map(tab => {
                      const data = (p.analyses as any)?.[tab.key];
                      const ok = data && !data.error;
                      return (
                        <Badge key={tab.key} variant={ok ? "secondary" : "outline"} className="text-[10px] gap-1">
                          {tab.icon} {ok ? "✓" : "–"}
                        </Badge>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* ── Right Main Area ── */}
        <div className="space-y-4">

          {/* ── Paper upload staging (new project mode) ── */}
          {selectedProjectId === "new-temp" && (
            <div className="space-y-4">
              <Card>
                <CardHeader>
                  <CardTitle className="text-lg flex items-center gap-2">
                    <BookOpen className="h-5 w-5" /> Stage Papers for "{savedProjectName}"
                  </CardTitle>
                  <CardDescription>
                    Add all papers here. When ready, click "Run Pipeline" to extract SharedKnowledge and run all analyzers in one pass.
                  </CardDescription>
                </CardHeader>
                <CardContent>
                  <form onSubmit={handleAddPaper} className="space-y-3">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                      <div className="space-y-1">
                        <Label htmlFor="title" className="text-xs">Paper Title *</Label>
                        <Input id="title" placeholder="Enter paper title" value={paperTitle}
                          onChange={e => setPaperTitle(e.target.value)} className="h-8 text-sm" />
                      </div>
                      <div className="space-y-1">
                        <Label htmlFor="filename" className="text-xs">Filename (optional)</Label>
                        <Input id="filename" placeholder="paper.pdf" value={paperFilename}
                          onChange={e => setPaperFilename(e.target.value)} className="h-8 text-sm" />
                      </div>
                    </div>
                    <div className="space-y-1">
                      <Label htmlFor="year" className="text-xs">Publication Year (optional)</Label>
                      <Input id="year" type="number" placeholder="e.g. 2023" value={paperYear}
                        onChange={e => setPaperYear(e.target.value)} className="h-8 text-sm w-36" />
                    </div>
                    <div className="space-y-1">
                      <Label htmlFor="abstract" className="text-xs">Abstract *</Label>
                      <Textarea id="abstract" placeholder="Paste the paper abstract here…" value={paperAbstract}
                        onChange={e => setPaperAbstract(e.target.value)} rows={4} className="text-sm resize-none" />
                    </div>
                    <Button type="submit" size="sm" variant="outline">
                      <Plus className="h-4 w-4 mr-1" /> Add Paper
                    </Button>
                  </form>
                </CardContent>
              </Card>

              {/* Staged papers list */}
              {papersList.length > 0 && (
                <Card>
                  <CardHeader>
                    <CardTitle className="text-sm">Staged Papers ({papersList.length})</CardTitle>
                  </CardHeader>
                  <CardContent className="space-y-2">
                    {papersList.map((p, idx) => (
                      <div key={idx} className="flex items-center justify-between p-3 border rounded-lg bg-accent/10 text-sm">
                        <div>
                          <p className="font-medium">{p.title}</p>
                          <p className="text-xs text-muted-foreground">{p.filename}{p.year ? ` · ${p.year}` : ""}</p>
                        </div>
                        <button type="button" onClick={() => handleRemovePaper(idx)}
                          className="text-muted-foreground hover:text-destructive transition-colors">
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    ))}
                  </CardContent>
                  <CardFooter className="border-t pt-4">
                    <Button
                      className="w-full gap-2"
                      onClick={handleRunPipeline}
                      disabled={createProject.isPending}
                    >
                      {createProject.isPending ? (
                        <><Activity className="h-4 w-4 animate-spin" /> Running Pipeline…</>
                      ) : (
                        <><Cpu className="h-4 w-4" /> Run Unified Pipeline ({papersList.length} papers)</>
                      )}
                    </Button>
                  </CardFooter>
                </Card>
              )}
            </div>
          )}

          {/* ── Existing Project Detail View ── */}
          {selectedProject && (
            <div className="space-y-4">
              {/* Project header */}
              <div className="flex items-start justify-between gap-4">
                <div>
                  <h2 className="text-xl font-bold">{selectedProject.projectName}</h2>
                  <p className="text-sm text-muted-foreground mt-0.5">
                    {(selectedProject.papers as any[]).length} papers · Created {new Date(selectedProject.createdAt).toLocaleDateString()}
                  </p>
                </div>
                <Badge variant="secondary" className="shrink-0">
                  <Sparkles className="h-3 w-3 mr-1" /> Unified Project
                </Badge>
              </div>

              {/* Papers summary */}
              <Card className="bg-accent/10">
                <CardContent className="p-4">
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-2">Uploaded Papers</h3>
                  <div className="flex flex-wrap gap-2">
                    {(selectedProject.papers as any[]).map((p: any, idx: number) => (
                      <div key={idx} className="flex items-center gap-1.5 px-2 py-1 border rounded-md bg-card text-xs">
                        <FileText className="h-3 w-3 text-muted-foreground" />
                        <span className="font-medium max-w-[200px] truncate">{p.title}</span>
                        {p.year && <span className="text-muted-foreground">{p.year}</span>}
                      </div>
                    ))}
                  </div>
                </CardContent>
              </Card>

              {/* Dynamic Analyzer Tabs */}
              <Tabs value={activeAnalyzerTab} onValueChange={setActiveAnalyzerTab}>
                <TabsList className="w-full justify-start">
                  {ANALYZER_TABS.map(tab => (
                    <TabsTrigger key={tab.key} value={tab.key} className="gap-1.5">
                      {tab.icon} {tab.label}
                    </TabsTrigger>
                  ))}
                  <TabsTrigger value="diagnostics" className="gap-1.5 ml-auto">
                    <BarChart3 className="h-4 w-4" /> Diagnostics
                  </TabsTrigger>
                </TabsList>

                {ANALYZER_TABS.map(tab => (
                  <TabsContent key={tab.key} value={tab.key} className="mt-4">
                    <Card>
                      <CardHeader>
                        <CardTitle className="text-base flex items-center gap-2">
                          {tab.icon} {tab.label}
                        </CardTitle>
                        <CardDescription>{tab.description}</CardDescription>
                      </CardHeader>
                      <CardContent>
                        {tab.key === "gapAnalysis" && <GapAnalysisPanel analysis={analysesData[tab.key]} />}
                        {tab.key === "academicInsights" && <AcademicInsightsPanel analysis={analysesData[tab.key]} />}
                        {tab.key === "researchConsensus" && <ConsensusPanel analysis={analysesData[tab.key]} />}
                      </CardContent>
                    </Card>
                  </TabsContent>
                ))}

                <TabsContent value="diagnostics" className="mt-4">
                  <Card>
                    <CardHeader>
                      <CardTitle className="text-base flex items-center gap-2">
                        <BarChart3 className="h-4 w-4" /> Pipeline Diagnostics
                      </CardTitle>
                      <CardDescription>Execution metrics for SharedKnowledge extraction and each analyzer plugin.</CardDescription>
                    </CardHeader>
                    <CardContent>
                      <DiagnosticsPanel diagnostics={diagnostics} />
                    </CardContent>
                  </Card>
                </TabsContent>
              </Tabs>
            </div>
          )}

          {/* ── Empty state ── */}
          {!selectedProject && selectedProjectId !== "new-temp" && (
            <div className="flex flex-col items-center justify-center p-16 border-2 border-dashed rounded-xl text-center space-y-4 bg-card">
              <div className="h-16 w-16 rounded-full bg-primary/10 flex items-center justify-center">
                <FlaskConical className="h-8 w-8 text-primary" />
              </div>
              <div>
                <h3 className="font-semibold text-lg">Research Intelligence Platform</h3>
                <p className="text-muted-foreground text-sm mt-1 max-w-sm">
                  Create a project, upload your papers once, and run Research Gap Finder, Academic Insight Analyzer, and Research Consensus Engine in a single pipeline pass.
                </p>
              </div>
              <Button onClick={() => setNewProjectOpen(true)}>
                <Plus className="h-4 w-4 mr-2" /> New Research Project
              </Button>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
