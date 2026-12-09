package com.leen.poc.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leen.poc.domain.*;
import com.leen.poc.dto.ConditionItem;
import com.leen.poc.repository.AgreementRepository;
import com.leen.poc.repository.ConditionCheckRepository;
import com.leen.poc.repository.MessageRepository;
import com.leen.poc.repository.ShortlistItemRepository;
import com.leen.poc.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 3단계 연락과 조건 확인, 4단계 확정.
 * 후보 한 명과 주고받은 메일을 쌓고, 메일마다 12가지 조건을 나눠 저장한 뒤 지금까지의 조건을 하나로 합친다.
 * 메일은 LEEN이 보내지 않는다. 사용자가 Gmail에서 보내고 여기에 기록한다.
 */
@Service
public class ConversationService {

    private final ShortlistItemRepository items;
    private final MessageRepository messages;
    private final ConditionCheckRepository checks;
    private final AgreementRepository agreements;
    private final ShortlistService shortlist;
    private final AnalyzeService analyze;
    private final ObjectMapper json;

    public ConversationService(ShortlistItemRepository items, MessageRepository messages, ConditionCheckRepository checks,
                               AgreementRepository agreements, ShortlistService shortlist, AnalyzeService analyze, ObjectMapper json) {
        this.items = items;
        this.messages = messages;
        this.checks = checks;
        this.agreements = agreements;
        this.shortlist = shortlist;
        this.analyze = analyze;
        this.json = json;
    }

    public record MessageRequest(Message.Direction direction, String subject, String body) {}
    public record ConfirmRequest(String fee, String deliverables, LocalDate postDate, LocalDate paymentDate, String usageRights) {}
    public record MessageView(Long id, Message.Direction direction, String subject, String body, String sentAt,
                              Integer confirmed, Integer unclear, Integer missing) {}
    public record Condition(String field, String status, String quote, Long messageId) {}
    /** text: 크리에이터에게 보낼 메일(lang 말로), ko: 담당자가 확인하는 한국어 번역 */
    public record Draft(String subject, String ko, String text, String lang) {}
    public record TaskView(Long id, String title, LocalDate due, boolean done) {}
    public record AgreementView(String fee, String deliverables, LocalDate postDate, LocalDate paymentDate,
                                String usageRights, String confirmedAt, List<TaskView> tasks) {}
    /** 첫 메일 전에 정하는 제안. amount는 정한 가격(없으면 null), suggested는 추정 단가를 메일 말의 돈으로 바꾼 값 */
    public record OfferRequest(String productName, String productUrl, String videoUrl, Long amount, String currency) {}
    public record OfferView(boolean saved, String productName, String productUrl, String videoUrl, Long amount,
                            String currency, long suggested) {}
    public record ThreadView(ShortlistService.ItemView item, String campaign, int budget, List<MessageView> messages,
                             List<Condition> conditions, OfferView offer, Draft draft, Draft nudge, AgreementView agreement) {}

