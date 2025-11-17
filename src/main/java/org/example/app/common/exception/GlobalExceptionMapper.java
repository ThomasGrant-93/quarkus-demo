package org.example.app.common.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.example.app.common.http.ErrorResponse;
import org.jboss.logging.MDC;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.NoSuchElementException;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static @NotNull ErrorResponse body(String code, String msg) {
        var trace = String.valueOf(MDC.get("traceId"));
        return new ErrorResponse(code, msg, trace);
    }

    @Contract(pure = true)
    private static @NotNull String codeForStatus(int status) {
        return switch (status) {
            case 400 -> "bad_request";
            case 401 -> "unauthorized";
            case 403 -> "forbidden";
            case 404 -> "not_found";
            case 409 -> "conflict";
            default -> "error";
        };
    }

    @Override
    public Response toResponse(Throwable e) {
        if (e instanceof WebApplicationException wae) {
            int status = wae.getResponse() != null ? wae.getResponse().getStatus() : 500;
            String msg = wae.getMessage() != null ? wae.getMessage() : "error";
            return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(body(codeForStatus(status), msg)).build();
        }

        if (e instanceof NoSuchElementException) {
            return Response.status(404).type(MediaType.APPLICATION_JSON_TYPE).entity(body("not_found", "resource not found")).build();
        }

        String msg = e.getMessage() != null ? e.getMessage() : "internal_error";
        return Response.status(500).type(MediaType.APPLICATION_JSON_TYPE).entity(body("error", msg)).build();
    }
}
