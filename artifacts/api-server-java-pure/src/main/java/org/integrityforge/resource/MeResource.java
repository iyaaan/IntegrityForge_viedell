package org.integrityforge.resource;

import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import org.integrityforge.entity.User;
import java.util.Map;

@Path("/api/me")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MeResource {

    @GET
    public Response getMe(@Context SecurityContext securityContext) {
        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        if (clerkId == null) {
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Unauthorized")).build();
        }

        User user = User.find("clerkId", clerkId).firstResult();
        if (user == null) {
            return Response.ok(Map.of("clerkId", clerkId, "role", null)).build();
        }

        return Response.ok(user).build();
    }

    @POST
    @Transactional
    public Response updateMe(@Context SecurityContext securityContext, Map<String, String> body) {
        String clerkId = securityContext.getUserPrincipal() != null ? securityContext.getUserPrincipal().getName() : null;
        if (clerkId == null) {
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Unauthorized")).build();
        }

        String role = body.get("role");
        String name = body.get("name");
        String email = body.get("email");

        if (role == null || name == null || email == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "role, name, and email are required")).build();
        }

        User user = User.find("clerkId", clerkId).firstResult();
        if (user != null) {
            user.role = role;
            user.name = name;
            user.email = email;
            user.persist();
            return Response.ok(user).build();
        } else {
            user = new User();
            user.clerkId = clerkId;
            user.role = role;
            user.name = name;
            user.email = email;
            user.persist();
            return Response.status(Response.Status.CREATED).entity(user).build();
        }
    }
}
