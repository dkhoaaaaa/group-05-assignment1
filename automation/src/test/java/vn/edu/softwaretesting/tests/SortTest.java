package vn.edu.softwaretesting.tests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import vn.edu.softwaretesting.core.WebTestBase;
import vn.edu.softwaretesting.pages.InventoryPage;
import vn.edu.softwaretesting.pages.LoginPage;

/**
 * Test cases cho FR-04: Sắp xếp sản phẩm
 * 8 test case EP/BVA theo đúng thứ tự EP1..EP5, BVA1..BVA3,
 * kết hợp @ValueSource, @MethodSource và @CsvSource.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SortTest extends WebTestBase {

    private LoginPage loginPage;
    private InventoryPage inventoryPage;

    @BeforeEach
    void initPages() {
        loginPage = new LoginPage(driver, baseUrl);
        inventoryPage = new InventoryPage(driver);
    }

    private void login() {
        loginPage.open();
        loginPage.login("standard_user", "secret_sauce");
        inventoryPage.open();
    }

    private void assertNamesSorted(List<String> names, boolean ascending, String message) {
        assertTrue(!names.isEmpty(), "Phải có sản phẩm hiển thị");
        List<String> expected = new ArrayList<>(names);
        expected.sort(ascending ? Comparator.naturalOrder() : Comparator.reverseOrder());
        assertEquals(expected, names, message);
    }

    private void assertPricesSorted(List<Double> prices, boolean ascending, String message) {
        assertTrue(!prices.isEmpty(), "Phải có sản phẩm hiển thị");
        List<Double> expected = new ArrayList<>(prices);
        expected.sort(ascending ? Comparator.naturalOrder() : Comparator.reverseOrder());
        assertEquals(expected, prices, message);
    }

    private void assertBoundaryFirstPrice(
            String tcId, String sortOption, double expectedPrice, boolean lowestFirst) {
        login();
        inventoryPage.selectSort(sortOption);

        List<Double> prices = inventoryPage.getItemPrices();
        assertEquals(6, prices.size(), tcId + ": Trang inventory phải có đủ 6 sản phẩm");

        double firstPrice = prices.get(0);
        double boundary = lowestFirst
                ? Collections.min(prices)
                : Collections.max(prices);

        assertEquals(boundary, firstPrice, 0.001,
                tcId + ": Sản phẩm đầu tiên phải có giá " + (lowestFirst ? "thấp nhất" : "cao nhất"));
        assertEquals(expectedPrice, firstPrice, 0.001,
                tcId + ": Giá sản phẩm đầu tiên phải là $" + expectedPrice);
    }

    // ==================== Test Cases với EP ====================

    @ParameterizedTest(name = "[{index}] sort=''{0}''")
    @Order(1)
    @ValueSource(strings = {"az", "za"})
    @DisplayName("TC-SORT-EP1 & TC-SORT-EP2: Sắp xếp theo tên (az, za)")
    void testSortByName(String sortOption) {
        login();
        inventoryPage.selectSort(sortOption);
        // xác định chiều sắp xếp
        boolean ascending = "az".equals(sortOption);
        assertNamesSorted(
                // lấy danh sách sản phẩm hiển thị trên web
                inventoryPage.getItemNames(),
                ascending,
                "Danh sách phải được sắp xếp " + (ascending ? "A->Z" : "Z->A"));
    }

    static Stream<Arguments> priceSortCases() {
        return Stream.of(
                Arguments.of("TC-SORT-EP3", "lohi", true),
                Arguments.of("TC-SORT-EP4", "hilo", false));
    }

    @ParameterizedTest(name = "{0}: sort=''{1}'', ascending={2}")
    @Order(2)
    @MethodSource("priceSortCases")
    @DisplayName("TC-SORT-EP3 & TC-SORT-EP4: Sắp xếp theo giá (lohi, hilo)")
    void testSortByPrice(String tcId, String sortOption, boolean ascending) {
        login();
        inventoryPage.selectSort(sortOption);
        assertPricesSorted(
                inventoryPage.getItemPrices(),
                ascending,
                tcId + ": Danh sách phải được sắp xếp theo giá "
                        + (ascending ? "tăng dần" : "giảm dần"));
    }

    @Test
    @Order(3)
    @DisplayName("TC-SORT-EP5: Trạng thái mặc định (không chọn sort)")
    void testDefaultSort() {
        login();
        assertNamesSorted(inventoryPage.getItemNames(), true,
                "Thứ tự mặc định ban đầu của app phải là A->Z");
    }

    // ==================== Test Cases với BVA ====================

    @ParameterizedTest(name = "{0}: sort=''{1}'', expectedFirstPrice=${2}")
    @Order(4)
    @CsvSource({
        "TC-SORT-BVA1, lohi, 7.99, true",
        "TC-SORT-BVA2, hilo, 49.99, false"
    })
    @DisplayName("TC-SORT-BVA1 & TC-SORT-BVA2: Kiểm tra boundary giá min ($7.99) và max ($49.99)")
    void testBoundaryPriceSort(
            String tcId, String sortOption, double expectedPrice, boolean lowestFirst) {
        assertBoundaryFirstPrice(tcId, sortOption, expectedPrice, lowestFirst);
    }

    @Test
    @Order(5)
    @DisplayName("TC-SORT-BVA3: Sản phẩm giữa danh sách thỏa mãn prev <= middle <= next")
    void testMiddleItemSort() {
        login();
        inventoryPage.selectSort("az");

        List<String> names = inventoryPage.getItemNames();
        assertEquals(6, names.size(), "Trang inventory phải có đủ 6 sản phẩm");

        int middleIndex = names.size() / 2;
        String prevName = names.get(middleIndex - 1);
        String middleName = names.get(middleIndex);
        String nextName = names.get(middleIndex + 1);

        assertTrue(prevName.compareTo(middleName) <= 0, "Tên trước phải <= tên giữa");
        assertTrue(middleName.compareTo(nextName) <= 0, "Tên giữa phải <= tên sau");
    }
}
