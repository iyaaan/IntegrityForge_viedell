import { useState } from "react";
import { AppLayout } from "@/components/layout/AppLayout";
import {
  useListResearchConsensus,
  useCreateResearchConsensus,
  useDeleteResearchConsensus,
  getListResearchConsensusQueryKey,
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
  FileSpreadsheet,
  Network,
  Zap,
  CheckCircle2,
  AlertTriangle,
  Lightbulb,
  Award
} from "lucide-react";

interface Paper {
  id?: string;
  filename?: string;
  title: string;
  abstract: string;
  year?: number;
}

export default function ResearchConsensus() {
  const { data: reports = [], isLoading: loadingReports } = useListResearchConsensus();
  const createReport = useCreateResearchConsensus();
  const deleteReport = useDeleteResearchConsensus();

  const queryClient = useQueryClient();
  const { toast } = useToast();

  // State
  const [selectedProjectId, setSelectedProjectId] = useState<string>("");
  const [newProjectOpen, setNewProjectOpen] = useState(false);
  const [newProjectName, setNewProjectName] = useState("");

  // Paper Entry Form State
  const [paperTitle, setPaperTitle] = useState("");
  const [paperAbstract, setPaperAbstract] = useState("");
  const [paperFilename, setPaperFilename] = useState("");
  const [paperYear, setPaperYear] = useState<string>("");
  const [papersList, setPapersList] = useState<Paper[]>([]);

  // Expanded trace list state
  const [expandedItems, setExpandedItems] = useState<Record<string, boolean>>({});

  // Selected Report
  const selectedReport = reports.find(r => r.id.toString() === selectedProjectId);

  const toggleExpand = (key: string) => {
    setExpandedItems(prev => ({ ...prev, [key]: !prev[key] }));
  };

  const handleCreateProject = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newProjectName.trim()) return;

    setPapersList([]);
    setNewProjectName("");
    setNewProjectOpen(false);
    setSelectedProjectId("new-temp"); // indicates we are configuring a new project
  };

  const handleAddPaper = (e: React.FormEvent) => {
    e.preventDefault();
    if (!paperTitle.trim() || !paperAbstract.trim()) return;

    const parsedYear = paperYear ? parseInt(paperYear, 10) : undefined;

    const newPaper: Paper = {
      title: paperTitle,
      abstract: paperAbstract,
      filename: paperFilename || `paper_${papersList.length + 1}.txt`,
      year: parsedYear && !isNaN(parsedYear) ? parsedYear : undefined
    };

    setPapersList(prev => [...prev, newPaper]);
    setPaperTitle("");
    setPaperAbstract("");
    setPaperFilename("");
    setPaperYear("");

    toast({ title: "Paper added", description: "Added to the local collection." });
  };

  const handleRunAnalysis = async () => {
    if (papersList.length === 0) {
      toast({ title: "No papers", description: "Please add at least one paper first.", variant: "destructive" });
      return;
    }

    try {
      const name = newProjectName || `Consensus Project — ${new Date().toLocaleDateString()}`;
      const payload = {
        projectName: name,
        papers: papersList.map(p => ({
          filename: p.filename,
          title: p.title,
          abstract: p.abstract,
          year: p.year
        }))
      };

      const result = await createReport.mutateAsync({ data: payload });
      toast({ title: "Success", description: "Consensus analysis completed." });
      queryClient.invalidateQueries({ queryKey: getListResearchConsensusQueryKey() });
      setSelectedProjectId(result.id.toString());
    } catch (err: any) {
      toast({ title: "Failed to run analysis", description: err.message || "An error occurred.", variant: "destructive" });
    }
  };

  const handleDeleteProject = async (id: number) => {
    if (!confirm("Are you sure you want to delete this consensus report?")) return;
    try {
      await deleteReport.mutateAsync({ id });
      toast({ title: "Report deleted", description: "The consensus report has been removed." });
      queryClient.invalidateQueries({ queryKey: getListResearchConsensusQueryKey() });
      if (selectedProjectId === id.toString()) {
        setSelectedProjectId("");
      }
    } catch (err: any) {
      toast({ title: "Delete failed", description: err.message || "Failed to delete.", variant: "destructive" });
    }
  };

  return (
    <AppLayout title="Research Consensus Engine" subtitle="Deterministic corpus-level literature consensus, trends, and divergence" role="student">
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-8">
        {/* Sidebar Project Selection */}
        <div className="lg:col-span-1 space-y-4">
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-sm uppercase tracking-wider text-muted-foreground font-semibold">Consensus Collections</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              {loadingReports ? (
                <div className="text-sm text-muted-foreground animate-pulse py-2">Loading reports...</div>
              ) : reports.length === 0 && selectedProjectId !== "new-temp" ? (
                <div className="text-xs text-muted-foreground py-2">No consensus collections. Create one to begin.</div>
              ) : (
                <div className="flex flex-col gap-1.5">
                  {reports.map((report) => (
                    <div key={report.id} className="flex items-center gap-1">
                      <Button
                        variant={selectedProjectId === report.id.toString() ? "default" : "ghost"}
                        className="w-full justify-start text-left text-xs font-medium truncate h-8"
                        onClick={() => setSelectedProjectId(report.id.toString())}
                      >
                        <FileText className="w-3.5 h-3.5 mr-2 shrink-0" />
                        <span className="truncate">{report.projectName}</span>
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        className="h-8 w-8 text-muted-foreground hover:text-destructive shrink-0"
                        onClick={() => handleDeleteProject(report.id)}
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </Button>
                    </div>
                  ))}
                </div>
              )}

              {selectedProjectId === "new-temp" && (
                <Button
                  variant="secondary"
                  className="w-full justify-start text-xs font-medium h-8 border border-primary/20 bg-primary/5 text-primary"
                  onClick={() => setSelectedProjectId("new-temp")}
                >
                  <Plus className="w-3.5 h-3.5 mr-2 shrink-0 animate-spin" />
                  <span className="truncate">New Project (Configuring)</span>
                </Button>
              )}

              <Button
                variant="outline"
                className="w-full text-xs h-8 border-dashed mt-2"
                onClick={() => {
                  setNewProjectOpen(true);
                  setSelectedProjectId("");
                }}
              >
                <Plus className="w-3.5 h-3.5 mr-1" /> Create Collection
              </Button>
            </CardContent>
          </Card>

          {/* Create Project Modal Box */}
          {newProjectOpen && (
            <Card className="border-primary/50">
              <CardHeader className="pb-3">
                <CardTitle className="text-sm">Name Collection</CardTitle>
                <CardDescription className="text-xs">Group related papers for aggregate analysis.</CardDescription>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleCreateProject} className="space-y-3">
                  <div>
                    <Label htmlFor="projName" className="text-xs">Collection Title</Label>
                    <Input
                      id="projName"
                      placeholder="e.g. Smart Cities & IoT Consensus"
                      value={newProjectName}
                      onChange={(e) => setNewProjectName(e.target.value)}
                      className="h-8 text-xs"
                      required
                    />
                  </div>
                  <div className="flex gap-2 justify-end">
                    <Button type="button" variant="ghost" size="sm" className="h-7 text-xs" onClick={() => setNewProjectOpen(false)}>Cancel</Button>
                    <Button type="submit" size="sm" className="h-7 text-xs">Configure Papers</Button>
                  </div>
                </form>
              </CardContent>
            </Card>
          )}
        </div>

        {/* Main Interface Content Area */}
        <div className="lg:col-span-3 space-y-6">
          {selectedProjectId === "new-temp" ? (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {/* Paper Add Form */}
              <Card className="md:col-span-1">
                <CardHeader>
                  <CardTitle className="text-base">Add Paper to Collection</CardTitle>
                  <CardDescription className="text-xs">Add papers to run corpus consensus aggregation.</CardDescription>
                </CardHeader>
                <CardContent>
                  <form onSubmit={handleAddPaper} className="space-y-3">
                    <div>
                      <Label htmlFor="paperTitle" className="text-xs">Title</Label>
                      <Input
                        id="paperTitle"
                        placeholder="Study title..."
                        value={paperTitle}
                        onChange={(e) => setPaperTitle(e.target.value)}
                        className="text-xs h-8"
                        required
                      />
                    </div>
                    <div className="grid grid-cols-2 gap-2">
                      <div>
                        <Label htmlFor="paperFilename" className="text-xs">Filename (Optional)</Label>
                        <Input
                          id="paperFilename"
                          placeholder="document.txt"
                          value={paperFilename}
                          onChange={(e) => setPaperFilename(e.target.value)}
                          className="text-xs h-8"
                        />
                      </div>
                      <div>
                        <Label htmlFor="paperYear" className="text-xs">Year (Optional)</Label>
                        <Input
                          id="paperYear"
                          placeholder="2024"
                          value={paperYear}
                          onChange={(e) => setPaperYear(e.target.value)}
                          className="text-xs h-8"
                        />
                      </div>
                    </div>
                    <div>
                      <Label htmlFor="paperAbstract" className="text-xs">Abstract / Text Content</Label>
                      <Textarea
                        id="paperAbstract"
                        placeholder="Abstract with findings, limitations, future work, methods..."
                        value={paperAbstract}
                        onChange={(e) => setPaperAbstract(e.target.value)}
                        className="min-h-[140px] text-xs font-mono"
                        required
                      />
                    </div>
                    <Button type="submit" size="sm" className="w-full text-xs h-8">
                      <Plus className="w-3.5 h-3.5 mr-1" /> Add Paper
                    </Button>
                  </form>
                </CardContent>
              </Card>

              {/* Added Papers List & Execution Panel */}
              <Card className="md:col-span-2">
                <CardHeader className="flex flex-row items-center justify-between pb-3">
                  <div>
                    <CardTitle className="text-base">Configured Papers ({papersList.length})</CardTitle>
                    <CardDescription className="text-xs">Review local paper array before calculating consensus.</CardDescription>
                  </div>
                  <Button
                    onClick={handleRunAnalysis}
                    disabled={papersList.length === 0 || createReport.isPending}
                    size="sm"
                    className="h-8 text-xs bg-emerald-600 hover:bg-emerald-700 text-white"
                  >
                    {createReport.isPending ? "Generating..." : "Calculate Consensus"}
                  </Button>
                </CardHeader>
                <CardContent className="space-y-3">
                  {papersList.length === 0 ? (
                    <div className="border border-dashed border-border rounded-lg p-12 text-center text-xs text-muted-foreground bg-secondary/10">
                      Please enter a title, abstract, and click "Add Paper" to start assembling your collection.
                    </div>
                  ) : (
                    <div className="space-y-2 max-h-[350px] overflow-y-auto">
                      {papersList.map((p, idx) => (
                        <div key={idx} className="p-3 border rounded-lg bg-secondary/20 flex justify-between items-start text-xs">
                          <div className="space-y-1">
                            <p className="font-semibold text-foreground">{p.title}</p>
                            <div className="flex gap-2 text-[10px] text-muted-foreground">
                              <span>{p.filename}</span>
                              {p.year && <span>• Published: {p.year}</span>}
                            </div>
                          </div>
                          <Button
                            variant="ghost"
                            size="icon"
                            className="h-6 w-6 text-muted-foreground hover:text-destructive"
                            onClick={() => setPapersList(prev => prev.filter((_, i) => i !== idx))}
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </Button>
                        </div>
                      ))}
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>
          ) : selectedReport ? (
            <div className="space-y-6">
              {/* Executive Summary & Maturity Assessment */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                {/* Executive Summary */}
                <Card className="md:col-span-2">
                  <CardHeader className="pb-2">
                    <CardTitle className="text-sm uppercase tracking-wider text-muted-foreground font-semibold flex items-center gap-1.5">
                      <Brain className="w-4 h-4 text-primary" /> Research Landscape Executive Summary
                    </CardTitle>
                  </CardHeader>
                  <CardContent>
                    <div className="p-4 rounded-lg bg-primary/5 border border-primary/10 whitespace-pre-wrap text-sm leading-relaxed text-slate-700 font-sans">
                      {selectedReport.analysis.summary}
                    </div>
                  </CardContent>
                </Card>

                {/* Maturity Assessment */}
                <Card className="md:col-span-1 flex flex-col justify-between">
                  <CardHeader className="pb-2">
                    <CardTitle className="text-sm uppercase tracking-wider text-muted-foreground font-semibold flex items-center gap-1.5">
                      <Award className="w-4 h-4 text-amber-500" /> Research Maturity
                    </CardTitle>
                  </CardHeader>
                  <CardContent className="space-y-4 flex-1">
                    <div className="text-center py-2">
                      <p className="text-3xl font-bold tracking-tight text-foreground">{selectedReport.analysis.maturity.level}</p>
                      <p className="text-xs text-muted-foreground mt-1">Aggregate Maturity Score: {selectedReport.analysis.maturity.score}/15</p>
                    </div>
                    <Progress value={(selectedReport.analysis.maturity.score / 15) * 100} className="h-2" />
                    <div className="space-y-2">
                      <p className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">Maturity Indicators</p>
                      <ul className="space-y-1">
                        {selectedReport.analysis.maturity.reasons.map((r, i) => (
                          <li key={i} className="text-xs flex items-center gap-1.5 text-slate-600">
                            <span className="w-1.5 h-1.5 rounded-full bg-emerald-500 shrink-0" />
                            {r}
                          </li>
                        ))}
                      </ul>
                    </div>
                  </CardContent>
                </Card>
              </div>

              {/* Tabs for detailed corpus insights */}
              <Tabs defaultValue="consensus" className="w-full">
                <TabsList className="grid w-full grid-cols-4 lg:grid-cols-7 text-xs gap-1 bg-secondary p-1">
                  <TabsTrigger value="consensus" className="text-xs">Consensus</TabsTrigger>
                  <TabsTrigger value="divergence" className="text-xs">Divergence</TabsTrigger>
                  <TabsTrigger value="trends" className="text-xs">Trends</TabsTrigger>
                  <TabsTrigger value="methods" className="text-xs">Methodologies</TabsTrigger>
                  <TabsTrigger value="concepts" className="text-xs">Concepts</TabsTrigger>
                  <TabsTrigger value="limitations" className="text-xs">Limitations</TabsTrigger>
                  <TabsTrigger value="future" className="text-xs">Future Work</TabsTrigger>
                </TabsList>

                {/* Consensus Tab */}
                <TabsContent value="consensus" className="space-y-4 mt-4">
                  {selectedReport.analysis.consensus.length === 0 ? (
                    <div className="border rounded-lg p-12 text-center text-xs text-muted-foreground bg-secondary/10">
                      No consensus entries detected across this collection yet. Requires findings supported by ≥2 papers.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 gap-4">
                      {selectedReport.analysis.consensus.map((c, idx) => {
                        const expandKey = `consensus-${idx}`;
                        const isExpanded = !!expandedItems[expandKey];
                        return (
                          <Card key={idx} className="border-l-4 border-l-emerald-500">
                            <CardHeader className="pb-2">
                              <div className="flex justify-between items-start gap-2">
                                <div>
                                  <CardTitle className="text-sm font-semibold text-slate-800">
                                    ✓ {c.count} papers conclude {c.concept.toLowerCase()} finding patterns
                                  </CardTitle>
                                  <div className="flex flex-wrap gap-1 mt-1.5">
                                    {c.supportingPapers.map((p, pIdx) => (
                                      <Badge key={pIdx} variant="secondary" className="text-[10px] bg-slate-100">{p}</Badge>
                                    ))}
                                  </div>
                                </div>
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-7 text-[10px] gap-1 shrink-0 text-slate-500 hover:text-slate-700"
                                  onClick={() => toggleExpand(expandKey)}
                                >
                                  {isExpanded ? "Hide Trace" : "Expand Trace"}
                                </Button>
                              </div>
                            </CardHeader>
                            {isExpanded && (
                              <CardContent className="pt-2 border-t border-dashed bg-secondary/10">
                                <div className="space-y-2">
                                  <p className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground flex items-center gap-1">
                                    <Zap className="w-3 h-3 text-emerald-500" /> Evidence Trace Snippets
                                  </p>
                                  {c.evidenceSnippets.map((snippet, sIdx) => (
                                    <blockquote key={sIdx} className="text-xs border-l-2 border-slate-300 pl-2 py-1 italic text-slate-600">
                                      "{snippet}"
                                    </blockquote>
                                  ))}
                                </div>
                              </CardContent>
                            )}
                          </Card>
                        );
                      })}
                    </div>
                  )}
                </TabsContent>

                {/* Divergence Tab */}
                <TabsContent value="divergence" className="space-y-4 mt-4">
                  {selectedReport.analysis.divergence.length === 0 ? (
                    <div className="border rounded-lg p-12 text-center text-xs text-muted-foreground bg-secondary/10">
                      No significant research divergence or conflicting findings detected in this collection.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 gap-4">
                      {selectedReport.analysis.divergence.map((d, idx) => (
                        <Card key={idx} className="border-l-4 border-l-amber-500">
                          <CardHeader className="pb-3">
                            <Badge variant="outline" className="w-fit text-[10px] border-amber-300 text-amber-700 mb-2">
                              Topic: {d.concept}
                            </Badge>
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs mt-1">
                              <div className="space-y-1">
                                <span className="font-semibold text-slate-700">📄 {d.paperATitle}</span>
                                <p className="italic text-slate-600 bg-secondary/30 p-2.5 rounded border border-border">"{d.claimA}"</p>
                              </div>
                              <div className="space-y-1">
                                <span className="font-semibold text-slate-700">📄 {d.paperBTitle}</span>
                                <p className="italic text-slate-600 bg-secondary/30 p-2.5 rounded border border-border">"{d.claimB}"</p>
                              </div>
                            </div>
                          </CardHeader>
                          <CardContent className="pt-2 border-t border-dashed bg-secondary/10 flex items-start gap-1.5">
                            <AlertTriangle className="w-4 h-4 text-amber-500 mt-0.5 shrink-0" />
                            <div>
                              <span className="text-[10px] font-semibold uppercase tracking-wider text-amber-700">Inferred Divergence Context</span>
                              <p className="text-xs text-slate-600 mt-0.5">{d.reason}</p>
                            </div>
                          </CardContent>
                        </Card>
                      ))}
                    </div>
                  )}
                </TabsContent>

                {/* Trends Tab */}
                <TabsContent value="trends" className="space-y-4 mt-4">
                  <div className="relative border-l-2 border-primary/20 ml-4 space-y-6 py-2">
                    {selectedReport.analysis.trends.map((t, idx) => (
                      <div key={idx} className="relative pl-6">
                        <div className="absolute -left-1.5 top-1.5 w-3 h-3 rounded-full bg-primary border-2 border-background" />
                        <div className="space-y-1.5">
                          <div className="flex items-center gap-2">
                            <span className="text-sm font-bold text-primary">{t.year}</span>
                            <Badge variant="outline" className="text-[9px]">{t.papers.length} Papers</Badge>
                          </div>
                          <p className="text-xs font-semibold text-slate-800">{t.description}</p>
                          <div className="flex flex-wrap gap-1">
                            {t.papers.map((p, pIdx) => (
                              <span key={pIdx} className="text-[10px] text-muted-foreground font-mono">📄 {p}</span>
                            ))}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </TabsContent>

                {/* Methodologies Tab */}
                <TabsContent value="methods" className="space-y-4 mt-4">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    {selectedReport.analysis.methodologies.map((m, idx) => (
                      <Card key={idx}>
                        <CardHeader className="pb-2">
                          <div className="flex justify-between items-center">
                            <CardTitle className="text-sm font-semibold">{m.methodology}</CardTitle>
                            <Badge className="bg-primary/10 text-primary hover:bg-primary/20 border-none">{m.count} Papers</Badge>
                          </div>
                        </CardHeader>
                        <CardContent>
                          <div className="space-y-2">
                            <p className="text-[9px] font-semibold uppercase tracking-wider text-muted-foreground">Contributing papers</p>
                            <div className="flex flex-col gap-1 max-h-32 overflow-y-auto">
                              {m.contributingPapers.map((p, pIdx) => (
                                <span key={pIdx} className="text-xs text-slate-600 truncate">📄 {p}</span>
                              ))}
                            </div>
                          </div>
                        </CardContent>
                      </Card>
                    ))}
                  </div>
                </TabsContent>

                {/* Concepts Tab */}
                <TabsContent value="concepts" className="space-y-4 mt-4">
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    {selectedReport.analysis.concepts.map((c, idx) => (
                      <Card key={idx}>
                        <CardHeader className="pb-2">
                          <div className="flex justify-between items-center">
                            <CardTitle className="text-sm font-semibold text-slate-800">{c.concept}</CardTitle>
                            <Badge className="bg-slate-100 text-slate-800 hover:bg-slate-200 border-none">{c.count} Papers</Badge>
                          </div>
                        </CardHeader>
                        <CardContent>
                          <div className="space-y-2">
                            <p className="text-[9px] font-semibold uppercase tracking-wider text-muted-foreground">Contributing papers</p>
                            <div className="flex flex-col gap-1 max-h-32 overflow-y-auto">
                              {c.contributingPapers.map((p, pIdx) => (
                                <span key={pIdx} className="text-xs text-slate-600 truncate">📄 {p}</span>
                              ))}
                            </div>
                          </div>
                        </CardContent>
                      </Card>
                    ))}
                  </div>
                </TabsContent>

                {/* Limitations Tab */}
                <TabsContent value="limitations" className="space-y-4 mt-4">
                  {selectedReport.analysis.limitations.length === 0 ? (
                    <div className="border rounded-lg p-12 text-center text-xs text-muted-foreground bg-secondary/10">
                      No explicitly clustered study limitations identified across this collection's paper metadata.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 gap-4">
                      {selectedReport.analysis.limitations.map((l, idx) => {
                        const expandKey = `limitation-${idx}`;
                        const isExpanded = !!expandedItems[expandKey];
                        return (
                          <Card key={idx} className="border-l-4 border-l-destructive/60">
                            <CardHeader className="pb-2">
                              <div className="flex justify-between items-start gap-2">
                                <div>
                                  <CardTitle className="text-sm font-semibold text-slate-850">
                                    ⚠️ {l.limitation} ({l.count} papers affected)
                                  </CardTitle>
                                  <div className="flex flex-wrap gap-1 mt-1.5">
                                    {l.contributingPapers.map((p, pIdx) => (
                                      <Badge key={pIdx} variant="outline" className="text-[9px]">{p}</Badge>
                                    ))}
                                  </div>
                                </div>
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-7 text-[10px] gap-1 shrink-0 text-slate-500 hover:text-slate-700"
                                  onClick={() => toggleExpand(expandKey)}
                                >
                                  {isExpanded ? "Hide Evidence" : "Expand Evidence"}
                                </Button>
                              </div>
                            </CardHeader>
                            {isExpanded && (
                              <CardContent className="pt-2 border-t border-dashed bg-secondary/10">
                                <div className="space-y-2">
                                  <p className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">Deterministic Grounding Sentences</p>
                                  {l.evidenceSnippets.map((snippet, sIdx) => (
                                    <blockquote key={sIdx} className="text-xs border-l-2 border-slate-300 pl-2 py-1 italic text-slate-600">
                                      "{snippet}"
                                    </blockquote>
                                  ))}
                                </div>
                              </CardContent>
                            )}
                          </Card>
                        );
                      })}
                    </div>
                  )}
                </TabsContent>

                {/* Future Work Tab */}
                <TabsContent value="future" className="space-y-4 mt-4">
                  {selectedReport.analysis.futureDirections.length === 0 ? (
                    <div className="border rounded-lg p-12 text-center text-xs text-muted-foreground bg-secondary/10">
                      No structured future research recommendations found in this collection's abstract files.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 gap-4">
                      {selectedReport.analysis.futureDirections.map((f, idx) => {
                        const expandKey = `future-${idx}`;
                        const isExpanded = !!expandedItems[expandKey];
                        return (
                          <Card key={idx} className="border-l-4 border-l-primary/60">
                            <CardHeader className="pb-2">
                              <div className="flex justify-between items-start gap-2">
                                <div>
                                  <CardTitle className="text-sm font-semibold text-slate-850">
                                    💡 Future Target: {f.direction} (Suggested by {f.count} papers)
                                  </CardTitle>
                                  <div className="flex flex-wrap gap-1 mt-1.5">
                                    {f.contributingPapers.map((p, pIdx) => (
                                      <Badge key={pIdx} variant="outline" className="text-[9px]">{p}</Badge>
                                    ))}
                                  </div>
                                </div>
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  className="h-7 text-[10px] gap-1 shrink-0 text-slate-500 hover:text-slate-700"
                                  onClick={() => toggleExpand(expandKey)}
                                >
                                  {isExpanded ? "Hide Recommendations" : "Expand Recommendations"}
                                </Button>
                              </div>
                            </CardHeader>
                            {isExpanded && (
                              <CardContent className="pt-2 border-t border-dashed bg-secondary/10">
                                <div className="space-y-2">
                                  <p className="text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">Citations & Rationale</p>
                                  {f.evidenceSnippets.map((snippet, sIdx) => (
                                    <blockquote key={sIdx} className="text-xs border-l-2 border-slate-300 pl-2 py-1 italic text-slate-600">
                                      "{snippet}"
                                    </blockquote>
                                  ))}
                                </div>
                              </CardContent>
                            )}
                          </Card>
                        );
                      })}
                    </div>
                  )}
                </TabsContent>
              </Tabs>
            </div>
          ) : (
            <div className="border border-dashed border-border rounded-lg p-16 text-center text-muted-foreground bg-secondary/5 flex flex-col items-center justify-center space-y-4">
              <div className="bg-primary/10 p-4 rounded-full text-primary">
                <Brain className="w-10 h-10" />
              </div>
              <div className="space-y-1">
                <h3 className="font-bold text-lg text-foreground">No Collection Selected</h3>
                <p className="text-sm max-w-md">Select an existing consensus project or create a new collection from the sidebar to start calculating aggregate insights.</p>
              </div>
              <Button size="sm" onClick={() => { setNewProjectOpen(true); setSelectedProjectId(""); }}>
                Create New Collection
              </Button>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
