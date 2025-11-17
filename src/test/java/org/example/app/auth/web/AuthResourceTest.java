package org.example.app.auth.web;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.http.ContentType;
import org.example.testing.PostgresResource;
import org.example.testing.PostgresTestProfile;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(PostgresTestProfile.class)
@QuarkusTestResource(PostgresResource.class)
class AuthResourceTest {

    private static final Pattern JWT_PATTERN = Pattern.compile("^[A-Za-z0-9-_]+\\.[A-Za-z0-9-_]+\\.[A-Za-z0-9-_]+$");

    @BeforeAll
    static void setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        RestAssured.config = RestAssured.config().httpClient(HttpClientConfig.httpClientConfig().setParam("http.socket.timeout", 10_000).setParam("http.connection.timeout", 5_000));
    }

    @Test
    void register_login_refresh_happy_path() {
        String email = "tester+" + UUID.randomUUID() + "@example.com";
        String password = "Qwe123!@#";
        String name = "Tester";

        // 1) register
        given().contentType(ContentType.JSON).body(Map.of("email", email, "password", password, "fullName", name)).when().post("/api/auth/register").then().statusCode(anyOf(is(200), is(201))).contentType(ContentType.JSON).body("id", notNullValue()).body("email", is(email)).body("fullName", is(name)).extract().as(Map.class);

        // 2) login
        var loginResp = given().contentType(ContentType.JSON).body(Map.of("email", email, "password", password)).when().post("/api/auth/login").then().statusCode(200).contentType(ContentType.JSON).body("accessToken", not(isEmptyOrNullString())).body("refreshToken", not(isEmptyOrNullString())).body("tokenType", anyOf(nullValue(), equalToIgnoringCase("bearer"))).body("expiresIn", anyOf(greaterThan(0), nullValue())).extract().as(Map.class);

        String accessToken = (String) loginResp.get("accessToken");
        String refreshToken = (String) loginResp.get("refreshToken");

        // sanity-check JWT shape (если у вас не JWT — уберите это)
        Assertions.assertTrue(JWT_PATTERN.matcher(accessToken).matches(), "accessToken не похож на JWT");
        Assertions.assertTrue(JWT_PATTERN.matcher(refreshToken).matches(), "refreshToken не похож на JWT");

        // 3) refresh
        var refreshResp = given().contentType(ContentType.JSON).body(Map.of("refreshToken", refreshToken)).when().post("/api/auth/refresh").then().statusCode(200).contentType(ContentType.JSON).body("accessToken", not(isEmptyOrNullString())).body("refreshToken", not(isEmptyOrNullString())).extract().as(Map.class);

        String newAccess = (String) refreshResp.get("accessToken");
        String newRefresh = (String) refreshResp.get("refreshToken");
        Assertions.assertNotEquals(accessToken, newAccess, "ожидаем новый accessToken при refresh");
        Assertions.assertNotEquals(refreshToken, newRefresh, "ожидаем ротацию refreshToken (если реализована)");
    }

    @Test
    void duplicate_register_conflict() {
        String email = "dupe+" + UUID.randomUUID() + "@example.com";
        String password = "Qwe123!@#";

        // первая регистрация
        given().contentType(ContentType.JSON).body(Map.of("email", email, "password", password, "fullName", "User")).when().post("/api/auth/register").then().statusCode(anyOf(is(200), is(201)));

        // повторная регистрация должна вернуть 409 (нужен mapper 23505→409)
        given().contentType(ContentType.JSON).body(Map.of("email", email, "password", password, "fullName", "User")).when().post("/api/auth/register").then().statusCode(409).body("code", anyOf(nullValue(), equalTo("error"), equalTo("conflict"))).body("message", anyOf(containsStringIgnoringCase("email_in_use"), containsStringIgnoringCase("already")));
    }

    @Test
    void login_wrong_password_unauthorized() {
        String email = "wrongpass+" + UUID.randomUUID() + "@example.com";
        String password = "Qwe123!@#";

        // зарегистрироваться
        given().contentType(ContentType.JSON).body(Map.of("email", email, "password", password, "fullName", "User")).when().post("/api/auth/register").then().statusCode(anyOf(is(200), is(201)));

        // логин с неверным паролем → 401
        given().contentType(ContentType.JSON).body(Map.of("email", email, "password", "badPassword123")).when().post("/api/auth/login").then().statusCode(401).body("code", anyOf(nullValue(), equalTo("unauthorized"), equalTo("error")));
    }

    @Test
    void refresh_with_invalid_token_unauthorized() {
        given().contentType(ContentType.JSON).body(Map.of("refreshToken", "this.is.not.a.valid.refresh.token")).when().post("/api/auth/refresh").then().statusCode(anyOf(is(400), is(401))).body("code", anyOf(nullValue(), equalTo("unauthorized"), equalTo("error")));
    }
}
