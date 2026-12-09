package com.leen.poc.service;

import com.leen.poc.domain.*;
import com.leen.poc.repository.BrandRepository;
import com.leen.poc.repository.CollectionRunRepository;
import com.leen.poc.repository.ContentRepository;
import com.leen.poc.repository.CreatorAccountRepository;
import com.leen.poc.repository.CreatorRepository;
import com.leen.poc.youtube.Snapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 유튜브 수집 결과(Snapshot)를 DB에 넣는다. 한 번의 수집 = 하나의 트랜잭션.
 *
 * 1. 같은 수집 결과(source, collected_at)가 이미 들어가 있으면 건너뛴다. 서버를 여러 번 켜도 데이터가 두 배가 되지 않는다.
 * 2. 채널은 (platform, external_id)로 찾아서 있으면 고치고 없으면 만든다 (upsert). id가 바뀌지 않아서
 *    나중에 후보 목록, 메모 같은 업무 데이터가 이 계정을 계속 가리킬 수 있다.
 * 3. 영상은 계정 단위로 지우고 새로 넣는다. 최근 영상 30개는 매번 바뀌기 때문.
 * 4. 분야별 통계는 미리 계산해 account_category_stat에 넣는다. 추천할 때 영상 900개를 다시 세지 않는다.
 * 5. 중간에 하나라도 실패하면 전부 되돌린다. 반쯤 들어간 데이터로 추천하는 일이 없다.
 */
@Service
public class SnapshotImporter {

    private static final Logger log = LoggerFactory.getLogger(SnapshotImporter.class);

    /** 조회수 1,000회당 광고 단가 추정치 (원). 업계에서 흔히 말하는 1,000회당 약 20달러를 원화로 잡았다. */
    static final int WON_PER_1000_VIEWS = 25_000;

    // 영상 설명란에 크리에이터가 직접 건 인스타그램, 틱톡 링크를 찾는다 (크롤링 없이 공개 설명만 읽음)
    static final Pattern INSTAGRAM = Pattern.compile("(?i)instagram\\.com/([A-Za-z0-9_.]{2,30})");
    static final Pattern TIKTOK = Pattern.compile("(?i)tiktok\\.com/@([A-Za-z0-9_.]{2,30})");
    private static final Set<String> NOT_HANDLE = Set.of("p", "reel", "reels", "stories", "explore", "accounts", "tv");

    private final CollectionRunRepository runs;
    private final CreatorRepository creators;
    private final CreatorAccountRepository accounts;
    private final ContentRepository contents;
    private final BrandRepository brands;
    private final VideoClassifier classifier;

    public SnapshotImporter(CollectionRunRepository runs, CreatorRepository creators, CreatorAccountRepository accounts,
                            ContentRepository contents, BrandRepository brands, VideoClassifier classifier) {
        this.runs = runs;
        this.creators = creators;
        this.accounts = accounts;
        this.contents = contents;
        this.brands = brands;
        this.classifier = classifier;
    }

    /** 프로필 사진 칸을 나중에 추가해서, 이미 넣은 수집 결과도 사진만은 채워 둔다 */
    private void fillMissingThumbnails(Snapshot snap) {
        for (Snapshot.Channel ch : snap.channels()) {
            accounts.findByPlatformAndExternalId(Platform.YOUTUBE, ch.channelId())
                    .filter(a -> a.getThumbnailUrl() == null)
                    .ifPresent(a -> a.setThumbnailUrl(ch.thumbnail()));
        }
    }

    public record Result(boolean skipped, int channels, int contents) {}

    @Transactional
    public Result importSnapshot(Snapshot snap, String source) {
        Instant at = Instant.parse(snap.collectedAt());
        if (runs.existsBySourceAndCollectedAt(source, at)) {
            log.info("이미 넣은 수집 결과라서 건너뜀 ({} {})", source, at);
            fillMissingThumbnails(snap);
            return new Result(true, 0, 0);
        }
        CollectionRun run = runs.save(new CollectionRun(source, at));
        Map<String, Brand> brandCache = new HashMap<>();
        int contentTotal = 0;

        for (Snapshot.Channel ch : snap.channels()) {
            List<Classified> list = classify(ch);
            CreatorAccount account = upsertChannel(ch, list, run);
            contentTotal += replaceContents(account, list, run, brandCache);
        }
        run.finish(snap.channels().size(), contentTotal, 0);
        log.info("유튜브 채널 {}개, 영상 {}개를 넣었어요 (수집 시각 {})", snap.channels().size(), contentTotal, at);
        return new Result(false, snap.channels().size(), contentTotal);
    }

    /** 채널의 영상마다 분야, 광고 여부, 브랜드를 매긴다 */
    List<Classified> classify(Snapshot.Channel ch) {
        // 채널의 영상 절반 이상에 똑같이 붙는 태그와 설명 줄(구독 안내, SNS 링크 등)은 영상 내용이 아니라서 뺀다
        Set<String> commonTags = common(ch.videos().stream().map(Snapshot.Video::tags).toList());
        Set<String> commonLines = common(ch.videos().stream().map(v -> List.of(v.description().split("\\R"))).toList());
        return ch.videos().stream().map(v -> new Classified(v, classifier.classify(
                v.title(),
                Arrays.stream(v.description().split("\\R")).filter(l -> !commonLines.contains(l.strip())).collect(Collectors.joining("\n")),
                v.tags().stream().filter(t -> !commonTags.contains(t.strip())).toList(),
                v.paidPlacement()))).toList();
    }

