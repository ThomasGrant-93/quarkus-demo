package org.example.app.user.web;

import io.quarkus.test.InjectMock;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.mutiny.Uni;
import org.example.app.common.PageResult;
import org.example.app.user.app.UserService;
import org.example.app.user.dto.User;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestHTTPEndpoint(UserResource.class)
class UserResourceTest {

    @InjectMock
    UserService service;

    @Contract("_ -> new")
    private @NotNull User testUser(Long id) {
        return new User(id, "john.doe@example.com", "John Doe");
    }

    @Contract("_ -> new")
    private @NotNull PageResult<User> pageOf(List<User> items) {
        return new PageResult<>(items, 2L);
    }

    @Test
    void list_shouldReturn200AndHeaderAndCallService() {
        var u1 = testUser(1L);
        var u2 = testUser(2L);
        var pageResult = pageOf(List.of(u1, u2));

        when(service.list(0, 20, "id,asc")).thenReturn(Uni.createFrom().item(pageResult));

        given().queryParam("page", 0).queryParam("size", 20).queryParam("sort", "id,asc").when().get().then().statusCode(200).header("X-Total-Count", "2").contentType(ContentType.JSON).body("$", hasSize(2)).body("[0].id", equalTo(1)).body("[1].id", equalTo(2));
    }

    @Test
    void get_existingUser_returns200WithBody() {
        var user = testUser(42L);
        when(service.get(42L)).thenReturn(Uni.createFrom().item(user));

        given().when().get("/42").then().statusCode(200).contentType(ContentType.JSON).body("id", equalTo(42)).body("email", equalTo("john.doe@example.com"));
    }

    @Test
    void get_missingUser_returns404() {
        when(service.get(99L)).thenReturn(Uni.createFrom().failure(new NoSuchElementException()));

        given().when().get("/99").then().statusCode(404);
    }


    @Test
    void create_validUser_returns201AndLocation() {
        var created = testUser(100L);

        when(service.create(any(User.class))).thenReturn(Uni.createFrom().item(created));

        String requestJson = """
                {
                  "fullName": "John Doe",
                  "email": "john.doe@example.com",
                  "active": true
                }
                """;

        given().contentType(ContentType.JSON).body(requestJson).when().post().then().statusCode(201).header("Location", endsWith("/api/v1/users/100")).body("id", equalTo(100)).body("email", equalTo("john.doe@example.com"));
    }


    @Test
    void update_existingUser_returns200() {
        var updated = testUser(42L);
        when(service.update(eq(42L), any(User.class))).thenReturn(Uni.createFrom().item(updated));

        String requestJson = """
                {
                  "fullName": "John Updated",
                  "email": "john.updated@example.com",
                  "active": true
                }
                """;

        given().contentType(ContentType.JSON).body(requestJson).when().put("/42").then().statusCode(200).body("id", equalTo(42));
    }

    @Test
    void update_missingUser_returns404() {
        when(service.update(eq(99L), any(User.class))).thenReturn(Uni.createFrom().failure(new NoSuchElementException()));

        String requestJson = """
                {
                  "fullName": "Whatever",
                  "email": "whatever@example.com",
                  "active": true
                }
                """;

        given().contentType(ContentType.JSON).body(requestJson).when().put("/99").then().statusCode(404);
    }


    @Test
    void delete_existingUser_returns204() {
        when(service.delete(42L)).thenReturn(Uni.createFrom().voidItem());

        given().when().delete("/42").then().statusCode(204);
    }

    @Test
    void delete_missingUser_returns404() {
        when(service.delete(99L)).thenReturn(Uni.createFrom().failure(new NoSuchElementException()));

        given().when().delete("/99").then().statusCode(404);
    }
}
