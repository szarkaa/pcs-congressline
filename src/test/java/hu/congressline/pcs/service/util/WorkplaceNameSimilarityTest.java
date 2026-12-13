package hu.congressline.pcs.service.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class WorkplaceNameSimilarityTest {

    private static final String MUZEUM = "Nemzeti Múzeum";
    private static final String MUZEUM_WITH_ARTICLE = "A Nemzeti Muzeum";
    private static final String MUZEUM_TYPO = "Nemzti muzeum";
    private static final String SEMMELWEIS = "Semmelweis Egyetem";
    private static final String DEBRECEN = "Debreceni Egyetem";
    private static final String SEMMELWEIS_LOWER = "Semmelweis egyetem.";

    @Test
    void normalize_removesAccentsCasePunctuationSpacesAndArticles() {
        assertThat(WorkplaceNameSimilarity.normalize("A Nemzeti Múzeum, Budapest")).isEqualTo("nemzetimuzeumbudapest");
        assertThat(WorkplaceNameSimilarity.normalize(null)).isEmpty();
    }

    @Test
    void isSimilar_acceptsSmallTypos_rejectsDifferentNames() {
        assertThat(similar(MUZEUM, MUZEUM_WITH_ARTICLE)).isTrue();
        assertThat(similar(MUZEUM, MUZEUM_TYPO)).isTrue();
        assertThat(similar(SEMMELWEIS, DEBRECEN)).isFalse();
        assertThat(similar("Szent János Kórház", "Szent Imre Kórház")).isFalse();
        assertThat(similar("MTA", "MTI")).isFalse();
        assertThat(similar("", "")).isFalse();
    }

    @Test
    void groupSimilar_returnsOnlyGroupsOfAtLeastTwo_largestFirst_membersByName() {
        List<String> names = List.of(MUZEUM_TYPO, SEMMELWEIS, MUZEUM, DEBRECEN,
            MUZEUM_WITH_ARTICLE, SEMMELWEIS_LOWER, "Pécsi Tudományegyetem");

        List<List<String>> groups = WorkplaceNameSimilarity.groupSimilar(names, Function.identity());

        assertThat(groups).containsExactly(
            List.of(MUZEUM_WITH_ARTICLE, MUZEUM, MUZEUM_TYPO),
            List.of(SEMMELWEIS, SEMMELWEIS_LOWER));
    }

    private static boolean similar(String a, String b) {
        return WorkplaceNameSimilarity.isSimilar(WorkplaceNameSimilarity.normalize(a), WorkplaceNameSimilarity.normalize(b));
    }
}