    private CreatorAccount upsertChannel(Snapshot.Channel ch, List<Classified> list, CollectionRun run) {
        long median = median(list.stream().map(c -> c.video().views()).toList());
        int price = (int) Math.max(100, median * WON_PER_1000_VIEWS / 1000 / 1000);
        String language = list.stream().map(c -> c.video().language()).filter(l -> l != null && !l.isBlank())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);

        CreatorAccount account = accounts.findByPlatformAndExternalId(Platform.YOUTUBE, ch.channelId()).orElse(null);
        Creator creator;
        if (account == null) {
            creator = new Creator(ch.title(), ch.country(), ch.region(), language);
            account = creator.addAccount(CreatorAccount.youtube(ch.channelId(), ch.handle(), ch.subscribers(), median, list.size(), price, run));
        } else {
            creator = account.getCreator();
            creator.update(ch.title(), ch.country(), ch.region(), language);
            account.refresh(ch.handle(), ch.subscribers(), median, list.size(), price, run);
        }
        account.setThumbnailUrl(ch.thumbnail());

        int sponsored = (int) list.stream().filter(c -> c.result().sponsored()).count();
        int kbeautyAds = (int) list.stream().filter(c -> c.result().sponsored() && !c.result().brands().isEmpty()).count();
        int mentions = (int) list.stream().filter(c -> !c.result().brands().isEmpty()).count();
        String topBrands = list.stream().flatMap(c -> c.result().brands().stream())
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3).map(Map.Entry::getKey).collect(Collectors.joining(","));
        account.setAdHistory(sponsored, kbeautyAds, mentions, topBrands);
        account.replaceStats(stats(list));

        // 설명란 링크로 찾은 인스타그램, 틱톡 계정. 이미 있으면 그대로 둔다
        List<String> descs = ch.videos().stream().map(Snapshot.Video::description).toList();
        linkAccount(creator, Platform.INSTAGRAM, socialHandle(descs, INSTAGRAM), run);
        linkAccount(creator, Platform.TIKTOK, socialHandle(descs, TIKTOK), run);

        creators.save(creator);
        return account;
    }

    private void linkAccount(Creator creator, Platform platform, String handle, CollectionRun run) {
        if (handle == null || creator.hasAccount(platform)) return;
        // 다른 크리에이터가 이미 같은 계정을 쓰고 있으면 (공동 채널 등) 유일 제약을 지키려고 건너뛴다
        if (accounts.findByPlatformAndExternalId(platform, handle).isPresent()) return;
        creator.addAccount(CreatorAccount.linked(platform, handle, run));
    }

    static Map<String, CreatorAccount.StatValues> stats(List<Classified> list) {
        Map<String, List<Classified>> byCat = list.stream().collect(Collectors.groupingBy(c -> c.result().category()));
        Map<String, CreatorAccount.StatValues> out = new HashMap<>();
        byCat.forEach((cat, xs) -> out.put(cat, new CreatorAccount.StatValues(
                xs.size(),
                (double) xs.size() / list.size(),
                (int) xs.stream().filter(c -> c.result().sponsored()).count(),
                (int) xs.stream().filter(c -> c.result().sponsored() && !c.result().brands().isEmpty()).count())));
        return out;
    }

    private int replaceContents(CreatorAccount account, List<Classified> list, CollectionRun run, Map<String, Brand> brandCache) {
        if (account.getId() != null) contents.deleteByAccountId(account.getId());
        List<Content> rows = new ArrayList<>();
        for (Classified c : list) {
            Instant at;
            try { at = Instant.parse(c.video().publishedAt()); } catch (Exception e) { at = Instant.EPOCH; }
            Content row = new Content(account, c.video().videoId(), c.video().title(), at, c.video().views(),
                    c.result().category(), c.result().sponsored(), c.video().paidPlacement() ? "PAID_FLAG" : c.result().sponsored() ? "TEXT" : null, run);
            c.result().brands().forEach(name -> row.addBrand(brand(name, brandCache)));
            rows.add(row);
        }
        contents.saveAll(rows);
        return rows.size();
    }

    /** 브랜드는 이름으로 한 번만 만든다. 같은 수집 안에서는 캐시를 써서 매번 조회하지 않는다 */
    private Brand brand(String name, Map<String, Brand> cache) {
        return cache.computeIfAbsent(name, n -> brands.findByName(n).orElseGet(() -> brands.save(new Brand(n))));
    }

    /** 설명란 여러 개에서 가장 많이 나온 계정. 다른 사람을 한두 번 언급한 것과 구분하려고 영상 3개 이상에 나와야 인정 */
    static String socialHandle(List<String> descriptions, Pattern p) {
        Map<String, Long> n = descriptions.stream().flatMap(d -> p.matcher(d).results().map(m -> m.group(1)))
                .map(h -> h.replaceAll("\\.+$", "").toLowerCase(Locale.ROOT))
                .filter(h -> !NOT_HANDLE.contains(h))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return n.entrySet().stream().filter(e -> e.getValue() >= 3).max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
    }

    static Set<String> common(List<List<String>> perVideo) {
        Map<String, Integer> n = new HashMap<>();
        perVideo.forEach(items -> items.stream().map(String::strip).filter(x -> !x.isEmpty()).distinct()
                .forEach(x -> n.merge(x, 1, Integer::sum)));
        int min = Math.max(3, perVideo.size() / 2);
        return n.entrySet().stream().filter(e -> e.getValue() >= min).map(Map.Entry::getKey).collect(Collectors.toSet());
    }

    private static long median(List<Long> xs) {
        if (xs.isEmpty()) return 0;
        List<Long> s = new ArrayList<>(xs);
        Collections.sort(s);
        return s.get(s.size() / 2);
    }

    record Classified(Snapshot.Video video, VideoClassifier.Result result) {}
}
