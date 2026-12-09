package com.leen.poc.service;

import com.leen.poc.domain.*;
import com.leen.poc.dto.RecommendRequest;
import com.leen.poc.dto.Recommendation;
import com.leen.poc.repository.*;
import com.leen.poc.web.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 2단계 후보 검토: 담기, 빼기, 상태와 우선순위 바꾸기, 메모, 목록.
 * 모든 조회와 변경은 owner(로그인한 사용자 ID)로 거른다. 남의 캠페인 id를 넣어도 404가 된다.
 */
@Service
public class ShortlistService {

    private static final Map<String, String> CAT = RecommendService.CATEGORY;
    private static final Map<String, String> COUNTRY = Map.of("US", "미국", "JP", "일본", "SEA", "동남아");

    private final CampaignRepository campaigns;
    private final ShortlistItemRepository items;
    private final NoteRepository notes;
    private final CreatorRepository creators;
    private final CreatorAccountRepository accounts;
    private final RecommendService recommend;

    public ShortlistService(CampaignRepository campaigns, ShortlistItemRepository items, NoteRepository notes,
                            CreatorRepository creators, CreatorAccountRepository accounts, RecommendService recommend) {
        this.campaigns = campaigns;
        this.items = items;
        this.notes = notes;
        this.creators = creators;
        this.accounts = accounts;
        this.recommend = recommend;
    }

    public record AddRequest(String category, String country, int budget, String goal, Long creatorId) {}
    public record UpdateRequest(ShortlistStatus status, Integer priority, long version) {}
    public record NoteView(Long id, String body, String author, String createdAt) {}
    public record ItemView(Long id, Long creatorId, String name, String handle, String thumbnail, String country, long followers,
                           long medianViews, int price, String mainTopic, String category, int topicShare, int kbeautyAds, int score, List<Recommendation.ScorePart> parts,
                           List<String> reasons, List<Recommendation.Link> links, ShortlistStatus status, int priority,
                           long version, List<NoteView> notes) {}
    public record CampaignView(Long id, String title, String category, String country, int budget, String goal,
                               String createdAt, List<ItemView> items) {}

    /**
     * 후보 담기. 같은 조건의 캠페인이 없으면 만들고, 같은 사람을 이미 담았으면 있는 것을 그대로 돌려준다 (여러 번 눌러도 한 번만 담김).
     */
    @Transactional
    public Long add(UUID owner, AddRequest req) {
        Creator creator = creators.findById(req.creatorId()).orElseThrow(() -> ApiException.notFound("크리에이터"));
        Campaign campaign = campaigns.findFirstByOwnerIdAndProductCategoryAndTargetCountryAndBudgetKrwAndGoal(
                        owner, req.category(), req.country(), req.budget(), req.goal())
                .orElseGet(() -> campaigns.save(new Campaign(owner, title(req), req.category(), req.country(), req.budget(), req.goal())));
        return items.findByCampaignIdAndCreatorId(campaign.getId(), creator.getId())
                .map(ShortlistItem::getId)
                .orElseGet(() -> {
                    try {
                        return items.saveAndFlush(new ShortlistItem(campaign, creator)).getId();
                    } catch (DataIntegrityViolationException e) {
                        // 거의 동시에 두 번 눌러 유일 제약에 걸린 경우: 이미 담긴 것으로 본다
                        throw ApiException.conflict("이미 담은 후보예요");
                    }
                });
    }

    static String title(AddRequest r) {
        String budget = r.budget() >= 10 ? (r.budget() / 10) + "만 원" : r.budget() + "천 원";
        return CAT.getOrDefault(r.category(), r.category()) + ", " + COUNTRY.getOrDefault(r.country(), r.country()) + ", " + budget;
    }

