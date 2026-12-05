package com.parksmart.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parksmart.TestSupport;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test d'intégration REST : serveur Grizzly + Jersey réellement démarré, appels HTTP réels.
 * Vérifie le CRUD et les codes 200, 201, 204, 400, 401, 403, 404, 409.
 */
class RestApiIT {

    private static TestSupport t;
    private static HttpServer server;
    private static String base;
    // HTTP/1.1 explicite : Grizzly ne gère pas la mise à niveau h2c tentée par défaut par HttpClient
    private static final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    private static final ObjectMapper json = new ObjectMapper()
            .enable(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    private static String driverToken, adminToken;

    @BeforeAll
    static void start() throws Exception {
        t = TestSupport.withData();
        base = "http://localhost:" + TestSupport.freePort() + "/api/";
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create(base), new RestApplication(t.ctx));
        driverToken = login(TestSupport.DRIVER_EMAIL);
        adminToken = login(TestSupport.ADMIN_EMAIL);
    }

    @AfterAll
    static void stop() {
        server.shutdownNow();
        t.ctx.close();
    }

    @Test
    void authentification() throws Exception {
        assertEquals(401, send("POST", "auth/login", "{\"email\":\"driver@test.tn\",\"password\":\"mauvais\"}", null).statusCode());
        assertEquals(400, send("POST", "auth/login", "{}", null).statusCode());
        HttpResponse<String> me = send("GET", "auth/me", null, driverToken);
        assertEquals(200, me.statusCode());
        assertEquals("DRIVER", json.readTree(me.body()).get("role").asText());
        assertTrue(!me.body().contains("password"), "le hash du mot de passe n'est jamais exposé");
        HttpResponse<String> reg = send("POST", "auth/register",
                "{\"fullName\":\"Nouveau Conducteur\",\"email\":\"new@test.tn\",\"password\":\"Abcdef12\"}", null);
        assertEquals(201, reg.statusCode());
        assertEquals(409, send("POST", "auth/register",
                "{\"fullName\":\"Nouveau Conducteur\",\"email\":\"new@test.tn\",\"password\":\"Abcdef12\"}", null).statusCode());
    }

    @Test
    void crudParkingsAvecCodesHttp() throws Exception {
        String body = """
                {"code":"PARK050","name":"Parking REST","address":"1 rue REST","city":"Sfax","zone":"Test",
                 "hourlyRate":1.50,"dailyRate":9.00,"covered":true,"evCharging":false}""";
        // sécurité
        assertEquals(401, send("POST", "parkings", body, null).statusCode());
        assertEquals(403, send("POST", "parkings", body, driverToken).statusCode());
        // CREATE -> 201 + Location
        HttpResponse<String> created = send("POST", "parkings", body, adminToken);
        assertEquals(201, created.statusCode(), created.body());
        assertTrue(created.headers().firstValue("Location").orElse("").contains("/parkings/"));
        long id = json.readTree(created.body()).get("id").asLong();
        // READ -> 200
        assertEquals(200, send("GET", "parkings/" + id, null, null).statusCode());
        // UPDATE -> 200
        HttpResponse<String> updated = send("PUT", "parkings/" + id, body.replace("Parking REST", "Parking REST modifié"), adminToken);
        assertEquals(200, updated.statusCode());
        assertEquals("Parking REST modifié", json.readTree(updated.body()).get("name").asText());
        // conflit de code -> 409 ; données invalides -> 400
        assertEquals(409, send("POST", "parkings", body, adminToken).statusCode());
        HttpResponse<String> invalid = send("POST", "parkings", "{\"code\":\"X\",\"hourlyRate\":-1}", adminToken);
        assertEquals(400, invalid.statusCode());
        assertTrue(json.readTree(invalid.body()).get("details").size() >= 5);
        // DELETE -> 204 puis 404
        assertEquals(204, send("DELETE", "parkings/" + id, null, adminToken).statusCode());
        assertEquals(404, send("GET", "parkings/" + id, null, null).statusCode());
        assertEquals(404, send("DELETE", "parkings/" + id, null, adminToken).statusCode());
    }