    @Transactional(readOnly = true)
    public ThreadView thread(UUID owner, Long itemId) {
        ShortlistService.ItemView item = shortlist.item(owner, itemId);
        ShortlistItem si = items.findOwned(itemId, owner).orElseThrow();
        List<Message> ms = messages.findByItemIdOrderBySentAtAscIdAsc(itemId);
        Map<Long, ConditionCheck> byMessage = new HashMap<>();
        for (ConditionCheck c : checks.findWithRows(itemId)) byMessage.put(c.getMessage().getId(), c);

        List<MessageView> views = ms.stream().map(m -> {
            ConditionCheck c = byMessage.get(m.getId());
            return new MessageView(m.getId(), m.getDirection(), m.getSubject(), m.getBody(), m.getSentAt().toString(),
                    c == null ? null : c.getConfirmedCount(), c == null ? null : c.getUnclearCount(), c == null ? null : c.getMissingCount());
        }).toList();
        List<Condition> merged = merge(ms, byMessage);

        // 아직 아무것도 안 보냈으면 첫 제안 메일, 답장을 받았으면 다시 물어볼 메일
        boolean replied = ms.stream().anyMatch(m -> m.getDirection() == Message.Direction.IN);
        // 메일은 크리에이터 나라 말로 쓴다. 답장이 왔다면 그 답장에 쓴 말을 따른다
        String lang = MailLanguage.ofCountry(item.country() != null ? item.country() : si.getCampaign().getTargetCountry());
        for (Message m : ms) if (m.getDirection() == Message.Direction.IN) lang = MailLanguage.forReply(m.getBody(), lang);
        Campaign camp = si.getCampaign();
        String currency = si.getOfferCurrency() != null ? si.getOfferCurrency() : Proposal.currency(lang);
        OfferView offer = new OfferView(si.getOfferAmount() != null, camp.getProductName(), camp.getProductUrl(), camp.getVideoUrl(),
                si.getOfferAmount(), currency, Proposal.suggest(item.price(), currency));
        Draft draft;
        if (!replied) {
            draft = Proposal.draft(item, camp, lang, new Proposal.Offer(camp.getProductName(), camp.getProductUrl(), camp.getVideoUrl(),
                    si.getOfferAmount(), si.getOfferCurrency()));
        } else {
            var d = analyze.followUp(merged.stream().map(c -> new ConditionItem(c.field(), c.status(), c.quote() == null ? "" : c.quote())).toList(), lang);
            draft = new Draft(Proposal.reply(si.getCampaign(), lang), d.ko(), d.text(), lang);
        }

        AgreementView agreement = agreements.findByItemId(itemId).map(a -> new AgreementView(a.getFee(), a.getDeliverables(),
                a.getPostDate(), a.getPaymentDate(), a.getUsageRights(), a.getConfirmedAt().toString(),
                a.getTasks().stream().map(t -> new TaskView(t.getId(), t.getTitle(), t.getDueDate(), t.isDone())).toList())).orElse(null);

        // 보냈는데 아직 답장이 없으면, 다시 한번 물어볼 짧은 메일
        Draft nudge = !replied && !ms.isEmpty() ? Proposal.nudge(item, si.getCampaign(), lang) : null;
        return new ThreadView(item, si.getCampaign().getTitle(), si.getCampaign().getBudgetKrw(), views, merged, offer, draft, nudge, agreement);
    }

    /**
     * 메일마다 나온 조건을 오래된 것부터 겹친다. 새 답장에서 언급된 조건(동의, 불가, 불명확)이 옛 값을 덮고,
     * 새 메일에 없는 조건(빠짐)은 옛 값을 지우지 않는다. "보수는 나중에"라고 했다가 "$800"으로 정하면 확정이 된다.
     * 브랜드가 보낸 메일의 조건은 합의가 아니라 "제안됨"이다. 크리에이터가 아직 답하지 않은 조건에만 채운다.
     */
    static List<Condition> merge(List<Message> ms, Map<Long, ConditionCheck> byMessage) {
        Map<String, Condition> now = new LinkedHashMap<>();
        for (String f : Fields.names()) now.put(f, new Condition(f, "빠짐", null, null));
        for (Message m : ms) {
            ConditionCheck c = byMessage.get(m.getId());
            if (c == null) continue;
            boolean brand = m.getDirection() != Message.Direction.IN;
            for (ConditionRow r : c.getRows()) {
                if ("빠짐".equals(r.getStatus()) || !now.containsKey(r.getField())) continue;
                if (brand) {
                    String cur = now.get(r.getField()).status();
                    if (!"빠짐".equals(cur) && !"제안됨".equals(cur)) continue;
                    String st = "확정".equals(r.getStatus()) ? "제안됨" : r.getStatus();
                    now.put(r.getField(), new Condition(r.getField(), st, r.getQuote(), m.getId()));
                } else {
                    now.put(r.getField(), new Condition(r.getField(), r.getStatus(), r.getQuote(), m.getId()));
                }
            }
        }
        return List.copyOf(now.values());
    }

    /**
     * 첫 메일 전에 제안 내용을 정한다. 제품과 홍보 영상은 캠페인에 남겨서 같은 캠페인의 다음 후보에게 미리 채워 주고,
     * 가격은 이 후보에게만 남긴다. 돈 단위는 화면에 보여 준 단위(대화의 offer.currency: 일본어 메일이면 JPY, 나머지는 USD)를 그대로 받는다.
     * 첫 메일을 보낸 뒤에는 바꾸지 않는다. 이미 보낸 메일과 다른 가격이 남으면 헷갈리기 때문이다.
     */
    @Transactional
    public void offer(UUID owner, Long itemId, OfferRequest req) {
        ShortlistItem item = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        if (!messages.findByItemIdOrderBySentAtAscIdAsc(itemId).isEmpty()) throw ApiException.conflict("첫 메일을 보낸 뒤에는 제안을 바꿀 수 없어요");
        if (req.amount() == null || req.amount() <= 0) throw ApiException.badRequest("제안 가격을 적어 주세요");
        if (req.amount() > 100_000_000L) throw ApiException.badRequest("제안 가격이 너무 커요");
        String productUrl = link(req.productUrl(), "제품 링크");
        String videoUrl = link(req.videoUrl(), "홍보 영상 링크");
        item.getCampaign().setProduct(cut(req.productName(), 200), productUrl, videoUrl);
        if (!"USD".equals(req.currency()) && !"JPY".equals(req.currency())) throw ApiException.badRequest("돈 단위는 USD나 JPY만 돼요");
        item.offer(req.amount(), req.currency());
    }

