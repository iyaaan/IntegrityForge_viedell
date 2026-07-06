package org.integrityforge.auth;

import jakarta.ws.rs.*;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.core.*;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@Path("/api/__clerk")
public class ClerkProxyResource {

    private static final String CLERK_FAPI = "https://frontend-api.clerk.dev";
    private final Client client = ClientBuilder.newClient();

    @GET
    @Path("/{any:.*}")
    public Response proxyGet(
            @PathParam("any") String path,
            @Context UriInfo uriInfo,
            @Context HttpHeaders headers) {
        return doProxy("GET", path, uriInfo, headers, null);
    }

    @POST
    @Path("/{any:.*}")
    public Response proxyPost(
            @PathParam("any") String path,
            @Context UriInfo uriInfo,
            @Context HttpHeaders headers,
            InputStream body) {
        return doProxy("POST", path, uriInfo, headers, body);
    }

    @PUT
    @Path("/{any:.*}")
    public Response proxyPut(
            @PathParam("any") String path,
            @Context UriInfo uriInfo,
            @Context HttpHeaders headers,
            InputStream body) {
        return doProxy("PUT", path, uriInfo, headers, body);
    }

    @PATCH
    @Path("/{any:.*}")
    public Response proxyPatch(
            @PathParam("any") String path,
            @Context UriInfo uriInfo,
            @Context HttpHeaders headers,
            InputStream body) {
        return doProxy("PATCH", path, uriInfo, headers, body);
    }

    @DELETE
    @Path("/{any:.*}")
    public Response proxyDelete(
            @PathParam("any") String path,
            @Context UriInfo uriInfo,
            @Context HttpHeaders headers) {
        return doProxy("DELETE", path, uriInfo, headers, null);
    }

    private Response doProxy(String method, String path, UriInfo uriInfo, HttpHeaders headers, InputStream body) {
        String secretKey = System.getenv("CLERK_SECRET_KEY");
        if (secretKey == null) {
            secretKey = System.getProperty("CLERK_SECRET_KEY");
        }
        if (secretKey == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("CLERK_SECRET_KEY not set").build();
        }

        String targetUrl = CLERK_FAPI + "/" + path;
        String query = uriInfo.getRequestUri().getRawQuery();
        if (query != null) {
            targetUrl += "?" + query;
        }

        jakarta.ws.rs.client.WebTarget target = client.target(targetUrl);
        Invocation.Builder builder = target.request();

        for (Map.Entry<String, List<String>> entry : headers.getRequestHeaders().entrySet()) {
            String name = entry.getKey();
            if (!name.equalsIgnoreCase("Host") && !name.equalsIgnoreCase("Content-Length")) {
                for (String val : entry.getValue()) {
                    builder.header(name, val);
                }
            }
        }

        String host = headers.getHeaderString("x-forwarded-host");
        if (host == null) {
            host = headers.getHeaderString("Host");
        }
        if (host != null && host.contains(",")) {
            host = host.split(",")[0].trim();
        }
        String protocol = headers.getHeaderString("x-forwarded-proto");
        if (protocol == null) {
            protocol = "https";
        }
        String proxyUrl = protocol + "://" + (host != null ? host : "localhost:8081") + "/api/__clerk";
        builder.header("Clerk-Proxy-Url", proxyUrl);
        builder.header("Clerk-Secret-Key", secretKey);

        Response targetResponse;
        switch (method.toUpperCase()) {
            case "GET":
                targetResponse = builder.get();
                break;
            case "DELETE":
                targetResponse = builder.delete();
                break;
            case "POST":
                targetResponse = builder.post(Entity.entity(body, headers.getMediaType() != null ? headers.getMediaType() : MediaType.APPLICATION_JSON_TYPE));
                break;
            case "PUT":
                targetResponse = builder.put(Entity.entity(body, headers.getMediaType() != null ? headers.getMediaType() : MediaType.APPLICATION_JSON_TYPE));
                break;
            default:
                targetResponse = builder.method(method, Entity.entity(body, headers.getMediaType() != null ? headers.getMediaType() : MediaType.APPLICATION_JSON_TYPE));
                break;
        }

        Response.ResponseBuilder responseBuilder = Response.status(targetResponse.getStatus());
        for (Map.Entry<String, List<Object>> entry : targetResponse.getHeaders().entrySet()) {
            String name = entry.getKey();
            if (!name.equalsIgnoreCase("Content-Length") && !name.equalsIgnoreCase("Transfer-Encoding")) {
                for (Object val : entry.getValue()) {
                    responseBuilder.header(name, val);
                }
            }
        }
        if (targetResponse.hasEntity()) {
            responseBuilder.entity(targetResponse.readEntity(InputStream.class));
        }
        return responseBuilder.build();
    }
}
