package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Submission;
import org.integrityforge.entity.User;
import org.integrityforge.entity.Activity;
import org.integrityforge.lib.AnalyzeUtil;
import io.quarkus.panache.common.Sort;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Path("/api/submissions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SubmissionsResource {

    @GET
    public List<Submission> listSubmissions(
            @Context SecurityContext securityContext,
            @QueryParam("assignmentId") Integer assignmentId,
            @QueryParam("status") String status,
            @QueryParam("includeDeleted") Boolean includeDeleted) {

        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        String userRole = null;
        if (clerkId != null) {
            User user = User.find("clerkId", clerkId).firstResult();
            if (user != null) {
                userRole = user.role;
            }
        }

        // Build query string
        StringBuilder query = new StringBuilder();
        List<Object> params = new ArrayList<>();
        int paramIndex = 1;

        if (assignmentId != null) {
            query.append("assignmentId = ?").append(paramIndex++);
            params.add(assignmentId);
        }

        if (status != null && !status.isEmpty()) {
            if (query.length() > 0) query.append(" and ");
            query.append("status = ?").append(paramIndex++);
            params.add(status);
        }

        // Student scoping
        if ("student".equalsIgnoreCase(userRole)) {
            if (query.length() > 0) query.append(" and ");
            query.append("clerkId = ?").append(paramIndex++);
            params.add(clerkId);
        }

        // Deleted filtering
        boolean showDeleted = false;
        if ("instructor".equalsIgnoreCase(userRole) && includeDeleted != null && includeDeleted) {
            showDeleted = true;
        }

        if (!showDeleted) {
            if (query.length() > 0) query.append(" and ");
            query.append("deletedAt is null");
        }

        String queryString = query.toString();
        if (queryString.isEmpty()) {
            return Submission.listAll(Sort.by("createdAt"));
        } else {
            return Submission.list(queryString, Sort.by("createdAt"), params.toArray());
        }
    }

    @POST
    @Transactional
    public Response createSubmission(@Context SecurityContext securityContext, Submission submissionInput) {
        if (submissionInput.assignmentId == null || submissionInput.studentName == null || submissionInput.content == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }

        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        
        // Calculate words
        String trimmed = submissionInput.content.trim();
        int wordCount = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;

        // Plagiarism check
        List<Submission> existingSubmissions = Submission.list("assignmentId", submissionInput.assignmentId);
        List<String> otherTexts = new ArrayList<>();
        for (Submission s : existingSubmissions) {
            otherTexts.add(s.content);
        }

        float aiScore = AnalyzeUtil.detectAI(submissionInput.content);
        float plagiarismScore = AnalyzeUtil.detectPlagiarism(submissionInput.content, otherTexts);

        String status = "clean";
        if (aiScore >= 70) {
            status = "flagged_ai";
        } else if (plagiarismScore >= 50) {
            status = "flagged_plagiarism";
        }

        Submission submission = new Submission();
        submission.clerkId = clerkId;
        submission.assignmentId = submissionInput.assignmentId;
        submission.studentName = submissionInput.studentName;
        submission.studentEmail = submissionInput.studentEmail;
        submission.content = submissionInput.content;
        submission.wordCount = wordCount;
        submission.aiScore = aiScore;
        submission.plagiarismScore = plagiarismScore;
        submission.status = status;
        submission.persist();

        // Activity log
        Activity activity = new Activity();
        activity.type = "submission";
        activity.description = submission.studentName + " submitted for pre-check";
        activity.submissionId = submission.id.intValue();
        activity.studentName = submission.studentName;
        activity.persist();

        return Response.status(Response.Status.CREATED).entity(submission).build();
    }

    @GET
    @Path("/{id}")
    public Response getSubmission(@PathParam("id") Long id) {
        Submission submission = Submission.findById(id);
        if (submission == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Submission not found")).build();
        }
        return Response.ok(submission).build();
    }

    @PATCH
    @Path("/{id}")
    @Transactional
    public Response updateSubmission(@PathParam("id") Long id, Map<String, Object> body) {
        Submission submission = Submission.findById(id);
        if (submission == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Submission not found")).build();
        }

        if (body.containsKey("status")) {
            submission.status = (String) body.get("status");
        }
        if (body.containsKey("grade")) {
            submission.grade = (String) body.get("grade");
        }
        if (body.containsKey("feedback")) {
            submission.feedback = (String) body.get("feedback");
        }

        submission.persist();
        return Response.ok(submission).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response deleteSubmission(@Context SecurityContext securityContext, @PathParam("id") Long id) {
        Submission submission = Submission.findById(id);
        if (submission == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Submission not found")).build();
        }

        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        String deletedBy = "student";
        if (clerkId != null) {
            User user = User.find("clerkId", clerkId).firstResult();
            if (user != null && "instructor".equalsIgnoreCase(user.role)) {
                deletedBy = "instructor";
            }
        }

        submission.deletedAt = OffsetDateTime.now();
        submission.deletedBy = deletedBy;
        submission.persist();

        // Activity log
        Activity activity = new Activity();
        activity.type = "submission";
        activity.description = "Submission #" + submission.id + " was deleted by " + deletedBy;
        activity.submissionId = submission.id.intValue();
        activity.studentName = submission.studentName;
        activity.persist();

        return Response.ok(submission).build();
    }
}
