package io.github.zoonone.toolshop.tests.ui;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.pages.ProductListPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("ui")
@DisplayName("상품 목록")
class CatalogTest extends UiTestBase {

    @Test
    @DisplayName("UI-01 검색 결과의 모든 상품명에 검색어가 들어 있다")
    void searchResultsContainSearchTerm() {
        ProductListPage list = new ProductListPage(page).open();

        int found = list.search("pliers");

        assertThat(found).as("검색 결과 건수").isPositive();
        assertThat(list.names()).as("검색 결과 상품명")
                .allSatisfy(name -> assertThat(name).containsIgnoringCase("pliers"));
    }

    @Test
    @DisplayName("UI-02 가격 낮은순으로 정렬하면 가격이 오름차순이다")
    void sortByPriceAscending() {
        ProductListPage list = new ProductListPage(page).open();

        list.sortBy("Price (Low - High)");

        assertThat(list.prices()).as("1페이지 가격").hasSizeGreaterThan(1).isSorted();
    }

    @Test
    @DisplayName("UI-03 이름 Z→A로 정렬하면 상품명이 내림차순이다")
    void sortByNameDescending() {
        ProductListPage list = new ProductListPage(page).open();

        list.sortBy("Name (Z - A)");

        assertThat(list.names()).as("1페이지 상품명")
                .hasSizeGreaterThan(1)
                .isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER.reversed());
    }
}
