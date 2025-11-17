package org.example.app.rbac.web;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.restassured.http.ContentType;
import org.example.testing.PostgresResource;
import org.example.testing.PostgresTestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(PostgresResource.class)
@RunOnVertxContext
class AdminResourceTest {

    @Test
    @DisplayName("POST /api/rbac/roles — создать роль; затем GET /roles возвращает её")
    @TestSecurity(user = "tester", permissions = {"users:write", "users:read"})
    void createRole_and_list() {
        String code = "admin-" + System.currentTimeMillis();

        // создаём роль
        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + code + "\",\"name\":\"Administrator\"}")
                .when().post("/api/rbac/roles")
                .then().statusCode(200)
                .body("code", equalTo(code))
                .body("name", equalTo("Administrator"));

        // вытаскиваем id по коду
        long roleId =
                given().accept(ContentType.JSON)
                        .when().get("/api/rbac/roles")
                        .then().statusCode(200)
                        .body("code", hasItem(code))
                        .extract()
                        .jsonPath()
                        .getLong("find { it.code == '" + code + "' }.id");

        // проверяем, что список содержит и id, и code
        given().accept(ContentType.JSON)
                .when().get("/api/rbac/roles")
                .then().statusCode(200)
                .body("id", hasItem((int) roleId))
                .body("code", hasItem(code));
    }

    @Test
    @DisplayName("POST /api/rbac/roles — конфликт 409 при повторном коде")
    @TestSecurity(user = "tester", permissions = {"users:write"})
    void createRole_conflict() {
        String code = "manager-" + System.currentTimeMillis();

        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + code + "\"}")
                .when().post("/api/rbac/roles")
                .then().statusCode(200);

        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + code + "\"}")
                .when().post("/api/rbac/roles")
                .then().statusCode(409);
    }

    @Test
    @DisplayName("POST /api/rbac/permissions — создать пермишен; затем GET /permissions возвращает его")
    @TestSecurity(user = "tester", permissions = {"users:write", "users:read"})
    void createPerm_and_list() {
        String code = "reports:view:" + System.currentTimeMillis();

        long permId =
                given().contentType(ContentType.JSON)
                        .body("{\"code\":\"" + code + "\",\"description\":\"Read reports\"}")
                        .when().post("/api/rbac/permissions")
                        .then().statusCode(200)
                        .body("code", equalTo(code))
                        .body("description", equalTo("Read reports"))
                        .extract().jsonPath().getLong("id");

        given().accept(ContentType.JSON)
                .when().get("/api/rbac/permissions")
                .then().statusCode(200)
                .body("id", hasItem((int) permId))
                .body("code", hasItem(code));
    }

    @Test
    @DisplayName("POST /api/rbac/permissions — конфликт 409 при повторном коде")
    @TestSecurity(user = "tester", permissions = {"users:write"})
    void createPerm_conflict() {
        String code = "users:write:test-" + System.currentTimeMillis();

        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + code + "\"}")
                .when().post("/api/rbac/permissions")
                .then().statusCode(200);

        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + code + "\"}")
                .when().post("/api/rbac/permissions")
                .then().statusCode(409);
    }

    @Test
    @DisplayName("Грант/ревок пермишена роли — 204 и идемпотентность")
    @TestSecurity(user = "tester", permissions = {"users:write", "users:read"})
    void grant_and_revoke_perm_to_role() {
        String roleCode = "ops-" + System.currentTimeMillis();
        String permCode = "deploy:run:" + System.currentTimeMillis();

        // создаём роль
        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + roleCode + "\"}")
                .when().post("/api/rbac/roles")
                .then().statusCode(200);

        // создаём пермишен
        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + permCode + "\"}")
                .when().post("/api/rbac/permissions")
                .then().statusCode(200);

        // roleId по коду
        Long roleId =
                given().accept(ContentType.JSON)
                        .when().get("/api/rbac/roles")
                        .then().statusCode(200)
                        .extract()
                        .jsonPath()
                        .getLong("find { it.code == '" + roleCode + "' }.id");

        // permId по коду
        Long permId =
                given().accept(ContentType.JSON)
                        .when().get("/api/rbac/permissions")
                        .then().statusCode(200)
                        .extract()
                        .jsonPath()
                        .getLong("find { it.code == '" + permCode + "' }.id");

        // grant
        given().contentType(ContentType.JSON)
                .when().post("/api/rbac/roles/{roleId}/grant/{permId}", roleId, permId)
                .then().statusCode(204);

        // повторный grant
        given().contentType(ContentType.JSON)
                .when().post("/api/rbac/roles/{roleId}/grant/{permId}", roleId, permId)
                .then().statusCode(204);

        // revoke
        given().contentType(ContentType.JSON)
                .when().delete("/api/rbac/roles/{roleId}/grant/{permId}", roleId, permId)
                .then().statusCode(204);

        // повторный revoke
        given().contentType(ContentType.JSON)
                .when().delete("/api/rbac/roles/{roleId}/grant/{permId}", roleId, permId)
                .then().statusCode(204);
    }

    @Test
    @DisplayName("Назначить/снять роль пользователю — 204 и идемпотентность")
    @TestSecurity(user = "tester", permissions = {"users:write", "users:read"})
    void assign_and_unassign_role() {
        String roleCode = "auditor-" + System.currentTimeMillis();

        // создаём роль
        given().contentType(ContentType.JSON)
                .body("{\"code\":\"" + roleCode + "\"}")
                .when().post("/api/rbac/roles")
                .then().statusCode(200);

        // roleId по коду
        Long roleId =
                given().accept(ContentType.JSON)
                        .when().get("/api/rbac/roles")
                        .then().statusCode(200)
                        .extract()
                        .jsonPath()
                        .getLong("find { it.code == '" + roleCode + "' }.id");

        long userId = 1001L;

        // assign
        given().contentType(ContentType.JSON).when().post("/api/rbac/users/{userId}/roles/{roleId}", userId, roleId)
                .then().statusCode(204);

        // повторный assign — 204 (идемпотентно)
        given().contentType(ContentType.JSON).when().post("/api/rbac/users/{userId}/roles/{roleId}", userId, roleId)
                .then().statusCode(204);

        // unassign
        given().contentType(ContentType.JSON).when().delete("/api/rbac/users/{userId}/roles/{roleId}", userId, roleId)
                .then().statusCode(204);

        // повторный unassign — 204
        given().contentType(ContentType.JSON).when().delete("/api/rbac/users/{userId}/roles/{roleId}", userId, roleId)
                .then().statusCode(204);
    }

    @Test
    @DisplayName("Выдать/отозвать пермишен пользователю — 204 и идемпотентность")
    @TestSecurity(user = "tester", permissions = {"users:write"})
    void grant_and_revoke_user_perm() {
        String permCode = "reports:view:" + System.currentTimeMillis();

        Long permId =
                given().contentType(ContentType.JSON)
                        .body("{\"code\":\"" + permCode + "\"}")
                        .when().post("/api/rbac/permissions")
                        .then().statusCode(200)
                        .extract().jsonPath().getLong("id");

        long userId = 2002L;

        // grant
        given().contentType(ContentType.JSON)
                .when().post("/api/rbac/users/{userId}/perms/{permId}", userId, permId)
                .then().statusCode(204);

        // повторный grant — 204
        given().contentType(ContentType.JSON)
                .when().post("/api/rbac/users/{userId}/perms/{permId}", userId, permId)
                .then().statusCode(204);

        // revoke
        given().contentType(ContentType.JSON)
                .when().delete("/api/rbac/users/{userId}/perms/{permId}", userId, permId)
                .then().statusCode(204);

        // повторный revoke — 204
        given().contentType(ContentType.JSON)
                .when().delete("/api/rbac/users/{userId}/perms/{permId}", userId, permId)
                .then().statusCode(204);
    }
}
