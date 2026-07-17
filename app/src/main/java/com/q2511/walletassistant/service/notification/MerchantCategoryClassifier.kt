package com.q2511.walletassistant.service.notification

import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.MerchantRuleEntity

data class SuggestedCategory(
    val categoryId: Long,
    val categoryName: String,
    val matchedKeyword: String
)

fun suggestCategoryForMerchant(merchant: String?): SuggestedCategory? {
    return suggestCategoryForMerchant(merchant, userRules = emptyList())
}

/**
 * 结合用户自定义规则的商户分类建议。
 *
 * 优先级：
 * 1. 用户启用的规则（按 priority 降序）
 * 2. 内置规则（按定义顺序）
 *
 * @param merchant 商户名称
 * @param userRules 用户启用的自定义规则列表
 * @return 分类建议，未命中返回 null
 */
fun suggestCategoryForMerchant(
    merchant: String?,
    userRules: List<MerchantRuleEntity>
): SuggestedCategory? {
    if (merchant.isNullOrBlank()) return null
    val normalizedMerchant = merchant.trim()

    // 1. 先检查用户规则（按 priority 降序，由 DAO 保证顺序）
    userRules.forEach { rule ->
        if (normalizedMerchant.contains(rule.keyword, ignoreCase = true)) {
            return SuggestedCategory(
                categoryId = rule.categoryId,
                categoryName = categoryNameOf(rule.categoryId),
                matchedKeyword = rule.keyword
            )
        }
    }

    // 2. 回退到内置规则
    merchantCategoryRules.forEach { rule ->
        val matchedKeyword = rule.keywords.firstOrNull { keyword ->
            normalizedMerchant.contains(keyword, ignoreCase = true)
        }
        if (matchedKeyword != null) {
            return SuggestedCategory(
                categoryId = rule.categoryId,
                categoryName = categoryNameOf(rule.categoryId),
                matchedKeyword = matchedKeyword
            )
        }
    }

    return null
}

private fun categoryNameOf(categoryId: Long): String {
    return DefaultCategories.items
        .firstOrNull { it.id == categoryId }
        ?.name
        ?: "其他"
}

private data class MerchantCategoryRule(
    val categoryId: Long,
    val keywords: List<String>
)

private val merchantCategoryRules = listOf(
    // 1. 饮食
    MerchantCategoryRule(
        categoryId = 1,
        keywords = listOf(
            "沙县", "兰州拉面", "麦当劳", "肯德基", "瑞幸", "星巴克",
            "美团", "饿了么", "餐厅", "饭店", "小吃",
            "华莱士", "必胜客", "海底捞", "呷哺呷哺", "黄焖鸡",
            "吉野家", "真功夫", "永和大王", "德克士", "汉堡王",
            "西贝", "外婆家", "太二", "烧烤", "火锅", "麻辣烫",
            "螺蛳粉", "面馆", "饺子", "包子", "早餐", "外卖",
            "食堂", "咖啡", "烘焙"
        )
    ),
    // 2. 零食
    MerchantCategoryRule(
        categoryId = 2,
        keywords = listOf(
            "喜茶", "蜜雪", "奶茶", "便利蜂", "罗森", "全家",
            "便利店", "零食",
            "奈雪", "茶百道", "古茗", "一点点", "COCO", "霸王茶姬",
            "冷饮", "甜品", "蛋糕", "面包", "糕点", "水果店",
            "冰淇淋", "糖果", "坚果"
        )
    ),
    // 3. 日常支出
    MerchantCategoryRule(
        categoryId = 3,
        keywords = listOf(
            "话费", "流量", "快递", "理发", "干洗", "打印",
            "邮费", "生活缴费", "物业费", "水电费", "日用品",
            "洗护", "维修", "杂项", "邮政", "顺丰", "中通",
            "圆通", "韵达", "申通", "EMS"
        )
    ),
    // 4. 交通
    MerchantCategoryRule(
        categoryId = 4,
        keywords = listOf(
            "滴滴", "高德打车", "地铁", "公交", "停车", "加油",
            "哈啰", "美团单车", "青桔", "曹操出行", "T3出行",
            "机票", "火车票", "高铁", "充电", "ETC", "高速",
            "中石化", "中石油", "壳牌"
        )
    ),
    // 5. 购物
    MerchantCategoryRule(
        categoryId = 5,
        keywords = listOf(
            "淘宝", "京东", "拼多多", "天猫", "超市", "商场",
            "抖音商城", "快手", "闲鱼", "得物", "唯品会", "苏宁",
            "1688", "服装", "百货", "日用品", "当当",
            "网易严选", "小米", "华为商城", "苹果"
        )
    ),
    // 6. 娱乐
    MerchantCategoryRule(
        categoryId = 6,
        keywords = listOf(
            "腾讯视频", "爱奇艺", "网易云", "电影", "游戏",
            "哔哩哔哩", "B站", "QQ音乐", "KTV", "酒吧",
            "健身房", "游泳", "台球", "网吧", "剧本杀",
            "优酷", "芒果TV", "抖音", "快手", "Steam",
            "电竞", "演出", "演唱会", "景点", "门票", "旅游"
        )
    ),
    // 7. 居住
    MerchantCategoryRule(
        categoryId = 7,
        keywords = listOf(
            "房租", "房贷", "物业", "水电", "煤气", "暖气",
            "维修", "装修", "保洁", "搬家", "中介", "宽带",
            "电信", "联通", "移动"
        )
    ),
    // 8. 医疗
    MerchantCategoryRule(
        categoryId = 8,
        keywords = listOf(
            "医院", "药房", "药店", "诊所",
            "体检", "牙科", "眼科", "中医", "挂号", "医保",
            "医保卡", "门诊", "急诊", "住院"
        )
    ),
    // 9. 学习
    MerchantCategoryRule(
        categoryId = 9,
        keywords = listOf(
            "书", "课程", "培训", "考试", "文具", "知网",
            "得到", "喜马拉雅", "学堂", "知识付费", "报名",
            "学费", "教材", "图书馆", "考研", "考证"
        )
    )
)
