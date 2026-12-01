package com.festdescans.api.adapter.in.web;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;

import com.festdescans.api.adapter.out.password.Argon2PasswordHasher;
import com.festdescans.api.application.fakes.Fixtures;
import com.festdescans.api.application.port.out.ImageStorageException;
import com.festdescans.api.application.port.out.ImageStorageUnavailableException;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.order.Order;
import com.festdescans.api.domain.order.OrderItem;
import com.festdescans.api.domain.order.OrderStatus;
import com.festdescans.api.domain.order.ProductSummary;
import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductImage;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Migrated from the Node api's test/admin.test.ts, plus the admin endpoints it did not cover. */
class AdminApiTest extends WebTestBase {

    @Autowired
    Argon2PasswordHasher passwords;
    @Autowired
    JwtDecoder jwtDecoder;

    @Nested
    class Users {

        private String userToken() {
            db.admins.put("user-1", new AdminUser("user-1", "shop@festdescans.com", passwords.hash("shop password!"),
                    "Shop", T0.plusSeconds(1), T0, com.festdescans.api.domain.admin.AdminRole.USER, null));
            return "Bearer " + tokens.issue(db.admins.get("user-1"));
        }

        private MvcTestResult json(org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder request,
                String token, String body) {
            return request.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
        }

        @Test
        void anAdminCreatesAUserAndSeesTheTemporaryPasswordOnce() {
            MvcTestResult res = json(mvc.post().uri("/api/admin/users"), bearer(),
                    "{\"email\":\"New@FestDescans.com\",\"name\":\"Nou\",\"role\":\"USER\"}");

            assertThat(res).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                    {"user":{"email":"new@festdescans.com","name":"Nou","role":"USER"},
                     "temporaryPassword":"temp-password-1"}""");
            assertThat(res).bodyJson().doesNotHavePath("$.user.passwordHash");
            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"new@festdescans.com\",\"password\":\"temp-password-1\"}")).hasStatusOk()
                    .bodyJson().extractingPath("$.user.role").isEqualTo("USER");
            assertThat(mvc.get().uri("/api/admin/users").header("Authorization", bearer())).hasStatusOk().bodyJson()
                    .extractingPath("$[*].email").asArray()
                    .containsExactly("admin@festdescans.com", "new@festdescans.com");
        }

        @Test
        void validatesNewUsers() {
            assertThat(json(mvc.post().uri("/api/admin/users"), bearer(), "{\"email\":\"nope\",\"name\":\"X\",\"role\":\"USER\"}"))
                    .hasStatus(400);
            assertThat(json(mvc.post().uri("/api/admin/users"), bearer(),
                    "{\"email\":\"x@festdescans.com\",\"name\":\"X\",\"role\":\"OWNER\"}")).hasStatus(400);
            assertThat(json(mvc.post().uri("/api/admin/users"), bearer(),
                    "{\"email\":\"admin@festdescans.com\",\"name\":\"Dup\",\"role\":\"ADMIN\"}")).hasStatus(409)
                    .bodyJson().isStrictlyEqualTo("{\"message\":\"Ya existe un usuario con este email\"}");
        }

        @Test
        void usersWithRoleUserGet403ButKeepTheRestOfTheBackOffice() {
            String user = userToken();

            assertThat(mvc.get().uri("/api/admin/users").header("Authorization", user)).hasStatus(403).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Solo un administrador puede gestionar usuarios\"}");
            assertThat(json(mvc.post().uri("/api/admin/users"), user,
                    "{\"email\":\"x@festdescans.com\",\"name\":\"X\",\"role\":\"ADMIN\"}")).hasStatus(403);
            assertThat(mvc.delete().uri("/api/admin/users/admin-1").header("Authorization", user)).hasStatus(403);
            assertThat(mvc.post().uri("/api/admin/users/admin-1/reset-password").header("Authorization", user))
                    .hasStatus(403);
            assertThat(mvc.get().uri("/api/admin/products").header("Authorization", user)).hasStatusOk();
            assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", user)).hasStatusOk().bodyJson()
                    .extractingPath("$.role").isEqualTo("USER");
        }

        @Test
        void anAdminEditsResetsAndDeletesOthersButNotThemselves() {
            String user = userToken();

            assertThat(json(mvc.put().uri("/api/admin/users/user-1"), bearer(),
                    "{\"email\":\"botiga@festdescans.com\",\"role\":\"ADMIN\"}")).hasStatusOk().bodyJson()
                    .isLenientlyEqualTo("{\"email\":\"botiga@festdescans.com\",\"name\":\"Shop\",\"role\":\"ADMIN\"}");

            assertThat(mvc.post().uri("/api/admin/users/user-1/reset-password").header("Authorization", bearer()))
                    .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"temporaryPassword\":\"temp-password-1\"}");
            assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", user))
                    .as("the reset ends the user's sessions").hasStatus(401);

            assertThat(mvc.delete().uri("/api/admin/users/admin-1").header("Authorization", bearer())).hasStatus(400)
                    .bodyJson().isStrictlyEqualTo("{\"message\":\"No puedes eliminar tu propio usuario\"}");
            assertThat(json(mvc.put().uri("/api/admin/users/admin-1"), bearer(), "{\"role\":\"USER\"}")).hasStatus(400)
                    .bodyJson().isStrictlyEqualTo("{\"message\":\"No puedes cambiar tu propio rol\"}");
            assertThat(mvc.post().uri("/api/admin/users/admin-1/reset-password").header("Authorization", bearer()))
                    .hasStatus(400);

            assertThat(mvc.delete().uri("/api/admin/users/user-1").header("Authorization", bearer())).hasStatus(204);
            assertThat(mvc.delete().uri("/api/admin/users/user-1").header("Authorization", bearer())).hasStatus(404);
            assertThat(db.admins).containsOnlyKeys("admin-1");
        }

        @Test
        void everyoneChangesTheirOwnEmailWithTheirPassword() {
            String user = userToken();

            MvcTestResult res = json(mvc.put().uri("/api/admin/auth/me"), user,
                    "{\"currentPassword\":\"shop password!\",\"email\":\"Me@FestDescans.com\",\"name\":\"Jo\"}");

            assertThat(res).hasStatusOk().bodyJson().isLenientlyEqualTo(
                    "{\"user\":{\"email\":\"me@festdescans.com\",\"name\":\"Jo\",\"role\":\"USER\"}}");
            assertThat(json(mvc.put().uri("/api/admin/auth/me"), user,
                    "{\"currentPassword\":\"wrong\",\"email\":\"x@festdescans.com\"}")).hasStatus(400).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"La contraseña actual no es correcta\"}");
            assertThat(json(mvc.put().uri("/api/admin/auth/me"), user,
                    "{\"currentPassword\":\"shop password!\",\"email\":\"admin@festdescans.com\"}")).hasStatus(409);
        }
    }

    @Nested
    class ChangePassword {

        private MvcTestResult change(String json, String authorization) {
            var request = mvc.post().uri("/api/admin/auth/password").contentType(MediaType.APPLICATION_JSON).content(json);
            if (authorization != null) {
                request = request.header("Authorization", authorization);
            }
            return request.exchange();
        }

        private void seedAdmin() {
            db.admins.put("admin-1", new AdminUser("admin-1", "admin@festdescans.com", passwords.hash("admin123!"),
                    "Admin", T0, T0));
        }

        @Test
        void changesThePasswordOfTheLoggedInAdmin() throws Exception {
            seedAdmin();

            String oldToken = bearer();
            MvcTestResult res = change("{\"currentPassword\":\"admin123!\",\"newPassword\":\"a much better passphrase\"}",
                    oldToken);
            assertThat(res).hasStatusOk().bodyJson().extractingPath("$.user.email").isEqualTo("admin@festdescans.com");
            String newToken = "Bearer " + com.jayway.jsonpath.JsonPath.read(res.getResponse().getContentAsString(), "$.token");
            // The change ends the other sessions; the returned token keeps this one going.
            assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", newToken)).hasStatusOk();

            assertThat(passwords.matches("a much better passphrase", db.admins.get("admin-1").passwordHash())).isTrue();
            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@festdescans.com\",\"password\":\"admin123!\"}")).hasStatus(401);
            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@festdescans.com\",\"password\":\"a much better passphrase\"}"))
                    .hasStatusOk();
        }

        @Test
        void aWrongCurrentPasswordIs400NotALogout() {
            seedAdmin();

            assertThat(change("{\"currentPassword\":\"wrong\",\"newPassword\":\"a much better passphrase\"}", bearer()))
                    .hasStatus(400).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"La contraseña actual no es correcta\"}");
            assertThat(passwords.matches("admin123!", db.admins.get("admin-1").passwordHash())).isTrue();
        }

        @Test
        void rejectsAWeakOrMissingNewPassword() {
            seedAdmin();

            assertThat(change("{\"currentPassword\":\"admin123!\",\"newPassword\":\"short\"}", bearer()))
                    .hasStatus(400).bodyJson().extractingPath("$.errors.fieldErrors").asMap()
                    .containsOnlyKeys("newPassword");
            assertThat(change("{\"currentPassword\":\"admin123!\"}", bearer())).hasStatus(400);
            assertThat(change("{\"currentPassword\":\"admin123!\",\"newPassword\":\"admin123!\"}", bearer()))
                    .hasStatus(400);
            assertThat(passwords.matches("admin123!", db.admins.get("admin-1").passwordHash())).isTrue();
        }

        @Test
        void requiresAToken() {
            seedAdmin();

            assertThat(change("{\"currentPassword\":\"admin123!\",\"newPassword\":\"a much better passphrase\"}", null))
                    .hasStatus(401);
        }
    }

    @Nested
    class Login {

        @Test
        void returnsATokenForValidCredentials() throws Exception {
            db.admins.put("admin-1", new AdminUser("admin-1", "admin@festdescans.com",
                    passwords.hash("correct-password"), "Admin", T0, T0));

            MvcTestResult res = mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@festdescans.com\",\"password\":\"correct-password\"}").exchange();

            assertThat(res).hasStatusOk().bodyJson().extractingPath("$.user")
                    .isEqualTo(java.util.Map.of("id", "admin-1", "email", "admin@festdescans.com", "name", "Admin", "role", "ADMIN"));
            String token = com.jayway.jsonpath.JsonPath.read(res.getResponse().getContentAsString(), "$.token");
            var jwt = jwtDecoder.decode(token);
            assertThat(jwt.getSubject()).isEqualTo("admin-1");
            assertThat(jwt.getClaimAsString("email")).isEqualTo("admin@festdescans.com");
            assertThat(jwt.getExpiresAt()).isBetween(jwt.getIssuedAt().plusSeconds(8 * 3600 - 1),
                    jwt.getIssuedAt().plusSeconds(8 * 3600 + 1));
        }

        @Test
        void rejectsAWrongPassword() {
            db.admins.put("admin-1", new AdminUser("admin-1", "a@b.com", passwords.hash("right"), "Admin", T0, T0));

            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"a@b.com\",\"password\":\"wrong\"}")).hasStatus(401).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Invalid credentials\"}");
        }

        @Test
        void rejectsAnUnknownUser() {
            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"x@y.com\",\"password\":\"whatever\"}")).hasStatus(401);
        }

        @Test
        void rejectsInvalidInputWithTheSameMessage() {
            assertThat(mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"not-an-email\",\"password\":\"\"}")).hasStatus(400).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Invalid credentials\"}");
        }

        @Test
        void meReturnsTheLoggedInAdmin() {
            db.admins.put("admin-1", new AdminUser("admin-1", "admin@festdescans.com", "x", "Admin", T0, T0));

            assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", bearer())).hasStatusOk().bodyJson()
                    .isStrictlyEqualTo("""
                            {"id":"admin-1","email":"admin@festdescans.com","name":"Admin","role":"ADMIN","createdAt":"2026-11-01T10:00:00Z"}""");
        }

        @Test
        void meIs401WhenTheAdminNoLongerExists() {
            db.admins.remove("admin-1");
            assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", bearer())).hasStatus(401);
        }
    }

    @Nested
    class Contacts {

        @Test
        void listsContacts() {
            db.contacts.put("c1", Fixtures.contact("c1", false, T0));

            assertThat(mvc.get().uri("/api/admin/contacts").header("Authorization", bearer())).hasStatusOk()
                    .bodyJson().isLenientlyEqualTo("{\"data\":[{\"id\":\"c1\"}],\"total\":1}");
        }

        @Test
        void filtersByReadState() {
            db.contacts.put("c1", Fixtures.contact("c1", false, T0));
            db.contacts.put("c2", Fixtures.contact("c2", true, T0));

            assertThat(mvc.get().uri("/api/admin/contacts?read=true").header("Authorization", bearer())).bodyJson()
                    .extractingPath("$.data[*].id").asArray().containsExactly("c2");
            assertThat(mvc.get().uri("/api/admin/contacts?read=false").header("Authorization", bearer())).bodyJson()
                    .extractingPath("$.data[*].id").asArray().containsExactly("c1");
        }

        @Test
        void marksAContactAsRead() {
            db.contacts.put("c1", Fixtures.contact("c1", false, T0));

            assertThat(mvc.patch().uri("/api/admin/contacts/c1/read").header("Authorization", bearer()))
                    .hasStatusOk().bodyJson().extractingPath("$.read").isEqualTo(true);
            assertThat(db.contacts.get("c1").read()).isTrue();
        }

        @Test
        void marking404sForAMissingContact() {
            assertThat(mvc.patch().uri("/api/admin/contacts/missing/read").header("Authorization", bearer()))
                    .hasStatus(404);
        }

        @Test
        void deletesAContact() {
            db.contacts.put("c1", Fixtures.contact("c1", false, T0));

            assertThat(mvc.delete().uri("/api/admin/contacts/c1").header("Authorization", bearer())).hasStatus(204);
            assertThat(db.contacts).isEmpty();
        }

        @Test
        void returns404WhenDeletingAContactThatDoesNotExist() {
            assertThat(mvc.delete().uri("/api/admin/contacts/missing").header("Authorization", bearer()))
                    .hasStatus(404).bodyJson().isStrictlyEqualTo("{\"message\":\"Not found\"}");
        }
    }

    @Nested
    class NotificationRecipients {

        private static final String URL = "/api/admin/notification-recipients";

        private MvcTestResult add(String json) {
            return mvc.post().uri(URL).header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
                    .content(json).exchange();
        }

        @Test
        void listsRecipientsOldestFirst() {
            db.recipients.put("r2", new NotificationRecipient("r2", "b@festdescans.com", T0.plusSeconds(1)));
            db.recipients.put("r1", new NotificationRecipient("r1", "a@festdescans.com", T0));

            assertThat(mvc.get().uri(URL).header("Authorization", bearer())).hasStatusOk().bodyJson()
                    .isStrictlyEqualTo("""
                            [{"id":"r1","email":"a@festdescans.com","createdAt":"2026-11-01T10:00:00Z"},
                             {"id":"r2","email":"b@festdescans.com","createdAt":"2026-11-01T10:00:01Z"}]""");
        }

        @Test
        void addsANormalizedRecipient() {
            assertThat(add("{\"email\":\"Botiga@FestDescans.com\"}")).hasStatus(201).bodyJson()
                    .isLenientlyEqualTo("{\"id\":\"id-1\",\"email\":\"botiga@festdescans.com\"}");
            assertThat(db.recipients.values()).extracting(NotificationRecipient::email)
                    .containsExactly("botiga@festdescans.com");
        }

        @Test
        void rejectsAnInvalidEmail() {
            MvcTestResult res = add("{\"email\":\"not-an-email\"}");

            assertThat(res).hasStatus(400).bodyJson().extractingPath("$.errors.fieldErrors").asMap()
                    .containsOnlyKeys("email");
            assertThat(add("{}")).hasStatus(400);
            assertThat(db.recipients).isEmpty();
        }

        @Test
        void rejectsADuplicateWith409() {
            db.recipients.put("r1", new NotificationRecipient("r1", "botiga@festdescans.com", T0));

            assertThat(add("{\"email\":\"BOTIGA@festdescans.com\"}")).hasStatus(409).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Este email ya está en la lista\"}");
        }

        @Test
        void removesARecipient() {
            db.recipients.put("r1", new NotificationRecipient("r1", "botiga@festdescans.com", T0));

            assertThat(mvc.delete().uri(URL + "/r1").header("Authorization", bearer())).hasStatus(204);
            assertThat(db.recipients).isEmpty();
            assertThat(mvc.delete().uri(URL + "/r1").header("Authorization", bearer())).hasStatus(404);
        }
    }

    @Nested
    class Products {

        private static final String NEW_PRODUCT = """
                {"name":"Coixí","slug":"coixi","price":49.99,"category":"PILLOW",
                 "sizes":[{"width":70,"length":40,"price":49.99}]}""";

        private MvcTestResult post(String json) {
            return mvc.post().uri("/api/admin/products").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
        }

        @Test
        void createsAProduct() {
            MvcTestResult res = post(NEW_PRODUCT);

            assertThat(res).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                    {"name":"Coixí","slug":"coixi","price":49.99,"category":"PILLOW","featured":false,
                     "sizes":[{"width":70,"length":40,"price":49.99}],"images":[]}""");
            assertThat(db.products.values()).singleElement().extracting(Product::slug).isEqualTo("coixi");
        }