    /** 내 캠페인과 후보 전체. 쿼리 4번: 캠페인, 후보+크리에이터, 계정+통계, 메모 */
    @Transactional(readOnly = true)
    public List<CampaignView> list(UUID owner) {
        List<Campaign> mine = campaigns.findByOwnerIdOrderByCreatedAtDesc(owner);
        if (mine.isEmpty()) return List.of();
        List<ShortlistItem> all = items.findWithCreator(mine.stream().map(Campaign::getId).toList());
        Map<Long, CreatorAccount> yt = all.isEmpty() ? Map.of() : accounts.findYoutubeWithStatsByCreatorIds(
                        all.stream().map(i -> i.getCreator().getId()).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(a -> a.getCreator().getId(), Function.identity(), (a, b) -> a));
        Map<Long, List<Note>> notesByItem = all.isEmpty() ? Map.of() : notes.findByItemIds(all.stream().map(ShortlistItem::getId).toList())
                .stream().collect(Collectors.groupingBy(n -> n.getItem().getId()));

        Map<Long, List<ShortlistItem>> byCampaign = all.stream().collect(Collectors.groupingBy(i -> i.getCampaign().getId()));
        return mine.stream().map(c -> new CampaignView(c.getId(), c.getTitle(), c.getProductCategory(), c.getTargetCountry(),
                c.getBudgetKrw(), c.getGoal(), c.getCreatedAt().toString(),
                byCampaign.getOrDefault(c.getId(), List.of()).stream()
                        .map(i -> view(i, yt.get(i.getCreator().getId()), notesByItem.getOrDefault(i.getId(), List.of())))
                        .filter(Objects::nonNull).toList())).toList();
    }

    private ItemView view(ShortlistItem i, CreatorAccount a, List<Note> ns) {
        if (a == null) return null;
        Campaign c = i.getCampaign();
        // 점수는 담을 때 값이 아니라 지금 데이터로 다시 계산한다 (새로 수집하면 바뀔 수 있음)
        var scored = recommend.score(a, new RecommendRequest(c.getProductCategory(), c.getTargetCountry(), c.getBudgetKrw(), c.getGoal()));
        Recommendation r = scored.toRecommendation(List.of());
        return new ItemView(i.getId(), i.getCreator().getId(), r.name(), r.handle(), r.thumbnail(), r.country(), r.followers(), r.avgViews(),
                r.price(), CAT.getOrDefault(a.mainTopic(), "기타"), CAT.getOrDefault(c.getProductCategory(), c.getProductCategory()),
                (int) Math.round(recommend.related(a, c.getProductCategory()) * 100), a.getKbeautyAds(), r.total(), r.parts(), r.reasons(), r.links(),
                i.getStatus(), i.getPriority(), i.getVersion(),
                ns.stream().map(n -> new NoteView(n.getId(), n.getBody(), n.getAuthorName(), n.getCreatedAt().toString())).toList());
    }

    /**
     * 상태, 우선순위 바꾸기. 화면이 들고 있던 version이 지금 DB와 다르면 그사이 누가 고친 것이라 409.
     * 같은 순간에 두 요청이 들어와도 @Version 덕분에 UPDATE ... WHERE version=? 가 한쪽만 성공한다.
     */
    @Transactional
    public long update(UUID owner, Long itemId, UpdateRequest req) {
        ShortlistItem item = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        if (item.getVersion() != req.version()) throw ApiException.conflict("다른 곳에서 먼저 바뀌었어요. 새로고침해 주세요");
        if (req.priority() != null && (req.priority() < 0 || req.priority() > 3)) throw ApiException.badRequest("우선순위는 0~3이에요");
        item.change(req.status(), req.priority());
        items.flush();
        return item.getVersion();
    }

    @Transactional
    public void remove(UUID owner, Long itemId) {
        items.delete(items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보")));
    }

    @Transactional
    public NoteView addNote(UUID owner, Long itemId, String body, String author) {
        if (body == null || body.isBlank()) throw ApiException.badRequest("메모 내용을 적어 주세요");
        if (body.length() > 2000) throw ApiException.badRequest("메모는 2,000자까지예요");
        ShortlistItem item = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        Note n = notes.save(new Note(item, body.strip(), author));
        return new NoteView(n.getId(), n.getBody(), n.getAuthorName(), n.getCreatedAt().toString());
    }

    /** 후보 한 명 (대화 화면 머리). 남의 후보면 404 */
    @Transactional(readOnly = true)
    public ItemView item(UUID owner, Long itemId) {
        ShortlistItem i = items.findOwned(itemId, owner).orElseThrow(() -> ApiException.notFound("후보"));
        CreatorAccount a = accounts.findYoutubeWithStatsByCreatorIds(Set.of(i.getCreator().getId())).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("크리에이터 계정"));
        return view(i, a, notes.findByItemIds(List.of(itemId)));
    }

    @Transactional(readOnly = true)
    public CampaignView one(UUID owner, Long campaignId) {
        campaigns.findByIdAndOwnerId(campaignId, owner).orElseThrow(() -> ApiException.notFound("캠페인"));
        return list(owner).stream().filter(c -> c.id().equals(campaignId)).findFirst().orElseThrow();
    }
}