    /** 링크는 http나 https로 시작해야 한다. 메일에 그대로 들어가서 크리에이터가 누르기 때문 */
    private static String link(String s, String name) {
        String t = cut(s, 500);
        if (t == null) return null;
        if (!t.startsWith("http://") && !t.startsWith("https://")) throw ApiException.badRequest(name + "는 http로 시작하는 주소로 적어 주세요");
        return t;
    }

    /** 메일 한 통 기록. 보낸 메일이든 받은 답장이든 12가지 조건으로 나눠 함께 저장하고, 후보 상태를 앞으로 옮긴다 */
    @Transactional
    public Long addMessage(UUID owner, Long itemId, MessageRequest req) {
        if (req.direction() == null) throw ApiException.badRequest("보낸 메일인지 받은 답장인지 알려 주세요");
        if (req.body() == null || req.body().isBlank()) throw ApiException.badRequest("메일 내용을 적어 주세요");
        if (req.body().length() > 20_000) throw ApiException.badRequest("메일은 20,000자까지예요");
        ShortlistItem item = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        if (item.getStatus() == ShortlistStatus.CONFIRMED) throw ApiException.conflict("이미 확정한 후보예요");

        String body = req.body().strip();
        String subject = req.subject() == null || req.subject().isBlank() ? null
                : req.subject().strip().substring(0, Math.min(300, req.subject().strip().length()));
        Message m = messages.save(new Message(item, req.direction(), language(body), subject, body));

        AnalyzeService.Result r = analyze.conditions(body);
        ConditionCheck c = new ConditionCheck(m, r.mode().startsWith("llm") ? "llm" : "rule");
        for (ConditionItem ci : r.items()) c.add(ci.field(), ci.status(), ci.quote());
        checks.save(c);

        ShortlistStatus next = req.direction() == Message.Direction.IN ? ShortlistStatus.NEGOTIATING : ShortlistStatus.CONTACTED;
        if (item.getStatus().ordinal() < next.ordinal() || item.getStatus() == ShortlistStatus.DROPPED) item.change(next, null);
        return m.getId();
    }

    /** 4단계 확정: 합의 내용과 지금의 12가지 조건을 남기고, 날짜에 맞춰 할 일을 만든다 */
    @Transactional
    public void confirm(UUID owner, Long itemId, ConfirmRequest req) {
        ShortlistItem item = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        if (agreements.findByItemId(itemId).isPresent()) throw ApiException.conflict("이미 확정한 후보예요");
        if (blank(req.fee()) || blank(req.deliverables())) throw ApiException.badRequest("보수와 콘텐츠는 꼭 적어 주세요");

        List<Message> ms = messages.findByItemIdOrderBySentAtAscIdAsc(itemId);
        Map<Long, ConditionCheck> byMessage = new HashMap<>();
        for (ConditionCheck c : checks.findWithRows(itemId)) byMessage.put(c.getMessage().getId(), c);
        String terms;
        try {
            terms = json.writeValueAsString(merge(ms, byMessage));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }

        Agreement a = new Agreement(item, cut(req.fee(), 100), cut(req.deliverables(), 300), req.postDate(), req.paymentDate(),
                cut(req.usageRights(), 300), terms);
        LocalDate post = req.postDate();
        a.addTask("제품 샘플 보내기", post == null ? null : post.minusDays(14));
        a.addTask("꼭 넣을 내용과 광고 표기 안내 보내기", post == null ? null : post.minusDays(7));
        a.addTask("게시된 영상 확인하기", post);
        a.addTask("보수 보내기", req.paymentDate());
        a.addTask("성과 받기", post == null ? null : post.plusDays(7));
        agreements.save(a);
        item.change(ShortlistStatus.CONFIRMED, null);
    }

    @Transactional
    public void markTask(UUID owner, Long taskId, boolean done) {
        agreements.findOwnedTask(taskId, owner).orElseThrow(() -> ApiException.notFound("할 일")).mark(done);
    }

    // 한글이 들어 있으면 한국어, 아니면 영어로 본다
    static String language(String body) {
        return MailLanguage.detect(body);
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String cut(String s, int max) {
        if (blank(s)) return null;
        String t = s.strip();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
