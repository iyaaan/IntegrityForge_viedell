package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Dispute;
import org.integrityforge.entity.Submission;
import org.integrityforge.entity.Activity;
import io.quarkus.panache.common.Sort;
import java.util.List;
import java.util.Map;

@Path("/api/disputes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class DisputesResource {

    @GET
    public List<Dispute> listDisputes(@QueryParam("status") String status) {
        if (status != null && !status.isEmpty()) {
            return Dispute.list("status = ?1", Sort.by("createdAt"), status);
        } else {
            return Dispute.listAll(Sort.by("createdAt"));
        }
    }

    @POST
    @Transactional
    public Response createDispute(Dispute dispute) {
        if (dispute.submissionId == null || dispute.studentName == null || dispute.rationale == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }
        dispute.status = "pending";
        dispute.persist();

        // Update submission status
        Submission submission = Submission.findById(dispute.submissionId.longValue());
        if (submission != null) {
            submission.status = "disputed";
            submission.persist();
        }

        // Add activity
        Activity activity = new Activity();
        activity.type = "dispute";
        activity.description = dispute.studentName + " filed a dispute";
        activity.submissionId = dispute.submissionId;
        activity.studentName = dispute.studentName;
        activity.persist();

        return Response.status(Response.Status.CREATED).entity(dispute).build();
    }

    @GET
    @Path("/{id}")
    public Response getDispute(@PathParam("id") Long id) {
        Dispute dispute = Dispute.findById(id);
        if (dispute == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Dispute not found")).build();
        }
        return Response.ok(dispute).build();
    }

    @PATCH
    @Path("/{id}")
    @Transactional
    public Response updateDispute(@PathParam("id") Long id, Map<String, String> body) {
        Dispute dispute = Dispute.findById(id);
        if (dispute == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Dispute not found")).build();
        }

        String status = body.get("status");
        String instructorNote = body.get("instructorNote");

        if (status != null) {
            dispute.status = status;
        }
        if (body.containsKey("instructorNote")) {
            dispute.instructorNote = instructorNote;
        }
        dispute.persist();

        if (status != null) {
            Activity activity = new Activity();
            activity.type = "dispute";
            activity.description = "Dispute " + status + ": " + dispute.studentName;
            activity.submissionId = dispute.submissionId;
            activity.studentName = dispute.studentName;
            activity.persist();
        }

        return Response.ok(dispute).build();
    }
}
