package org.integrityforge.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.ResearchProject;
import org.integrityforge.entity.ResearchConsensus;
import org.integrityforge.lib.PipelineRunner;
import io.quarkus.panache.common.Sort;
import java.util.*;

@Path("/api/research-consensus")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ResearchConsensusResource {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static class ResearchConsensusDto {
        public Object id;
        public String clerkId;
        public String projectName;
        public Object papers;
        public Object analysis;
        public String createdAt;
    }

    private static Object parseJson(String json, Class<?> type) {
        if (json == null) return null;
        try {
            return mapper.readValue(json, type);
        } catch (Exception e) {
            return null;
        }
    }

    private static String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return mapper.writeValueAsString(obj);
        } catch (Exception e) {
            return null;
        }
    }

    @GET
    @SuppressWarnings("unchecked")
    public List<ResearchConsensusDto> list(@Context SecurityContext securityContext) {
        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        
        List<ResearchProject> projects;
        List<ResearchConsensus> legacyConsensus;

        if (clerkId != null) {
            projects = ResearchProject.list("clerkId", Sort.by("createdAt"), clerkId);
            legacyConsensus = ResearchConsensus.list("clerkId", Sort.by("createdAt"), clerkId);
        } else {
            projects = ResearchProject.listAll(Sort.by("createdAt"));
            legacyConsensus = ResearchConsensus.listAll(Sort.by("createdAt"));
        }

        List<ResearchConsensusDto> combined = new ArrayList<>();

        for (ResearchProject r : projects) {
            ResearchConsensusDto dto = new ResearchConsensusDto();
            dto.id = r.id;
            dto.clerkId = r.clerkId;
            dto.projectName = r.projectName;
            dto.papers = parseJson(r.papers, List.class);

            Map<String, Object> analyses = (Map<String, Object>) parseJson(r.analyses, Map.class);
            Object analysis = (analyses != null) ? analyses.get("researchConsensus") : null;
            if (analysis == null) {
                analysis = Map.of(
                    "consensus", List.of(),
                    "divergence", List.of(),
                    "trends", List.of(),
                    "methodologies", List.of(),
                    "concepts", List.of(),
                    "limitations", List.of(),
                    "futureDirections", List.of(),
                    "maturity", Map.of("level", "Emerging", "score", 0, "reasons", List.of()),
                    "summary", ""
                );
            }
            dto.analysis = analysis;
            dto.createdAt = r.createdAt.toString();
            combined.add(dto);
        }

        for (ResearchConsensus r : legacyConsensus) {
            ResearchConsensusDto dto = new ResearchConsensusDto();
            dto.id = r.id;
            dto.clerkId = r.clerkId;
            dto.projectName = r.projectName;
            dto.papers = r.papers;
            dto.analysis = r.analysis;
            dto.createdAt = r.createdAt.toString();
            combined.add(dto);
        }

        return combined;
    }

    @POST
    @Transactional
    @SuppressWarnings("unchecked")
    public Response create(@Context SecurityContext securityContext, Map<String, Object> body) {
        String projectName = (String) body.get("projectName");
        List<Map<String, Object>> papersInput = (List<Map<String, Object>>) body.get("papers");

        if (projectName == null || papersInput == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }

        long now = System.currentTimeMillis();
        List<Map<String, Object>> papersWithId = new ArrayList<>();
        for (int i = 0; i < papersInput.size(); i++) {
            Map<String, Object> p = papersInput.get(i);
            String title = (String) p.get("title");
            String abstractText = (String) p.get("abstract");
            String filename = (String) p.get("filename");
            if (filename == null) {
                filename = "paper_" + (i + 1) + ".txt";
            }
            Object year = p.get("year");

            Map<String, Object> pWithId = new java.util.HashMap<>(p);
            pWithId.put("id", "paper-" + now + "-" + i);
            pWithId.put("title", title);
            pWithId.put("abstract", abstractText);
            pWithId.put("filename", filename);
            if (year != null) {
                pWithId.put("year", year);
            }
            papersWithId.add(pWithId);
        }

        Map<String, Object> pipelineResult = PipelineRunner.runPipeline(projectName, papersWithId);

        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;

        ResearchProject project = new ResearchProject();
        project.clerkId = clerkId;
        project.projectName = projectName;
        project.papers = toJson(papersWithId);
        project.sharedKnowledge = toJson(pipelineResult.get("sharedKnowledge"));
        project.analyses = toJson(pipelineResult.get("analyses"));
        project.analysisVersions = toJson(pipelineResult.get("analysisVersions"));
        project.diagnostics = toJson(pipelineResult.get("diagnostics"));
        project.persist();

        ResearchConsensusDto responsePayload = new ResearchConsensusDto();
        responsePayload.id = project.id;
        responsePayload.clerkId = project.clerkId;
        responsePayload.projectName = project.projectName;
        responsePayload.papers = papersWithId;

        Map<String, Object> analyses = (Map<String, Object>) pipelineResult.get("analyses");
        Object analysis = (analyses != null) ? analyses.get("researchConsensus") : null;
        if (analysis == null) {
            analysis = Map.of(
                "consensus", List.of(),
                "divergence", List.of(),
                "trends", List.of(),
                "methodologies", List.of(),
                "concepts", List.of(),
                "limitations", List.of(),
                "futureDirections", List.of(),
                "maturity", Map.of("level", "Emerging", "score", 0, "reasons", List.of()),
                "summary", ""
            );
        }
        responsePayload.analysis = analysis;
        responsePayload.createdAt = project.createdAt.toString();

        return Response.status(Response.Status.CREATED).entity(responsePayload).build();
    }

    @GET
    @Path("/{id}")
    @SuppressWarnings("unchecked")
    public Response get(@PathParam("id") Long id) {
        ResearchProject unifiedRow = ResearchProject.findById(id);
        if (unifiedRow != null) {
            ResearchConsensusDto dto = new ResearchConsensusDto();
            dto.id = unifiedRow.id;
            dto.clerkId = unifiedRow.clerkId;
            dto.projectName = unifiedRow.projectName;
            dto.papers = parseJson(unifiedRow.papers, List.class);

            Map<String, Object> analyses = (Map<String, Object>) parseJson(unifiedRow.analyses, Map.class);
            Object analysis = (analyses != null) ? analyses.get("researchConsensus") : null;
            if (analysis == null) {
                analysis = Map.of(
                    "consensus", List.of(),
                    "divergence", List.of(),
                    "trends", List.of(),
                    "methodologies", List.of(),
                    "concepts", List.of(),
                    "limitations", List.of(),
                    "futureDirections", List.of(),
                    "maturity", Map.of("level", "Emerging", "score", 0, "reasons", List.of()),
                    "summary", ""
                );
            }
            dto.analysis = analysis;
            dto.createdAt = unifiedRow.createdAt.toString();
            return Response.ok(dto).build();
        }

        ResearchConsensus legacyRow = ResearchConsensus.findById(id);
        if (legacyRow == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Research consensus not found")).build();
        }

        ResearchConsensusDto dto = new ResearchConsensusDto();
        dto.id = legacyRow.id;
        dto.clerkId = legacyRow.clerkId;
        dto.projectName = legacyRow.projectName;
        dto.papers = legacyRow.papers;
        dto.analysis = legacyRow.analysis;
        dto.createdAt = legacyRow.createdAt.toString();

        return Response.ok(dto).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @SuppressWarnings("unchecked")
    public Response delete(@PathParam("id") Long id) {
        ResearchProject unifiedRow = ResearchProject.findById(id);
        if (unifiedRow != null) {
            ResearchConsensusDto dto = new ResearchConsensusDto();
            dto.id = unifiedRow.id;
            dto.clerkId = unifiedRow.clerkId;
            dto.projectName = unifiedRow.projectName;
            dto.papers = parseJson(unifiedRow.papers, List.class);

            Map<String, Object> analyses = (Map<String, Object>) parseJson(unifiedRow.analyses, Map.class);
            Object analysis = (analyses != null) ? analyses.get("researchConsensus") : null;
            if (analysis == null) {
                analysis = Map.of(
                    "consensus", List.of(),
                    "divergence", List.of(),
                    "trends", List.of(),
                    "methodologies", List.of(),
                    "concepts", List.of(),
                    "limitations", List.of(),
                    "futureDirections", List.of(),
                    "maturity", Map.of("level", "Emerging", "score", 0, "reasons", List.of()),
                    "summary", ""
                );
            }
            dto.analysis = analysis;
            dto.createdAt = unifiedRow.createdAt.toString();
            
            unifiedRow.delete();
            return Response.ok(dto).build();
        }

        ResearchConsensus legacyRow = ResearchConsensus.findById(id);
        if (legacyRow == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Research consensus not found")).build();
        }

        ResearchConsensusDto dto = new ResearchConsensusDto();
        dto.id = legacyRow.id;
        dto.clerkId = legacyRow.clerkId;
        dto.projectName = legacyRow.projectName;
        dto.papers = legacyRow.papers;
        dto.analysis = legacyRow.analysis;
        dto.createdAt = legacyRow.createdAt.toString();

        legacyRow.delete();
        return Response.ok(dto).build();
    }
}
