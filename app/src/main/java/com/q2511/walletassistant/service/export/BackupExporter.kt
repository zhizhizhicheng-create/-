package com.q2511.walletassistant.service.export

import com.q2511.walletassistant.data.local.BackupData
import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * 备份文件解析失败时抛出。
 *
 * 可能原因：JSON 格式损坏、version 字段缺失或不支持、缺少必要字段、字段类型错误。
 * 调用方（UI 层）应捕获此异常并提示用户，绝不能让损坏文件破坏现有数据。
 */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 备份导出/导入：BackupData ↔ JSON 字符串。
 *
 * 设计目标：
 * - 纯函数，无 Android/IO 关注（IO 在调用方完成），方便单元测试。
 * - 使用 Android 内置 org.json，零新增依赖。
 * - 备份文件是 UTF-8 的 JSON 文本，扩展名 .wabak。
 *
 * 备份文件结构：
 * ```json
 * {
 *   "version": 1,
 *   "createdAt": 1718700000000,
 *   "appVersion": "1.0",
 *   "transactions": [...],
 *   "categories": [...],
 *   "budgets": [...],
 *   "pendingTransactions": [...]
 * }
 * ```
 *
 * 字段序列化约定：
 * - 可空字段为 null 时，省略该 key（节省体积；反序列化时 null 默认值会补回）。
 * - Boolean 用 JSON 的 true/false，不用 0/1。
 * - Long 用 JSON 数字，注意金额（分）可能很大，全部走 getLong，避免精度问题。
 */
object BackupExporter {

    /** 备份格式版本。未来结构变化时递增，旧备份由 parse() 拒绝。 */
    const val BACKUP_VERSION = 1

    /**
     * 将 BackupData 序列化为 JSON 字符串。
     *
     * @param data 已从数据库读出的备份数据
     * @param createdAt 备份生成时间戳（毫秒），默认取当前时间
     * @param appVersion 生成此备份的 App 版本号（用于排查兼容性问题），默认空串
     * @return JSON 字符串（UTF-8 文本）
     */
    fun export(
        data: BackupData,
        createdAt: Long = System.currentTimeMillis(),
        appVersion: String = ""
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("createdAt", createdAt)
        root.put("appVersion", appVersion)
        root.put("transactions", transactionsToJson(data.transactions))
        root.put("categories", categoriesToJson(data.categories))
        root.put("budgets", budgetsToJson(data.budgets))
        root.put("pendingTransactions", pendingToJson(data.pendingTransactions))
        root.put("merchantRules", merchantRulesToJson(data.merchantRules))
        return root.toString()
    }

    /**
     * 将 JSON 字符串反序列化为 BackupData。
     *
     * 校验策略（任一不通过都抛 [BackupFormatException]）：
     * - 必须是合法 JSON。
     * - 顶层必须是 JSONObject。
     * - 必须包含 version 字段且等于 [BACKUP_VERSION]。
     * - 五张表的 key 必须存在且为数组；数组允许为空。
     * - 数组里每个对象必须包含该表的全部非空字段（可空字段缺失时回退 null）。
     *
     * 不会修改任何外部状态；解析成功后由调用方决定是否写入数据库。
     */
    fun parse(json: String): BackupData {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw BackupFormatException("备份文件不是合法的 JSON", e)
        }

        val version = root.optInt("version", -1)
        if (version != BACKUP_VERSION) {
            throw BackupFormatException("不支持的备份版本：$version，当前仅支持版本 $BACKUP_VERSION")
        }

