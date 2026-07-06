package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Submission;
import org.integrityforge.entity.SimilarityEdge;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AnalysisResource {

    public static class NodeDto {
        public String id;
        public Long submissionId;
        public String studentName;
        public String status;
    }

    public static class EdgeDto {
        public Long id;
        public Integer sourceSubmissionId;
        public Integer targetSubmissionId;
        public Float similarityScore;
    }

    public static class SimilarityGraphResponse {
        public List<NodeDto> nodes = new ArrayList<>();
        public List<EdgeDto> edges = new ArrayList<>();
    }

    @GET
    @Path("/similarity-graph")
    public SimilarityGraphResponse getSimilarityGraph(
            @QueryParam("assignmentId") Integer assignmentId,
            @QueryParam("threshold") @DefaultValue("30") float threshold) {

        List<Submission> submissions;
        if (assignmentId != null) {
            submissions = Submission.list("assignmentId = ?1 and deletedAt is null", assignmentId);
        } else {
            submissions = Submission.list("deletedAt is null");
        }

        Set<Long> submissionIds = new HashSet<>();
        for (Submission s : submissions) {
            submissionIds.add(s.id);
        }

        List<SimilarityEdge> allEdges = SimilarityEdge.list("similarityScore >= ?1", threshold);
        List<EdgeDto> relevantEdges = new ArrayList<>();
        Set<Integer> connectedIds = new HashSet<>();

        for (SimilarityEdge e : allEdges) {
            if (submissionIds.contains(e.sourceSubmissionId.longValue()) && submissionIds.contains(e.targetSubmissionId.longValue())) {
                EdgeDto dto = new EdgeDto();
                dto.id = e.id;
                dto.sourceSubmissionId = e.sourceSubmissionId;
                dto.targetSubmissionId = e.targetSubmissionId;
                dto.similarityScore = e.similarityScore;
                relevantEdges.add(dto);

                connectedIds.add(e.sourceSubmissionId);
                connectedIds.add(e.targetSubmissionId);
            }
        }

        List<NodeDto> nodes = new ArrayList<>();
        for (Submission s : submissions) {
            if (connectedIds.isEmpty() || connectedIds.contains(s.id.intValue())) {
                NodeDto dto = new NodeDto();
                dto.id = "node-" + s.id;
                dto.submissionId = s.id;
                dto.studentName = s.studentName;
                dto.status = s.status;
                nodes.add(dto);
            }
        }

        SimilarityGraphResponse response = new SimilarityGraphResponse();
        response.nodes = nodes;
        response.edges = relevantEdges;
        return response;
    }

    @POST
    @Path("/similarity-edges")
    @Transactional
    public Response createSimilarityEdge(SimilarityEdge edge) {
        if (edge.sourceSubmissionId == null || edge.targetSubmissionId == null || edge.similarityScore == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }
        edge.persist();
        return Response.status(Response.Status.CREATED).entity(edge).build();
    }
}
