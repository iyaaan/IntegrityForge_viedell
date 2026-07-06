package org.integrityforge.resource;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Submission;
import org.integrityforge.entity.Dispute;
import org.integrityforge.entity.Assignment;
import org.integrityforge.entity.Activity;
import java.util.List;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class StatsResource {

    public static class DashboardStats {
        public long totalSubmissions;
        public long cleanCount;
        public long flaggedAiCount;
        public long flaggedPlagiarismCount;
        public long disputesPending;
        public long disputesApproved;
        public long disputesRejected;
        public long totalAssignments;
        public double aiDetectionRate;
    }

    @GET
    @Path("/stats")
    public DashboardStats getStats() {
        DashboardStats stats = new DashboardStats();
        stats.totalSubmissions = Submission.count();
        stats.cleanCount = Submission.count("status = 'clean'");
        stats.flaggedAiCount = Submission.count("status = 'flagged_ai'");
        stats.flaggedPlagiarismCount = Submission.count("status = 'flagged_plagiarism'");
        
        stats.disputesPending = Dispute.count("status = 'pending'");
        stats.disputesApproved = Dispute.count("status = 'approved'");
        stats.disputesRejected = Dispute.count("status = 'rejected'");
        
        stats.totalAssignments = Assignment.count();
        
        long flaggedTotal = stats.flaggedAiCount + stats.flaggedPlagiarismCount;
        if (stats.totalSubmissions > 0) {
            stats.aiDetectionRate = Math.round(((double) flaggedTotal / stats.totalSubmissions) * 1000.0) / 10.0;
        } else {
            stats.aiDetectionRate = 0.0;
        }
        return stats;
    }

    @GET
    @Path("/activity")
    public List<Activity> listActivity(@QueryParam("limit") @DefaultValue("20") int limit) {
        return Activity.find("order by createdAt desc")
                       .page(0, limit)
                       .list();
    }
}