    @Test
    void crudPlaces() throws Exception {
        HttpResponse<String> created = send("POST", "spots",
                "{\"parkingId\":" + t.medinaId + ",\"code\":\"M-99\",\"level\":0,\"type\":\"PMR\"}", adminToken);
        assertEquals(201, created.statusCode(), created.body());
        long id = json.readTree(created.body()).get("id").asLong();
        assertEquals(200, send("GET", "spots/" + id, null, null).statusCode());
        HttpResponse<String> upd = send("PUT", "spots/" + id,
                "{\"parkingId\":" + t.medinaId + ",\"code\":\"M-99\",\"status\":\"HORS_SERVICE\"}", adminToken);
        assertEquals("HORS_SERVICE", json.readTree(upd.body()).get("status").asText());
        assertEquals(400, send("POST", "spots", "{\"parkingId\":" + t.medinaId + ",\"code\":\"M-98\",\"type\":\"LUXE\"}", adminToken).statusCode());
        assertEquals(204, send("DELETE", "spots/" + id, null, adminToken).statusCode());
        assertEquals(404, send("GET", "spots/" + id, null, null).statusCode());
    }

    @Test
    void cycleDeVieReservation() throws Exception {
        String start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0).toString();
        String body = "{\"spotId\":" + t.centreSpot1 + ",\"startTime\":\"" + start + "\",\"durationHours\":3,\"vehiclePlate\":\"215 TU 4521\"}";
        assertEquals(401, send("POST", "reservations", body, null).statusCode());
        HttpResponse<String> created = send("POST", "reservations", body, driverToken);
        assertEquals(201, created.statusCode(), created.body());
        JsonNode r = json.readTree(created.body());
        long id = r.get("id").asLong();
        assertMoney("7.50", r.get("price"));
        // conflit -> 409
        HttpResponse<String> conflict = send("POST", "reservations", body, adminToken);
        assertEquals(409, conflict.statusCode());
        assertEquals("RESERVATION_CONFLICT", json.readTree(conflict.body()).get("code").asText());
        // JSON mal formé -> 400 ; date mal formée -> 400
        assertEquals(400, send("POST", "reservations", "{ceci n'est pas du json", driverToken).statusCode());
        assertEquals(400, send("POST", "reservations", "{\"spotId\":1,\"startTime\":\"demain\",\"durationHours\":2}", driverToken).statusCode());
        // lecture, ticket, liste
        assertEquals(200, send("GET", "reservations/" + id, null, driverToken).statusCode());
        assertEquals(200, send("GET", "reservations/" + id + "/ticket", null, driverToken).statusCode());
        assertEquals(1, json.readTree(send("GET", "reservations/me", null, driverToken).body()).size());
        assertEquals(200, send("GET", "users/" + t.driverId + "/reservations", null, driverToken).statusCode());
        assertEquals(403, send("GET", "users/" + t.adminId + "/reservations", null, driverToken).statusCode());
        // modification (PUT) -> 200 avec nouveau prix
        HttpResponse<String> upd = send("PUT", "reservations/" + id, "{\"durationHours\":4}", driverToken);
        assertEquals(200, upd.statusCode(), upd.body());
        assertMoney("10.00", json.readTree(upd.body()).get("price"));
        // annulation (DELETE) -> 204, historique conservé
        assertEquals(204, send("DELETE", "reservations/" + id, null, driverToken).statusCode());
        assertEquals("ANNULEE", json.readTree(send("GET", "reservations/" + id, null, driverToken).body()).get("status").asText());
        assertEquals(409, send("DELETE", "reservations/" + id, null, driverToken).statusCode());
        assertEquals(404, send("GET", "reservations/999999", null, adminToken).statusCode());
    }

    @Test
    void rechercheTarifsStatistiquesUtilisateurs() throws Exception {
        HttpResponse<String> search = send("GET", "parkings/search?zone=Centre-ville&duration=2", null, null);
        assertEquals(200, search.statusCode());
        assertMoney("5.00", json.readTree(search.body()).get(0).get("estimatedPrice"));
        assertEquals(400, send("GET", "parkings/search?duration=99", null, null).statusCode());
        assertEquals(400, send("GET", "parkings/search?start=hier", null, null).statusCode());

        assertEquals(200, send("GET", "tariffs", null, null).statusCode());
        assertEquals(200, send("PUT", "tariffs/" + t.medinaId, "{\"hourlyRate\":1.60,\"dailyRate\":11.00}", adminToken).statusCode());
        assertEquals(400, send("PUT", "tariffs/" + t.medinaId, "{\"hourlyRate\":5,\"dailyRate\":1}", adminToken).statusCode());
        assertMoney("3.20", json.readTree(send("GET", "tariffs/quote?parkingId=" + t.medinaId + "&duration=2", null, null).body())
                .get("totalPrice"));

        assertEquals(403, send("GET", "stats", null, driverToken).statusCode());
        assertEquals(200, send("GET", "stats", null, adminToken).statusCode());

        HttpResponse<String> u = send("POST", "users",
                "{\"fullName\":\"Agent Test\",\"email\":\"agent@test.tn\",\"password\":\"Agent1234\",\"role\":\"ADMIN\"}", adminToken);
        assertEquals(201, u.statusCode(), u.body());
        long uid = json.readTree(u.body()).get("id").asLong();
        assertEquals(200, send("PUT", "users/" + uid,
                "{\"fullName\":\"Agent Modifié\",\"email\":\"agent@test.tn\",\"role\":\"DRIVER\",\"active\":false}", adminToken).statusCode());
        assertEquals(204, send("DELETE", "users/" + uid, null, adminToken).statusCode());
        assertEquals(409, send("DELETE", "users/" + t.adminId, null, adminToken).statusCode());
        assertEquals(404, send("GET", "inconnu", null, null).statusCode());
    }

    @Test
    void assistantEtModuleXml() throws Exception {
        HttpResponse<String> a = send("POST", "assistant/ask", "{\"message\":\"parking centre-ville 2 heures pas cher\"}", driverToken);
        assertEquals(200, a.statusCode(), a.body());
        assertEquals("FALLBACK", json.readTree(a.body()).get("mode").asText());
        assertEquals(400, send("POST", "assistant/ask", "{\"message\":\"\"}", driverToken).statusCode());

        assertEquals(403, send("GET", "xml/validate", null, driverToken).statusCode());
        assertTrue(json.readTree(send("GET", "xml/validate", null, adminToken).body()).get("valid").asBoolean());
        assertTrue(!json.readTree(send("GET", "xml/validate?file=invalid", null, adminToken).body()).get("valid").asBoolean());
        assertEquals(5, json.readTree(send("GET", "xml/reservations?statut=CONFIRMEE", null, adminToken).body()).get("count").asInt());
        assertEquals(200, send("GET", "xml/export", null, adminToken).statusCode());
    }

    // ------------------------------------------------------------------ utilitaires

    /** Compare un montant JSON numériquement (7.5 == 7.50). */
    private static void assertMoney(String expected, JsonNode actual) {
        assertEquals(0, new java.math.BigDecimal(expected).compareTo(actual.decimalValue()),
                "montant attendu " + expected + ", obtenu " + actual);
    }

    private static String login(String email) throws Exception {
        HttpResponse<String> r = send("POST", "auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + TestSupport.PASSWORD + "\"}", null);
        assertEquals(200, r.statusCode(), r.body());
        return json.readTree(r.body()).get("token").asText();
    }

    private static HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .header("Content-Type", "application/json; charset=utf-8");
        if (token != null) b.header("Authorization", "Bearer " + token);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
