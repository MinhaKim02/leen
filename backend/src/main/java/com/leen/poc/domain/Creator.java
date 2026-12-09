package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

// 크리에이터 한 사람. 유튜브, 인스타그램, 틱톡 계정을 여러 개 가질 수 있다
@Entity
@Table(name = "creator")
public class Creator {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String displayName;
    private String country;     // 채널 등록 국가 (없을 수 있음)
    private String region;      // 수집한 지역: US | JP | SEA
    private String language;    // 최근 영상에서 가장 많이 쓴 언어
    private Instant createdAt = Instant.now();

    // List(bag)가 아니라 Set: 추천 쿼리에서 계정 목록과 분야 통계를 한 번에 fetch할 때
    // 컬렉션 두 개를 동시에 가져오면 생기는 MultipleBagFetchException을 피한다
    @OneToMany(mappedBy = "creator", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private Set<CreatorAccount> accounts = new LinkedHashSet<>();

    protected Creator() {}

    public Creator(String displayName, String country, String region, String language) {
        this.displayName = displayName;
        this.country = country == null || country.isBlank() ? null : country;
        this.region = region;
        this.language = language;
    }

    /** 다시 수집했을 때 바뀔 수 있는 값만 갱신한다 */
    public void update(String displayName, String country, String region, String language) {
        this.displayName = displayName;
        this.country = country == null || country.isBlank() ? null : country;
        this.region = region;
        this.language = language;
    }

    public boolean hasAccount(Platform platform) {
        return accounts.stream().anyMatch(a -> a.getPlatform() == platform);
    }

    public java.util.Optional<CreatorAccount> account(Platform platform) {
        return accounts.stream().filter(a -> a.getPlatform() == platform).findFirst();
    }

    public CreatorAccount addAccount(CreatorAccount a) {
        a.setCreator(this);
        accounts.add(a);
        return a;
    }

    private static final java.util.Set<String> SEA = java.util.Set.of("ID", "TH", "VN", "PH", "MY", "SG");

    /** 목표 국가(US, JP, SEA)에 이 채널의 등록 국가가 들어가는지 */
    public boolean inCountry(String target) {
        if (country == null) return false;
        return "SEA".equals(target) ? SEA.contains(country) : target.equals(country);
    }

    /** 국가 정보가 없을 때 영상 언어로 목표 국가를 가늠한다 */
    public boolean speaksFor(String target) {
        if (language == null) return false;
        String l = language.toLowerCase();
        return switch (target) {
            case "US" -> l.startsWith("en");
            case "JP" -> l.startsWith("ja");
            case "SEA" -> l.startsWith("id") || l.startsWith("th") || l.startsWith("vi") || l.startsWith("tl") || l.startsWith("fil") || l.startsWith("ms");
            default -> false;
        };
    }

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getCountry() { return country; }
    public String getRegion() { return region; }
    public String getLanguage() { return language; }
    public Set<CreatorAccount> getAccounts() { return accounts; }
}