        @Test
        void rejectsInvalidProducts() {
            assertThat(post("{\"name\":\"Coixí\"}")).hasStatus(400).bodyJson().extractingPath("$.errors.fieldErrors")
                    .asMap().containsOnlyKeys("slug", "price", "category");
            assertThat(post(NEW_PRODUCT.replace("coixi", "Coixí Bo"))).hasStatus(400);
            assertThat(post(NEW_PRODUCT.replace("\"PILLOW\"", "\"SOFA\""))).hasStatus(400);
            assertThat(post(NEW_PRODUCT.replace("\"price\":49.99,\"category\"", "\"price\":-1,\"category\"")))
                    .hasStatus(400);
            assertThat(db.products).isEmpty();
        }

        @Test
        void createsAndUpdatesTranslations() {
            MvcTestResult created = post("""
                    {"name":"Almohada","slug":"almohada","price":49.99,"category":"PILLOW",
                     "translations":{"ca":{"name":"Coixí","description":"Viscoelàstic"}}}""");

            assertThat(created).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                    {"name":"Almohada","translations":{"ca":{"name":"Coixí","description":"Viscoelàstic"}}}""");
            String id = db.products.values().iterator().next().id();

            assertThat(mvc.put().uri("/api/admin/products/" + id).header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"price\":55}")).hasStatusOk().bodyJson()
                    .extractingPath("$.translations.ca.name").isEqualTo("Coixí");
            assertThat(mvc.put().uri("/api/admin/products/" + id).header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"translations\":{\"ca\":{\"name\":\"\",\"description\":\"Només text\"}}}"))
                    .hasStatusOk().bodyJson()
                    .isLenientlyEqualTo("{\"translations\":{\"ca\":{\"name\":null,\"description\":\"Només text\"}}}");
            assertThat(mvc.put().uri("/api/admin/products/" + id).header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"translations\":{\"ca\":null}}"))
                    .hasStatusOk().bodyJson().extractingPath("$.translations").isEqualTo(java.util.Map.of());
        }

        @Test
        void rejectsUnsupportedLanguagesAndTooLongNames() {
            assertThat(post(NEW_PRODUCT.replace("\"sizes\"", "\"translations\":{\"en\":{\"name\":\"Pillow\"}},\"sizes\"")))
                    .hasStatus(400);
            assertThat(post(NEW_PRODUCT.replace("\"sizes\"",
                    "\"translations\":{\"ca\":{\"name\":\"" + "x".repeat(201) + "\"}},\"sizes\""))).hasStatus(400);
            assertThat(db.products).isEmpty();
        }

        @Test
        void rejectsADuplicateSlugWith409() {
            db.products.put("p1", Fixtures.product("p1", "coixi", "10"));

            assertThat(post(NEW_PRODUCT)).hasStatus(409);
        }

        @Test
        void getsAndListsProducts() {
            db.products.put("p1", Fixtures.withImagesAndSizes(Fixtures.product("p1", "a", "10")));

            assertThat(mvc.get().uri("/api/admin/products/p1").header("Authorization", bearer())).hasStatusOk()
                    .bodyJson().extractingPath("$.images[*].id").asArray().containsExactly("img-1", "img-2");
            assertThat(mvc.get().uri("/api/admin/products/nope").header("Authorization", bearer())).hasStatus(404);
            assertThat(mvc.get().uri("/api/admin/products?pageSize=1000").header("Authorization", bearer()))
                    .bodyJson().isLenientlyEqualTo("{\"total\":1,\"pageSize\":100}");
        }

        @Test
        void updatesOnlyTheGivenFieldsAndReplacesSizes() {
            db.products.put("p1", Fixtures.withImagesAndSizes(Fixtures.product("p1", "a", "10")));

            MvcTestResult res = mvc.put().uri("/api/admin/products/p1").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"price\":12.5,\"sizes\":[{\"width\":160,\"length\":200,\"price\":700}]}").exchange();

            assertThat(res).hasStatusOk().bodyJson().isLenientlyEqualTo(
                    "{\"slug\":\"a\",\"price\":12.50,\"sizes\":[{\"width\":160,\"length\":200,\"price\":700.00}]}");
            assertThat(db.products.get("p1").images()).hasSize(2);
            assertThat(mvc.put().uri("/api/admin/products/nope").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).hasStatus(404);
        }

        @Test
        void deletesAProductUnlessItHasOrders() {
            db.products.put("p1", Fixtures.product("p1", "a", "10"));
            db.products.put("p2", Fixtures.product("p2", "b", "10"));
            db.customers.put("cu1", Fixtures.customer("cu1", "joan@example.com"));
            db.orders.put("o1", new Order("o1", db.customers.get("cu1"),
                    List.of(new OrderItem("i1", "o1", new ProductSummary("p2", "b", BigDecimal.TEN), 1, BigDecimal.TEN)),
                    OrderStatus.PENDING, null, T0, T0));

            assertThat(mvc.delete().uri("/api/admin/products/p1").header("Authorization", bearer())).hasStatus(204);
            assertThat(mvc.delete().uri("/api/admin/products/p1").header("Authorization", bearer())).hasStatus(404);
            assertThat(mvc.delete().uri("/api/admin/products/p2").header("Authorization", bearer())).hasStatus(409)
                    .bodyJson().isStrictlyEqualTo(
                            "{\"message\":\"No se puede eliminar: el producto tiene pedidos asociados\"}");
        }
    }

    @Nested
    class ProductImages {

        private MvcTestResult upload(String productId, byte[] content) {
            return mvc.post().uri("/api/admin/products/" + productId + "/images").header("Authorization", bearer())
                    .multipart().file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", content))
                    .param("alt", "Vista frontal").exchange();
        }

        @Test
        void uploadsAPicture() {
            db.products.put("p1", Fixtures.product("p1", "a", "10"));

            assertThat(upload("p1", Fixtures.JPEG)).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                    {"id":"p1","images":[{"id":"id-1","url":"https://media.test/products/p1/id-1.jpg",
                      "alt":"Vista frontal","position":0,"productId":"p1"}]}""");
            assertThat(storage.stored()).containsOnlyKeys("products/p1/id-1.jpg");
            assertThat(db.products.get("p1").images()).hasSize(1);
        }

        @Test
        void requiresAnAdminToken() {
            db.products.put("p1", Fixtures.product("p1", "a", "10"));

            assertThat(mvc.post().uri("/api/admin/products/p1/images").multipart()
                    .file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", Fixtures.JPEG))).hasStatus(401);
            assertThat(mvc.delete().uri("/api/admin/products/p1/images/x")).hasStatus(401);
            assertThat(mvc.put().uri("/api/admin/products/p1/images/order").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"imageIds\":[]}")).hasStatus(401);
            assertThat(storage.stored()).isEmpty();
        }

        @Test
        void rejectsWhatIsNotAPicture() {
            db.products.put("p1", Fixtures.product("p1", "a", "10"));

            assertThat(upload("p1", "<svg/>".getBytes())).hasStatus(415).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Formato no admitido: usa JPEG, PNG o WebP\"}");
            assertThat(upload("p1", new byte[0])).hasStatus(400);
            assertThat(mvc.post().uri("/api/admin/products/p1/images").header("Authorization", bearer()).multipart()
                    .param("alt", "sense fitxer")).hasStatus(400);
            assertThat(mvc.post().uri("/api/admin/products/p1/images").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).hasStatus(415);
            assertThat(storage.stored()).isEmpty();
        }

        @Test
        void mapsMissingProductsFullProductsAndStorageErrors() {
            assertThat(upload("nope", Fixtures.JPEG)).hasStatus(404);

            db.products.put("p1", Fixtures.product("p1", "a", "10"));
            for (int i = 0; i < Product.MAX_IMAGES; i++) {
                assertThat(upload("p1", Fixtures.JPEG)).hasStatus(201);
            }
            assertThat(upload("p1", Fixtures.JPEG)).hasStatus(409).bodyJson()
                    .isStrictlyEqualTo("{\"message\":\"Máximo 10 imágenes por producto\"}");

            db.products.put("p2", Fixtures.product("p2", "b", "10"));
            storage.failWith(new ImageStorageUnavailableException());
            assertThat(upload("p2", Fixtures.JPEG)).hasStatus(503);
            storage.failWith(new ImageStorageException("disk full"));
            assertThat(upload("p2", Fixtures.JPEG)).hasStatus(502);
            assertThat(db.products.get("p2").images()).isEmpty();
        }

        @Test
        void deletesAPicture() {
            db.products.put("p1", Fixtures.withImagesAndSizes(Fixtures.product("p1", "a", "10")));

            assertThat(mvc.delete().uri("/api/admin/products/p1/images/img-1").header("Authorization", bearer()))
                    .hasStatus(204);
            assertThat(db.products.get("p1").images()).extracting(ProductImage::id).containsExactly("img-2");
            assertThat(storage.deleted()).containsExactly("/a.jpg");
            assertThat(mvc.delete().uri("/api/admin/products/p1/images/img-1").header("Authorization", bearer()))
                    .hasStatus(404);
        }

        @Test
        void reordersPictures() {
            db.products.put("p1", Fixtures.withImagesAndSizes(Fixtures.product("p1", "a", "10")));

            assertThat(mvc.put().uri("/api/admin/products/p1/images/order").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"imageIds\":[\"img-2\",\"img-1\"]}"))
                    .hasStatusOk().bodyJson().extractingPath("$.images[*].id").asArray()
                    .containsExactly("img-2", "img-1");
            assertThat(mvc.put().uri("/api/admin/products/p1/images/order").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"imageIds\":[\"img-2\"]}")).hasStatus(400);
            assertThat(mvc.put().uri("/api/admin/products/p1/images/order").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).hasStatus(400);
            assertThat(mvc.put().uri("/api/admin/products/nope/images/order").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"imageIds\":[]}")).hasStatus(404);
        }
    }

    @Nested
    class Orders {

        private void seedOrder() {
            db.products.put("p1", Fixtures.product("p1", "a", "120.00"));
            db.customers.put("cu1", Fixtures.customer("cu1", "joan@example.com"));
            db.orders.put("o1", new Order("o1", db.customers.get("cu1"),
                    List.of(new OrderItem("i1", "o1", new ProductSummary("p1", "Product p1", new BigDecimal("120.00")),
                            2, new BigDecimal("110.00"))),
                    OrderStatus.PENDING, "Matí", T0, T0));
        }

        @Test
        void listsOrdersWithCustomerAndProducts() {
            seedOrder();

            MvcTestResult res = mvc.get().uri("/api/admin/orders").header("Authorization", bearer()).exchange();

            assertThat(res).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                    {"total":1,"data":[{"id":"o1","customerId":"cu1","status":"PENDING","notes":"Matí",
                      "customer":{"id":"cu1","email":"joan@example.com"},
                      "items":[{"id":"i1","orderId":"o1","productId":"p1","quantity":2,"unitPrice":110.00,
                                "product":{"id":"p1","name":"Product p1","price":120.00}}]}]}""");
            assertThat(mvc.get().uri("/api/admin/orders?status=CONFIRMED").header("Authorization", bearer()))
                    .bodyJson().extractingPath("$.total").isEqualTo(0);
        }

        @Test
        void changesTheStatus() {
            seedOrder();

            assertThat(mvc.patch().uri("/api/admin/orders/o1/status").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                    .hasStatusOk().bodyJson().isLenientlyEqualTo("{\"id\":\"o1\",\"status\":\"CONFIRMED\"}");
            assertThat(db.orders.get("o1").status()).isEqualTo(OrderStatus.CONFIRMED);
        }

        @Test
        void rejectsAnInvalidStatusAndAMissingOrder() {
            seedOrder();

            assertThat(mvc.patch().uri("/api/admin/orders/o1/status").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SHIPPED\"}"))
                    .hasStatus(400).bodyJson().isStrictlyEqualTo("{\"message\":\"Invalid status\"}");
            assertThat(mvc.patch().uri("/api/admin/orders/nope/status").header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}")).hasStatus(404);
        }
    }
}
