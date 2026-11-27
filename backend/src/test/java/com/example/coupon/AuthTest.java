package com.example.coupon;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void 가입하고_로그인하면_토큰으로_내_정보를_볼_수_있다() throws Exception {
        String email = randomEmail();
        signup(email, "password123").andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"));

        String token = token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(email, "password123")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
        mvc.perform(get("/api/me/coupons").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void 비밀번호가_틀리면_401() throws Exception {
        String email = randomEmail();
        signup(email, "password123");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body(email, "wrong-pass")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 같은_이메일로_두번_가입하면_409() throws Exception {
        String email = randomEmail();
        signup(email, "password123").andExpect(status().isCreated());
        signup(email, "password123").andExpect(status().isConflict());
    }

    @Test
    void 잘못된_이메일이나_짧은_비밀번호는_400() throws Exception {
        signup("not-an-email", "password123").andExpect(status().isBadRequest());
        signup(randomEmail(), "short").andExpect(status().isBadRequest());
    }

    @Test
    void 로그인_없이_쿠폰을_받으면_401() throws Exception {
        mvc.perform(post("/api/coupons/1/issue")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/coupons/1/issue").header("Authorization", "Bearer 가짜토큰"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 일반_회원은_쿠폰을_만들_수_없고_관리자는_만들_수_있다() throws Exception {
        String user = token(signup(randomEmail(), "password123").andReturn().getResponse().getContentAsString());
        String coupon = "{\"name\":\"테스트\",\"totalQuantity\":10}";
        mvc.perform(post("/api/coupons").header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON).content(coupon))
                .andExpect(status().isForbidden());

        String admin = adminToken();
        mvc.perform(post("/api/coupons").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(coupon))
                .andExpect(status().isOk());
    }

    @Test
    void 회원가입으로는_관리자가_될_수_없다() throws Exception {
        // 관리자 이메일은 이미 시작 때 만들어져 가입이 막히고, 다른 이메일은 항상 USER다.
        signup("admin@example.com", "password123").andExpect(status().isConflict());
        signup("ADMIN@Example.com", "password123").andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body("admin@example.com", "admin-password-for-tests")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void 로그인한_회원이_쿠폰을_받으면_내_쿠폰함에_보인다() throws Exception {
        String admin = adminToken();
        String couponRes = mvc.perform(post("/api/coupons").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"내쿠폰\",\"totalQuantity\":5}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long couponId = json.readTree(couponRes).get("id").asLong();

        String user = token(signup(randomEmail(), "password123").andReturn().getResponse().getContentAsString());
        mvc.perform(post("/api/coupons/" + couponId + "/issue").header("Authorization", "Bearer " + user))
                .andExpect(status().isOk());
        mvc.perform(post("/api/coupons/" + couponId + "/issue").header("Authorization", "Bearer " + user))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/me/coupons").header("Authorization", "Bearer " + user))
                .andExpect(jsonPath("$[0].name").value("내쿠폰"));
    }

    private org.springframework.test.web.servlet.ResultActions signup(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body(email, password)));
    }

    // 관리자는 테스트 설정(app.admin-email/admin-password)으로 서버 시작 때 만들어져 있다.
    private String adminToken() throws Exception {
        return token(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body("admin@example.com", "admin-password-for-tests"))).andReturn().getResponse().getContentAsString());
    }

    private String token(String response) throws Exception {
        return json.readTree(response).get("token").asText();
    }

    private String body(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String randomEmail() {
        return UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }
}
