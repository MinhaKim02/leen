package com.leen.poc.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leen.poc.repository.CreatorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;

import static com.leen.poc.config.SecurityConfigTest.SECRET;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "leen.supabase.url=https://test-project.supabase.co",
        "leen.supabase.jwt-secret=" + SECRET})
@AutoConfigureMockMvc
class ConversationControllerTest {

    @Autowired MockMvc mvc;
    @Autowired CreatorRepository creators;
    final ObjectMapper json = new ObjectMapper();

    String alice, bob;
    long itemId;

    @BeforeEach
    void setUp() throws Exception {
        alice = ShortlistControllerTest.token(UUID.randomUUID().toString());
        bob = ShortlistControllerTest.token(UUID.randomUUID().toString());
        long creatorId = creators.findAll().get(0).getId();
        String res = mvc.perform(post("/api/shortlist").header("Authorization", alice).contentType("application/json")
                        .content("{\"category\":\"skincare\",\"country\":\"US\",\"budget\":1500,\"goal\":\"aware\",\"creatorId\":" + creatorId + "}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        itemId = json.readTree(res).get("id").asLong();
    }

    JsonNode thread(String who) throws Exception {
        return json.readTree(mvc.perform(get("/api/shortlist/" + itemId + "/thread").header("Authorization", who))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    ResultActions send(String direction, String body) throws Exception {
        return mvc.perform(post("/api/shortlist/" + itemId + "/messages").header("Authorization", alice).contentType("application/json")
                .content(json.writeValueAsString(java.util.Map.of("direction", direction, "body", body))));
    }

    static String cond(JsonNode t, String field) {
        for (JsonNode c : t.get("conditions")) if (c.get("field").asText().equals(field)) return c.get("status").asText();
        return null;
    }

    @Test
    void 아무것도_보내지_않았으면_첫_제안_메일_초안을_준다() throws Exception {
        JsonNode t = thread(alice);
        assertEquals(0, t.get("messages").size());
        assertEquals(12, t.get("conditions").size());
        String en = t.get("draft").get("text").asText();
        assertTrue(en.startsWith("Hi " + t.get("item").get("name").asText()));
        assertTrue(en.contains("Your rate for one video"));
        assertFalse(t.get("draft").get("ko").asText().contains("·"));
        assertTrue(en.contains("Our budget is around [$"));
        assertTrue(t.get("nudge").isNull());
    }

    @Test
    void 보내고_답이_없으면_다시_물어볼_짧은_메일을_준다() throws Exception {
        send("OUT", "Hi! We'd love to send you our new serum.").andExpect(status().isOk());
        JsonNode t = thread(alice);
        assertTrue(t.get("nudge").get("text").asText().contains("Just following up"));
        assertTrue(t.get("nudge").get("subject").asText().startsWith("Re: "));

        send("IN", "Sounds good! My rate is $800.").andExpect(status().isOk());
        assertTrue(thread(alice).get("nudge").isNull());
    }

    @Test
    void 답장을_쌓을수록_조건이_채워지고_상태가_앞으로_간다() throws Exception {
        send("OUT", "Hi! We'd love to send you our new serum.").andExpect(status().isOk());
        assertEquals("CONTACTED", thread(alice).get("item").get("status").asText());

        JsonNode t = json.readTree(send("IN", "Hi! I'd love to make 1 video for your serum. My rate is $800. I can post it sometime next month.")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals("NEGOTIATING", t.get("item").get("status").asText());
        assertEquals("확정", cond(t, "보수"));
        assertEquals("불명확", cond(t, "게시 일정"));
        assertTrue(t.get("draft").get("text").asText().contains("Which exact date works best for the post?"));

        // 다음 답장에서 날짜를 정하면 확정으로 바뀌고, 언급하지 않은 보수는 그대로 남는다
        t = json.readTree(send("IN", "The post date will be March 14.").andReturn().getResponse().getContentAsString());
        assertEquals("확정", cond(t, "게시 일정"));
        assertEquals("확정", cond(t, "보수"));
        assertEquals(3, t.get("messages").size());
    }

    @Test
    void 확정하면_할_일이_날짜와_함께_생기고_더_기록할_수_없다() throws Exception {
        send("IN", "My rate is $800.").andExpect(status().isOk());
        String body = "{\"fee\":\"$800\",\"deliverables\":\"유튜브 영상 1개\",\"postDate\":\"2027-03-14\",\"paymentDate\":\"2027-03-28\"}";
        JsonNode t = json.readTree(mvc.perform(post("/api/shortlist/" + itemId + "/confirm").header("Authorization", alice)
                .contentType("application/json").content(body)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        assertEquals("CONFIRMED", t.get("item").get("status").asText());
        JsonNode tasks = t.get("agreement").get("tasks");
        assertEquals(5, tasks.size());
        assertEquals("2027-02-28", tasks.get(0).get("due").asText());
        assertEquals("2027-03-21", tasks.get(4).get("due").asText());

        mvc.perform(patch("/api/tasks/" + tasks.get(0).get("id").asLong()).header("Authorization", alice)
                .contentType("application/json").content("{\"done\":true}")).andExpect(status().isOk());
        assertTrue(thread(alice).get("agreement").get("tasks").get(0).get("done").asBoolean());

        send("IN", "One more thing").andExpect(status().isConflict());
        mvc.perform(post("/api/shortlist/" + itemId + "/confirm").header("Authorization", alice)
                .contentType("application/json").content(body)).andExpect(status().isConflict());
    }

    @Test
    void 남의_후보_대화는_볼_수도_쓸_수도_없다() throws Exception {
        mvc.perform(get("/api/shortlist/" + itemId + "/thread").header("Authorization", bob)).andExpect(status().isNotFound());
        mvc.perform(post("/api/shortlist/" + itemId + "/messages").header("Authorization", bob).contentType("application/json")
                .content("{\"direction\":\"IN\",\"body\":\"hi\"}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/shortlist/" + itemId + "/thread")).andExpect(status().isUnauthorized());
    }

    ResultActions offer(String who, String body) throws Exception {
        return mvc.perform(put("/api/shortlist/" + itemId + "/offer").header("Authorization", who).contentType("application/json").content(body));
    }

    @Test
    void 제안을_정하기_전에는_추정_단가로_만든_가격을_미리_채워_준다() throws Exception {
        JsonNode o = thread(alice).get("offer");
        assertFalse(o.get("saved").asBoolean());
        assertTrue(o.get("amount").isNull());
        assertTrue(o.get("suggested").asLong() >= 100);
        assertTrue(List.of("USD", "JPY").contains(o.get("currency").asText()));
    }

    @Test
    void 제안을_정하면_첫_메일에_제품_홍보_영상_가격이_들어간다() throws Exception {
        String cur = thread(alice).get("offer").get("currency").asText();
        offer(alice, "{\"productName\":\"Daily Sun Gel\",\"productUrl\":\"https://leen.example/sun\",\"videoUrl\":\"https://youtu.be/abc\",\"amount\":900,\"currency\":\"" + cur + "\"}")
                .andExpect(status().isOk());

        JsonNode t = thread(alice);
        assertTrue(t.get("offer").get("saved").asBoolean());
        assertEquals(900, t.get("offer").get("amount").asLong());
        String text = t.get("draft").get("text").asText();
        String ko = t.get("draft").get("ko").asText();
        assertTrue(text.contains("https://leen.example/sun"));
        assertTrue(text.contains("https://youtu.be/abc"));
        assertTrue(text.contains("Daily Sun Gel"));
        assertTrue(ko.contains("900"), ko);
        assertTrue(ko.contains("이 금액이 괜찮으신지"));
        assertFalse(text.contains("[website or Instagram]") || text.contains("[ウェブサイトまたはInstagram]"));
        assertFalse(ko.contains("·"));
    }

    @Test
    void 제안의_제품과_홍보_영상은_같은_캠페인의_다음_후보에게_미리_채워진다() throws Exception {
        offer(alice, "{\"productName\":\"Daily Sun Gel\",\"videoUrl\":\"https://youtu.be/abc\",\"amount\":900,\"currency\":\"USD\"}")
                .andExpect(status().isOk());
        long other = creators.findAll().get(1).getId();
        String res = mvc.perform(post("/api/shortlist").header("Authorization", alice).contentType("application/json")
                        .content("{\"category\":\"skincare\",\"country\":\"US\",\"budget\":1500,\"goal\":\"aware\",\"creatorId\":" + other + "}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long next = json.readTree(res).get("id").asLong();

        JsonNode o = json.readTree(mvc.perform(get("/api/shortlist/" + next + "/thread").header("Authorization", alice))
                .andReturn().getResponse().getContentAsString()).get("offer");
        assertEquals("Daily Sun Gel", o.get("productName").asText());
        assertEquals("https://youtu.be/abc", o.get("videoUrl").asText());
        assertFalse(o.get("saved").asBoolean(), "가격은 사람마다 따로 정한다");
    }

    @Test
    void 제안은_가격이_있어야_하고_링크는_http로_시작해야_하며_첫_메일_뒤에는_바꿀_수_없다() throws Exception {
        offer(alice, "{\"amount\":0,\"currency\":\"USD\"}").andExpect(status().isBadRequest());
        offer(alice, "{\"amount\":500,\"currency\":\"USD\",\"productUrl\":\"javascript:alert(1)\"}").andExpect(status().isBadRequest());
        offer(alice, "{\"amount\":500,\"currency\":\"KRW\"}").andExpect(status().isBadRequest());
        offer(bob, "{\"amount\":500,\"currency\":\"USD\"}").andExpect(status().isNotFound());

        send("OUT", "Hi! We'd love to send you our new serum.").andExpect(status().isOk());
        offer(alice, "{\"amount\":500,\"currency\":\"USD\"}").andExpect(status().isConflict());
    }
}
