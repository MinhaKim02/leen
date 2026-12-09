package com.leen.poc.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leen.poc.domain.ShortlistItem;
import com.leen.poc.domain.ShortlistStatus;
import com.leen.poc.repository.CreatorRepository;
import com.leen.poc.repository.ShortlistItemRepository;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.util.UUID;

import static com.leen.poc.config.SecurityConfigTest.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "leen.supabase.url=https://test-project.supabase.co",
        "leen.supabase.jwt-secret=" + SECRET})
@AutoConfigureMockMvc
class ShortlistControllerTest {

    @Autowired MockMvc mvc;
    @Autowired CreatorRepository creators;
    @Autowired ShortlistItemRepository items;
    @Autowired PlatformTransactionManager txm;
    final ObjectMapper json = new ObjectMapper();

    String alice, bob;
    long creatorId;

    @BeforeEach
    void setUp() throws Exception {
        alice = token(UUID.randomUUID().toString());
        bob = token(UUID.randomUUID().toString());
        creatorId = creators.findAll().get(0).getId();
    }

    static String token(String sub) throws Exception {
        var claims = new com.nimbusds.jwt.JWTClaimsSet.Builder().subject(sub).issuer(ISSUER).audience("authenticated")
                .claim("email", "kim@brand.com").expirationTime(new java.util.Date(System.currentTimeMillis() + 3_600_000)).build();
        var jwt = new com.nimbusds.jwt.SignedJWT(new com.nimbusds.jose.JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256), claims);
        jwt.sign(new com.nimbusds.jose.crypto.MACSigner(SECRET));
        return "Bearer " + jwt.serialize();
    }

    ResultActions add(String who) throws Exception {
        return mvc.perform(post("/api/shortlist").header("Authorization", who).contentType("application/json")
                .content("{\"category\":\"skincare\",\"country\":\"US\",\"budget\":1500,\"goal\":\"aware\",\"creatorId\":" + creatorId + "}"));
    }

    JsonNode list(String who) throws Exception {
        return json.readTree(mvc.perform(get("/api/shortlist").header("Authorization", who))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void 로그인하지_않으면_후보_목록을_못_본다() throws Exception {
        mvc.perform(get("/api/shortlist")).andExpect(status().isUnauthorized());
    }

    @Test
    void 같은_후보를_두_번_담아도_한_번만_들어간다() throws Exception {
        String first = add(alice).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second = add(alice).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertEquals(first, second);
        JsonNode campaigns = list(alice);
        assertEquals(1, campaigns.size());
        assertEquals("스킨케어, 미국, 150만 원", campaigns.get(0).get("title").asText());
        assertEquals(1, campaigns.get(0).get("items").size());
        assertTrue(campaigns.get(0).get("items").get(0).get("score").asInt() > 0);
    }

    @Test
    void 다른_사람의_후보는_보이지도_고쳐지지도_않는다() throws Exception {
        long id = json.readTree(add(alice).andReturn().getResponse().getContentAsString()).get("id").asLong();

        assertEquals(0, list(bob).size());
        mvc.perform(patch("/api/shortlist/" + id).header("Authorization", bob).contentType("application/json")
                .content("{\"status\":\"DROPPED\",\"version\":0}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/shortlist/" + id).header("Authorization", bob)).andExpect(status().isNotFound());
    }

    @Test
    void 화면이_들고_있던_버전이_낡았으면_409() throws Exception {
        long id = json.readTree(add(alice).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(patch("/api/shortlist/" + id).header("Authorization", alice).contentType("application/json")
                .content("{\"priority\":3,\"version\":0}")).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        // 같은 화면(버전 0)에서 한 번 더 고치면 그사이 바뀐 것이므로 막는다
        mvc.perform(patch("/api/shortlist/" + id).header("Authorization", alice).contentType("application/json")
                .content("{\"status\":\"DROPPED\",\"version\":0}")).andExpect(status().isConflict());
    }

    @Test
    void 두_트랜잭션이_동시에_고치면_나중_쪽이_실패한다_낙관적_잠금() throws Exception {
        long id = json.readTree(add(alice).andReturn().getResponse().getContentAsString()).get("id").asLong();
        TransactionTemplate tx = new TransactionTemplate(txm);
        TransactionTemplate other = new TransactionTemplate(txm);
        other.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> tx.executeWithoutResult(s -> {
            ShortlistItem mine = items.findById(id).orElseThrow();          // A가 version 0으로 읽음
            other.executeWithoutResult(s2 -> items.findById(id).orElseThrow().change(ShortlistStatus.CONTACTED, null)); // B가 먼저 저장 → version 1
            mine.change(ShortlistStatus.DROPPED, null);                       // A가 version 0 기준으로 저장 시도
        }));
        assertEquals(ShortlistStatus.CONTACTED, items.findById(id).orElseThrow().getStatus(), "B의 변경이 덮어써지지 않았다");
    }

    @Test
    void 메모를_남기고_엑셀로_내보낸다() throws Exception {
        long id = json.readTree(add(alice).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/shortlist/" + id + "/notes").header("Authorization", alice).contentType("application/json")
                .content("{\"body\":\"단가 다시 물어보기\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.author").value("kim"));

        JsonNode c = list(alice).get(0);
        assertEquals("단가 다시 물어보기", c.get("items").get(0).get("notes").get(0).get("body").asText());

        byte[] file = mvc.perform(get("/api/campaigns/" + c.get("id").asLong() + "/export").header("Authorization", alice))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            var row = wb.getSheetAt(0).getRow(3);
            assertEquals(c.get("items").get(0).get("name").asText(), row.getCell(1).getStringCellValue());
            assertTrue(row.getCell(15).getStringCellValue().contains("단가 다시 물어보기"));
        }
        // 남의 캠페인은 내보낼 수 없다
        mvc.perform(get("/api/campaigns/" + c.get("id").asLong() + "/export").header("Authorization", bob)).andExpect(status().isNotFound());
    }
}
