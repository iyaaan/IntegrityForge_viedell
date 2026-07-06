package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Assignment;
import org.integrityforge.entity.Submission;
import io.quarkus.panache.common.Sort;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Path("/api/assignments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AssignmentsResource {

    public static class AssignmentWithCounts {
        public Long id;
        public String title;
        public String courseId;
        public String courseName;
        public String dueDate;
        public String createdAt;
        public long submissionCount;
        public long flaggedCount;
    }

    @GET
    public List<AssignmentWithCounts> listAssignments() {
        List<Assignment> list = Assignment.listAll(Sort.by("createdAt"));
        List<AssignmentWithCounts> result = new ArrayList<>();
        for (Assignment a : list) {
            AssignmentWithCounts dto = new AssignmentWithCounts();
            dto.id = a.id;
            dto.title = a.title;
            dto.courseId = a.courseId;
            dto.courseName = a.courseName;
            dto.dueDate = a.dueDate;
            dto.createdAt = a.createdAt.toString();
            dto.submissionCount = Submission.count("assignmentId = ?1", a.id.intValue());
            dto.flaggedCount = Submission.count("assignmentId = ?1 and status in ('flagged_ai', 'flagged_plagiarism', 'disputed')", a.id.intValue());
            result.add(dto);
        }
        return result;
    }

    @POST
    @Transactional
    public Response createAssignment(Assignment assignment) {
        if (assignment.title == null || assignment.courseId == null || assignment.courseName == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }
        assignment.persist();
        
        AssignmentWithCounts dto = new AssignmentWithCounts();
        dto.id = assignment.id;
        dto.title = assignment.title;
        dto.courseId = assignment.courseId;
        dto.courseName = assignment.courseName;
        dto.dueDate = assignment.dueDate;
        dto.createdAt = assignment.createdAt.toString();
        dto.submissionCount = 0;
        dto.flaggedCount = 0;
        return Response.status(Response.Status.CREATED).entity(dto).build();
    }

    @GET
    @Path("/{id}")
    public Response getAssignment(@PathParam("id") Long id) {
        Assignment assignment = Assignment.findById(id);
        if (assignment == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Assignment not found")).build();
        }
        
        AssignmentWithCounts dto = new AssignmentWithCounts();
        dto.id = assignment.id;
        dto.title = assignment.title;
        dto.courseId = assignment.courseId;
        dto.courseName = assignment.courseName;
        dto.dueDate = assignment.dueDate;
        dto.createdAt = assignment.createdAt.toString();
        dto.submissionCount = Submission.count("assignmentId = ?1", assignment.id.intValue());
        dto.flaggedCount = Submission.count("assignmentId = ?1 and status in ('flagged_ai', 'flagged_plagiarism', 'disputed')", assignment.id.intValue());
        return Response.ok(dto).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response deleteAssignment(@PathParam("id") Long id) {
        Assignment assignment = Assignment.findById(id);
        if (assignment == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Assignment not found")).build();
        }
        Submission.delete("assignmentId", id.intValue());
        assignment.delete();
        return Response.noContent().build();
    }
}
