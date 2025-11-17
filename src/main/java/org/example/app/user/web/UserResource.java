package org.example.app.user.web;

import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.example.app.common.http.ErrorResponse;
import org.example.app.user.app.UserService;
import org.example.app.user.dto.User;

import java.net.URI;
import java.util.NoSuchElementException;

@Path("/api/v1/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Пользователи", description = "CRUD и поиск пользователей")
public class UserResource {

    @Inject
    UserService service;

    // GET /api/v1/users?page=0&size=20&sort=fullName,asc
    @WithSession
    @GET
    @Operation(
            summary = "Список пользователей",
            description = "Возвращает страницу пользователей с пагинацией и сортировкой."
    )
    @APIResponse(
            responseCode = "200",
            description = "Список пользователей",
            headers = @Header(
                    name = "X-Total-Count",
                    description = "Общее количество записей (для пагинации)",
                    schema = @Schema(type = SchemaType.INTEGER)
            )
    )
    public Uni<Response> list(
            @Parameter(description = "Номер страницы (начиная с 0)", example = "0")
            @QueryParam("page") @DefaultValue("0") int page,
            @Parameter(description = "Размер страницы (1..100)", example = "20")
            @QueryParam("size") @DefaultValue("20") int size,
            @Parameter(description = "Поле сортировки и направление (например, fullName,asc)", example = "id,asc")
            @QueryParam("sort") @DefaultValue("id,asc") String sort
    ) {
        return service.list(page, size, sort) // Uni<PageResult<UserDto>>
                .map(pr -> Response.ok(pr.items())
                        .header("X-Total-Count", pr.total())
                        .build());
    }

    @WithSession
    @GET
    @Path("{id}")
    @Operation(summary = "Получить пользователя по ID")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "Найдено"),
            @APIResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public Uni<Response> get(
            @Parameter(description = "Идентификатор пользователя", example = "42")
            @PathParam("id") Long id
    ) {
        return service.get(id) // Uni<UserDto>
                .map(Response::ok)
                .map(Response.ResponseBuilder::build)
                .onFailure(NoSuchElementException.class)
                .recoverWithItem(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @WithTransaction
    @POST
    @Operation(
            summary = "Создать пользователя",
            description = "Создаёт нового пользователя. Email должен быть уникальным."
    )
    @APIResponses({
            @APIResponse(
                    responseCode = "201",
                    description = "Создано",
                    headers = @Header(name = "Location", description = "URL созданного ресурса", schema = @Schema(type = SchemaType.STRING))
            ),
            @APIResponse(responseCode = "400", description = "Ошибка валидации",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @APIResponse(responseCode = "409", description = "Email уже используется",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public Uni<Response> create(
            @RequestBody(description = "Данные пользователя") @Valid User dto,
            @Context UriInfo uri
    ) {
        return service.create(dto) // Uni<User>
                .map(created -> {
                    URI location = uri.getAbsolutePathBuilder().path(created.id().toString()).build();
                    return Response.created(location).entity(created).build();
                });
    }

    @WithTransaction
    @PUT
    @Path("{id}")
    @Operation(summary = "Обновить пользователя")
    @APIResponses({
            @APIResponse(responseCode = "200", description = "Обновлено"),
            @APIResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @APIResponse(responseCode = "409", description = "Email уже используется",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public Uni<Response> update(
            @Parameter(description = "Идентификатор пользователя", example = "42")
            @PathParam("id") Long id,
            @RequestBody(description = "Новые данные пользователя") @Valid User dto
    ) {
        return service.update(id, dto) // Uni<UserDto>
                .map(Response::ok)
                .map(Response.ResponseBuilder::build)
                .onFailure(NoSuchElementException.class)
                .recoverWithItem(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @WithTransaction
    @DELETE
    @Path("{id}")
    @Operation(summary = "Удалить пользователя")
    @APIResponses({
            @APIResponse(responseCode = "204", description = "Удалено"),
            @APIResponse(responseCode = "404", description = "Пользователь не найден",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public Uni<Response> delete(
            @Parameter(description = "Идентификатор пользователя", example = "42")
            @PathParam("id") Long id
    ) {
        return service.delete(id) // Uni<Boolean> или Uni<Void>
                .replaceWith(Response.noContent().build())
                .onFailure(NoSuchElementException.class)
                .recoverWithItem(() -> Response.status(Response.Status.NOT_FOUND).build());
    }
}