        return BackupData(
            transactions = parseArray(root, "transactions") { txFromJson(it) },
            categories = parseArray(root, "categories") { categoryFromJson(it) },
            budgets = parseArray(root, "budgets") { budgetFromJson(it) },
            pendingTransactions = parseArray(root, "pendingTransactions") { pendingFromJson(it) },
            merchantRules = parseArrayOrEmpty(root, "merchantRules") { ruleFromJson(it) }
        )
    }

    // ── 序列化：Entity → JSONObject ──────────────────────────

    private fun transactionsToJson(items: List<TransactionEntity>): JSONArray {
        val array = JSONArray()
        items.forEach { tx ->
            val o = JSONObject()
            o.put("id", tx.id)
            o.put("amountCents", tx.amountCents)
            tx.categoryId?.let { o.put("categoryId", it) }
            tx.merchant?.let { o.put("merchant", it) }
            tx.note?.let { o.put("note", it) }
            o.put("occurredAtMillis", tx.occurredAtMillis)
            o.put("source", tx.source)
            o.put("includeInBudget", tx.includeInBudget)
            o.put("createdAtMillis", tx.createdAtMillis)
            o.put("updatedAtMillis", tx.updatedAtMillis)
            array.put(o)
        }
        return array
    }

    private fun categoriesToJson(items: List<CategoryEntity>): JSONArray {
        val array = JSONArray()
        items.forEach { c ->
            val o = JSONObject()
            o.put("id", c.id)
            o.put("name", c.name)
            c.parentId?.let { o.put("parentId", it) }
            o.put("iconText", c.iconText)
            o.put("colorHex", c.colorHex)
            o.put("sortOrder", c.sortOrder)
            o.put("isDefault", c.isDefault)
            o.put("isActive", c.isActive)
            array.put(o)
        }
        return array
    }

    private fun budgetsToJson(items: List<BudgetEntity>): JSONArray {
        val array = JSONArray()
        items.forEach { b ->
            val o = JSONObject()
            o.put("month", b.month)
            o.put("categoryId", b.categoryId)
            o.put("amountCents", b.amountCents)
            o.put("alertRatio", b.alertRatio.toDouble())
            o.put("rolloverEnabled", b.rolloverEnabled)
            o.put("updatedAtMillis", b.updatedAtMillis)
            array.put(o)
        }
        return array
    }

    private fun merchantRulesToJson(items: List<MerchantRuleEntity>): JSONArray {
        val array = JSONArray()
        items.forEach { r ->
            val o = JSONObject()
            o.put("id", r.id)
            o.put("keyword", r.keyword)
            o.put("categoryId", r.categoryId)
            o.put("isEnabled", r.isEnabled)
            o.put("priority", r.priority)
            o.put("createdAtMillis", r.createdAtMillis)
            o.put("updatedAtMillis", r.updatedAtMillis)
            array.put(o)
        }
        return array
    }

    private fun pendingToJson(items: List<PendingTransactionEntity>): JSONArray {
        val array = JSONArray()
        items.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id)
            o.put("channel", p.channel)
            o.put("amountCents", p.amountCents)
            p.merchant?.let { o.put("merchant", it) }
            p.rawTitle?.let { o.put("rawTitle", it) }
            p.rawText?.let { o.put("rawText", it) }
            o.put("notificationPostTimeMillis", p.notificationPostTimeMillis)
            o.put("createdAtMillis", p.createdAtMillis)
            o.put("isResolved", p.isResolved)
            array.put(o)
        }
        return array
    }

    // ── 反序列化：JSONObject → Entity ────────────────────────

    private fun txFromJson(o: JSONObject): TransactionEntity {
        return TransactionEntity(
            id = o.getLong("id"),
            amountCents = o.getLong("amountCents"),
            categoryId = o.optLongOrNull("categoryId"),
            merchant = o.optStringOrNull("merchant"),
            note = o.optStringOrNull("note"),
            occurredAtMillis = o.getLong("occurredAtMillis"),
            source = o.getString("source"),
            includeInBudget = o.optBoolean("includeInBudget", true),
            createdAtMillis = o.getLong("createdAtMillis"),
            updatedAtMillis = o.getLong("updatedAtMillis")
        )
    }

    private fun categoryFromJson(o: JSONObject): CategoryEntity {
        return CategoryEntity(
            id = o.getLong("id"),
            name = o.getString("name"),
            parentId = o.optLongOrNull("parentId"),
            iconText = o.getString("iconText"),
            colorHex = o.getString("colorHex"),
            sortOrder = o.getInt("sortOrder"),
            isDefault = o.optBoolean("isDefault", true),
            isActive = o.optBoolean("isActive", true)
        )
    }

    private fun budgetFromJson(o: JSONObject): BudgetEntity {
        return BudgetEntity(
            month = o.getString("month"),
            categoryId = o.getLong("categoryId"),
            amountCents = o.getLong("amountCents"),
            alertRatio = o.getDouble("alertRatio").toFloat(),
            rolloverEnabled = o.optBoolean("rolloverEnabled", false),
            updatedAtMillis = o.getLong("updatedAtMillis")
        )
    }

    private fun pendingFromJson(o: JSONObject): PendingTransactionEntity {
        return PendingTransactionEntity(
            id = o.getLong("id"),
            channel = o.getString("channel"),
            amountCents = o.getLong("amountCents"),
            merchant = o.optStringOrNull("merchant"),
            rawTitle = o.optStringOrNull("rawTitle"),
            rawText = o.optStringOrNull("rawText"),
            notificationPostTimeMillis = o.getLong("notificationPostTimeMillis"),
            createdAtMillis = o.getLong("createdAtMillis"),
            isResolved = o.optBoolean("isResolved", false),
            orderNumber = o.optStringOrNull("orderNumber")
        )
    }

    private fun ruleFromJson(o: JSONObject): MerchantRuleEntity {
        return MerchantRuleEntity(
            id = o.getLong("id"),
            keyword = o.getString("keyword"),
            categoryId = o.getLong("categoryId"),
            isEnabled = o.optBoolean("isEnabled", true),
            priority = o.optInt("priority", 100),
            createdAtMillis = o.getLong("createdAtMillis"),
            updatedAtMillis = o.getLong("updatedAtMillis")
        )
    }

    // ── JSON 工具 ───────────────────────────────────────────

    /**
     * 解析顶层某个 key 的数组，逐项用 [mapper] 转换。
     * key 缺失时返回空列表（向后兼容旧备份文件）。
     */
    private inline fun <T> parseArrayOrEmpty(
        root: JSONObject,
        key: String,
        mapper: (JSONObject) -> T
    ): List<T> {
        if (!root.has(key) || root.isNull(key)) return emptyList()
        return parseArray(root, key, mapper)
    }

    /**
     * 解析顶层某个 key 的数组，逐项用 [mapper] 转换。
     * key 缺失或不是数组时抛 BackupFormatException。
     */
    private inline fun <T> parseArray(
        root: JSONObject,
        key: String,
        mapper: (JSONObject) -> T
    ): List<T> {
        if (!root.has(key) || root.isNull(key)) {
            throw BackupFormatException("备份缺少必要的字段：$key")
        }
        val array = try {
            root.getJSONArray(key)
        } catch (e: JSONException) {
            throw BackupFormatException("字段 $key 不是数组", e)
        }
        val result = ArrayList<T>(array.length())
        for (i in 0 until array.length()) {
            val item = try {
                array.getJSONObject(i)
            } catch (e: JSONException) {
                throw BackupFormatException("$key 的第 ${i + 1} 条记录不是对象", e)
            }
            result += try {
                mapper(item)
            } catch (e: JSONException) {
                throw BackupFormatException("$key 的第 ${i + 1} 条记录字段不完整或类型错误", e)
            } catch (e: BackupFormatException) {
                throw e
            }
        }
        return result
    }

    /** 取可空 Long：key 缺失或为 null 时返回 null，否则返回值。 */
    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    /** 取可空 String：key 缺失、为 null 或为空串时返回 null。 */
    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key, "")
        return v.ifEmpty { null }
    }
}
