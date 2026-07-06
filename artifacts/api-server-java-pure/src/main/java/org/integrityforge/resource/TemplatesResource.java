package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.Template;
import io.quarkus.panache.common.Sort;
import java.util.List;
import java.util.Map;

@Path("/api/templates")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TemplatesResource {

    @GET
    public List<Template> listTemplates() {
        return Template.listAll(Sort.by("createdAt"));
    }

    @POST
    @Transactional
    public Response createTemplate(Template template) {
        if (template.assignmentId == null || template.filename == null || template.content == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Missing required fields")).build();
        }
        template.persist();
        return Response.status(Response.Status.CREATED).entity(template).build();
    }

    @GET
    @Path("/{id}")
    public Response getTemplate(@PathParam("id") Long id) {
        Template template = Template.findById(id);
        if (template == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Template not found")).build();
        }
        return Response.ok(template).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response deleteTemplate(@PathParam("id") Long id) {
        Template template = Template.findById(id);
        if (template == null) {
            return Response.status(Response.Status.NOT_FOUND).entity(Map.of("error", "Template not found")).build();
        }
        template.delete();
        return Response.noContent().build();
    }
}
