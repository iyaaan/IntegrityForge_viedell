package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.User;
import io.quarkus.panache.common.Sort;
import java.util.List;
import java.util.Map;

@Path("/api/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UsersResource {

    private boolean requireAdmin(SecurityContext securityContext) {
        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        if (clerkId == null) {
            throw new WebApplicationException("Unauthorized", Response.Status.UNAUTHORIZED);
        }
        User user = User.find("clerkId", clerkId).firstResult();
        if (user == null || !"admin".equalsIgnoreCase(user.role)) {
            throw new WebApplicationException("Forbidden", Response.Status.FORBIDDEN);
        }
        return true;
    }

    @GET
    public List<User> getUsers(@Context SecurityContext securityContext) {
        requireAdmin(securityContext);
        return User.listAll(Sort.by("createdAt"));
    }

    @PATCH
    @Path("/{id}")
    @Transactional
    public User updateUserRole(@Context SecurityContext securityContext, @PathParam("id") Long id, Map<String, String> body) {
        requireAdmin(securityContext);
        String role = body.get("role");
        if (role == null || (!role.equals("student") && !role.equals("instructor") && !role.equals("admin"))) {
            throw new WebApplicationException("Invalid role", Response.Status.BAD_REQUEST);
        }

        User user = User.findById(id);
        if (user == null) {
            throw new WebApplicationException("User not found", Response.Status.NOT_FOUND);
        }
        user.role = role;
        user.persist();
        return user;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response deleteUser(@Context SecurityContext securityContext, @PathParam("id") Long id) {
        requireAdmin(securityContext);
        User user = User.findById(id);
        if (user == null) {
            throw new WebApplicationException("User not found", Response.Status.NOT_FOUND);
        }
        user.delete();
        return Response.noContent().build();
    }
}
