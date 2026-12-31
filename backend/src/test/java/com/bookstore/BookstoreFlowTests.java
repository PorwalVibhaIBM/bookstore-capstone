package com.bookstore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class BookstoreFlowTests {

    private static final String GOOD_CARD = """
            {"card":{"cardNumber":"4242424242424242","expMonth":12,"expYear":2099,"cvv":"123","nameOnCard":"Test User"}}""";
    private static final String DECLINED_CARD = """
            {"card":{"cardNumber":"4000000000000002","expMonth":12,"expYear":2099,"cvv":"123","nameOnCard":"Test User"}}""";
    private static final String ADDRESS = """
            {"fullName":"Test User","line1":"1 Main St","city":"Pune","state":"MH","postalCode":"411001","country":"India"}""";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    // ---------- helpers ----------

    private Cookie register() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\",\"fullName\":\"Test User\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.giftPoints").value(100))
                .andReturn();
        Cookie cookie = r.getResponse().getCookie("bookstore_session");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        return cookie;
    }

    private long createAddress(Cookie c) throws Exception {
        String body = mvc.perform(post("/api/addresses").cookie(c).contentType(MediaType.APPLICATION_JSON).content(ADDRESS))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void addToCart(Cookie c, long bookId, int qty) throws Exception {
        mvc.perform(post("/api/cart/items").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + bookId + ",\"quantity\":" + qty + "}"))
                .andExpect(status().isOk());
    }

    private long checkout(Cookie c, long addressId, int points) throws Exception {
        String body = mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + addressId + ",\"giftPoints\":" + points + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.payment.provider").value("SANDBOX"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.order.id")).longValue();
    }

    private int stock(long bookId) {
        return jdbc.queryForObject("select stock from books where id = ?", Integer.class, bookId);
    }

    private int giftPoints(Cookie c) throws Exception {
        String body = mvc.perform(get("/api/auth/me").cookie(c)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.giftPoints");
    }

    // ---------- tests ----------

    @Test
    void catalogueIsPublicAndFilterable() throws Exception {
        mvc.perform(get("/api/books?size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(24))
                .andExpect(jsonPath("$.content[0].estimatedDelivery").exists());
        mvc.perform(get("/api/categories")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
        mvc.perform(get("/api/brands")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/api/books?q=clean code")).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Clean Code"));
        mvc.perform(get("/api/books?q=100%")).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/books?categoryId=3&sort=price_desc")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Learning Python"));
        mvc.perform(get("/api/books/1/related")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/books/99999")).andExpect(status().isNotFound());
    }

    @Test
    void protectedEndpointsRequireSignIn() throws Exception {
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        // a stale/invalid cookie must not break public endpoints
        mvc.perform(get("/api/books").cookie(new Cookie("bookstore_session", "garbage")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/cart").cookie(new Cookie("bookstore_session", "garbage")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authValidationAndDuplicates() throws Exception {
        String email = "dup-" + UUID.randomUUID() + "@example.com";
        String body = "{\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\",\"fullName\":\"Dup\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email.toUpperCase() + "\",\"password\":\"Passw0rd!x\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void purchaseWithGiftPointsThenCancelRestoresEverything() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        int stockBefore = stock(1);

        addToCart(c, 1, 2); // 2 x 11.99 = 23.98
        addToCart(c, 6, 1); // 14.99 -> subtotal 38.97
        mvc.perform(get("/api/cart").cookie(c)).andExpect(jsonPath("$.subtotal").value(38.97))
                .andExpect(jsonPath("$.itemCount").value(3));

        long orderId = checkout(c, addressId, 50); // 50 points = $5.00 off -> total 33.97, earns 3
        assertThat(stock(1)).isEqualTo(stockBefore - 2);
        assertThat(giftPoints(c)).isEqualTo(50);
        mvc.perform(get("/api/cart").cookie(c)).andExpect(jsonPath("$.items.length()").value(0));

        mvc.perform(post("/api/orders/" + orderId + "/pay").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(GOOD_CARD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.total").value(33.97))
                .andExpect(jsonPath("$.pointsEarned").value(3))
                .andExpect(jsonPath("$.paymentMethodDetail").value("Visa ending in 4242"))
                .andExpect(jsonPath("$.cancellable").value(true));
        assertThat(giftPoints(c)).isEqualTo(53);

        // paying twice is rejected
        mvc.perform(post("/api/orders/" + orderId + "/pay").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(GOOD_CARD)).andExpect(status().isConflict());

        // history, buy again and recommendations
        mvc.perform(get("/api/orders").cookie(c)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].items.length()").value(2));
        mvc.perform(post("/api/orders/" + orderId + "/buy-again").cookie(c))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(2));
        mvc.perform(get("/api/recommendations").cookie(c)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4)) // the other four Fiction books
                .andExpect(jsonPath("$[?(@.category.slug != 'fiction')]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == 1 || @.id == 6)]").isEmpty()); // already bought

        // cancel within 48h: stock, redeemed points restored; earned points taken back
        mvc.perform(post("/api/orders/" + orderId + "/cancel").cookie(c))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(stock(1)).isEqualTo(stockBefore);
        assertThat(giftPoints(c)).isEqualTo(100);
        mvc.perform(post("/api/orders/" + orderId + "/cancel").cookie(c)).andExpect(status().isConflict());
    }

    @Test
    void declinedCardKeepsOrderPendingAndCanBeRetried() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        addToCart(c, 2, 1);
        long orderId = checkout(c, addressId, 0);

        mvc.perform(post("/api/orders/" + orderId + "/pay").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(DECLINED_CARD))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.detail").value("Your card was declined"));
        mvc.perform(get("/api/orders/" + orderId).cookie(c)).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));

        mvc.perform(post("/api/orders/" + orderId + "/pay").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(GOOD_CARD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void cancellationIsRefusedAfter48Hours() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        addToCart(c, 3, 1);
        long orderId = checkout(c, addressId, 0);
        mvc.perform(post("/api/orders/" + orderId + "/pay").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content(GOOD_CARD)).andExpect(status().isOk());

        jdbc.update("update orders set created_at = created_at - interval '49' hour where id = ?", orderId);

        mvc.perform(get("/api/orders/" + orderId).cookie(c)).andExpect(jsonPath("$.cancellable").value(false));
        mvc.perform(post("/api/orders/" + orderId + "/cancel").cookie(c)).andExpect(status().isConflict());
    }

    @Test
    void giftPointRulesAreEnforced() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        addToCart(c, 7, 1); // 16.99 -> max 50% = 8.49 => 84 points, but the user only has 100

        mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + addressId + ",\"giftPoints\":85}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + addressId + ",\"giftPoints\":-1}"))
                .andExpect(status().isBadRequest());
        checkout(c, addressId, 84);
    }

    @Test
    void cartRulesAndOwnership() throws Exception {
        Cookie c = register();
        mvc.perform(post("/api/cart/items").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":4,\"quantity\":21}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/cart/items").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":99999,\"quantity\":1}")).andExpect(status().isNotFound());
        addToCart(c, 4, 1);
        mvc.perform(put("/api/cart/items/4").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].quantity").value(3));
        mvc.perform(delete("/api/cart/items/4").cookie(c))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));

        // checkout with an empty cart, and with someone else's address
        Cookie other = register();
        long othersAddress = createAddress(other);
        mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":" + othersAddress + ",\"giftPoints\":0}")).andExpect(status().isBadRequest());
        addToCart(c, 4, 1);
        mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":" + othersAddress + ",\"giftPoints\":0}")).andExpect(status().isNotFound());

        // another customer cannot see or touch the order
        long myAddress = createAddress(c);
        long orderId = checkout(c, myAddress, 0);
        mvc.perform(get("/api/orders/" + orderId).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(post("/api/orders/" + orderId + "/cancel").cookie(other)).andExpect(status().isNotFound());
    }

    @Test
    void insufficientStockIsRejectedAtCheckout() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        addToCart(c, 5, 2);
        jdbc.update("update books set stock = 1 where id = 5");
        mvc.perform(post("/api/orders").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + addressId + ",\"giftPoints\":0}"))
                .andExpect(status().isConflict());
        jdbc.update("update books set stock = 28 where id = 5");
    }

    @Test
    void unpaidOrdersExpireAndReleaseReservation() throws Exception {
        Cookie c = register();
        long addressId = createAddress(c);
        int before = stock(8);
        addToCart(c, 8, 2);
        long orderId = checkout(c, addressId, 20);
        assertThat(stock(8)).isEqualTo(before - 2);

        jdbc.update("update orders set created_at = created_at - interval '2' hour where id = ?", orderId);
        expiryJob.expireUnpaidOrders();

        assertThat(stock(8)).isEqualTo(before);
        assertThat(giftPoints(c)).isEqualTo(100);
        mvc.perform(get("/api/orders/" + orderId).cookie(c)).andExpect(jsonPath("$.status").value("EXPIRED"));
    }

    @Autowired
    com.bookstore.service.OrderExpiryJob expiryJob;
}
