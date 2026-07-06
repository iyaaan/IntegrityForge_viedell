package org.integrityforge.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.ResearchProject;
import org.integrityforge.lib.PipelineRunner;
import io.quarkus.panache.common.Sort;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@Path("/api/research-projects")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ResearchProjectsResource {

    private static final ObjectMapper mapper = new ObjectMapper();

    @GET
    public List<ResearchProject> list(@Context SecurityContext securityContext) {
        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        if (clerkId != null) {
            return ResearchProject.list("clerkId", Sort.by("createdAt"), clerkId);
        }
        return ResearchProject.listAll(Sort.by("createdAt"));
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

        // Map input papers to include deterministic IDs like TS version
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

        // Run the research pipeline
        Map<String, Object> pipelineResult = PipelineRunner.runPipeline(projectName, papersWithId);

        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;

        ResearchProject project = new ResearchProject();
        project.clerkId = clerkId;
        project.projectName = projectName;
        try {
            project.papers = mapper.writeValueAsString(papersWithId);
            project.sharedKnowledge = mapper.writeValueAsString(pipelineResult.getOrDefault("sharedKnowledge", Map.of()));
            project.analyses = mapper.writeValueAsString(pipelineResult.getOrDefault("analyses", List.of()));
            project.analysisVersions = mapper.writeValueAsString(pipelineResult.getOrDefault("analysisVersions", List.of()));
            project.diagnostics = mapper.writeValueAsString(pipelineResult.getOrDefault("diagnostics", Map.of()));
        } catch (Exception e) {
            return Response.serverError().entity(Map.of("error", "Failed to serialize pipeline result")).build();
        }
        project.persist();

        return Response.status(Response.Status.CREATED).entity(project).build();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") Long id) {
        ResearchProject project = ResearchProject.findById(id);
        if (project == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Research project not found")).build();
        }
        return Response.ok(project).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response delete(@PathParam("id") Long id) {
        ResearchProject project = ResearchProject.findById(id);
        if (project == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Research project not found")).build();
        }
        project.delete();
        return Response.ok(project).build();
    }
}
