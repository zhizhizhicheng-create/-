package com.q2511.walletassistant.service.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MerchantCategoryClassifierTest {
    @Test
    fun suggestCategoryForMerchant_matchesFoodKeywords() {
        val suggestion = suggestCategoryForMerchant("沙县小吃")

        assertEquals(1L, suggestion?.categoryId)
        assertEquals("饮食", suggestion?.categoryName)
        assertEquals("沙县", suggestion?.matchedKeyword)
    }

    @Test
    fun suggestCategoryForMerchant_matchesSnackKeywords() {
        val suggestion = suggestCategoryForMerchant("罗森便利店")

        assertEquals(2L, suggestion?.categoryId)
        assertEquals("零食", suggestion?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_matchesTransportKeywords() {
        val suggestion = suggestCategoryForMerchant("滴滴出行")

        assertEquals(4L, suggestion?.categoryId)
        assertEquals("交通", suggestion?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_returnsNullWhenNoKeywordMatches() {
        assertNull(suggestCategoryForMerchant(null))
        assertNull(suggestCategoryForMerchant(""))
        assertNull(suggestCategoryForMerchant("未知商户"))
    }

    // ── 新增分类 3：日常支出 ──────────────────────────────────

    @Test
    fun suggestCategoryForMerchant_matchesDailyExpenseKeywords() {
        assertEquals(3L, suggestCategoryForMerchant("中国移动话费充值")?.categoryId)
        assertEquals("日常支出", suggestCategoryForMerchant("快递")?.categoryName)
        assertEquals(3L, suggestCategoryForMerchant("顺丰速运")?.categoryId)
        assertEquals(3L, suggestCategoryForMerchant("理发店")?.categoryId)
    }

    // ── 新增分类 7：居住 ──────────────────────────────────────

    @Test
    fun suggestCategoryForMerchant_matchesHousingKeywords() {
        assertEquals(7L, suggestCategoryForMerchant("房租")?.categoryId)
        assertEquals("居住", suggestCategoryForMerchant("物业")?.categoryName)
        assertEquals(7L, suggestCategoryForMerchant("中国电信宽带")?.categoryId)
        assertEquals(7L, suggestCategoryForMerchant("保洁服务")?.categoryId)
    }

    // ── 新增分类 9：学习 ──────────────────────────────────────

    @Test
    fun suggestCategoryForMerchant_matchesLearningKeywords() {
        assertEquals(9L, suggestCategoryForMerchant("考研培训")?.categoryId)
        assertEquals("学习", suggestCategoryForMerchant("知网")?.categoryName)
        assertEquals(9L, suggestCategoryForMerchant("喜马拉雅")?.categoryId)
        assertEquals(9L, suggestCategoryForMerchant("书店")?.categoryId)
    }

    // ── 扩展关键词测试 ────────────────────────────────────────

    @Test
    fun suggestCategoryForMerchant_matchesExpandedFoodKeywords() {
        assertEquals("饮食", suggestCategoryForMerchant("海底捞火锅")?.categoryName)
        assertEquals("饮食", suggestCategoryForMerchant("华莱士")?.categoryName)
        assertEquals("饮食", suggestCategoryForMerchant("黄焖鸡米饭")?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_matchesExpandedSnackKeywords() {
        assertEquals("零食", suggestCategoryForMerchant("茶百道")?.categoryName)
        assertEquals("零食", suggestCategoryForMerchant("奈雪的茶")?.categoryName)
        assertEquals("零食", suggestCategoryForMerchant("蛋糕店")?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_matchesExpandedTransportKeywords() {
        assertEquals("交通", suggestCategoryForMerchant("哈啰单车")?.categoryName)
        assertEquals("交通", suggestCategoryForMerchant("中石化加油")?.categoryName)
        assertEquals("交通", suggestCategoryForMerchant("高德打车")?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_matchesExpandedEntertainmentKeywords() {
        assertEquals("娱乐", suggestCategoryForMerchant("哔哩哔哩")?.categoryName)
        assertEquals("娱乐", suggestCategoryForMerchant("KTV")?.categoryName)
        assertEquals("娱乐", suggestCategoryForMerchant("健身房")?.categoryName)
    }

    @Test
    fun suggestCategoryForMerchant_matchesExpandedMedicalKeywords() {
        assertEquals("医疗", suggestCategoryForMerchant("体检中心")?.categoryName)
        assertEquals("医疗", suggestCategoryForMerchant("牙科诊所")?.categoryName)
    }
}
