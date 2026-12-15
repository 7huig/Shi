package io.github.huig7.shi.data.repository

import io.github.huig7.shi.domain.model.LedgerSnapshot

internal fun validateSnapshot(snapshot: LedgerSnapshot) {
    val categories = snapshot.categories.associateBy { it.id }
    require(categories.size == snapshot.categories.size) { "分类 ID 重复" }
    val used = snapshot.events.mapTo(hashSetOf()) { it.categoryId }
    require(categories.values.any { it.parentId == null && !it.archived && (!it.isSystem || it.id in used) }) {
        "备份中没有可用的顶层分类，已取消导入"
    }
    for (item in categories.values) {
        require(item.id > 0 && item.name.isNotBlank()) { "分类无效" }
        var parent = item.parentId
        var depth = 1
        while (parent != null) {
            require(++depth <= 3) { "分类存在循环或超过三级" }
            parent = requireNotNull(categories[parent]) { "找不到父分类" }.parentId
        }
    }
    val uuids = hashSetOf<String>()
    snapshot.events.forEach {
        require(it.categoryId in categories) { "备份文件缺少事件对应的分类" }
        require(it.endAt >= it.startAt && it.startAt >= -2208988800000L && it.endAt < 4133980800000L) {
            "记录日期超出可编辑范围（1900–2100）"
        }
        require(it.uuid.isNullOrBlank() || uuids.add(it.uuid)) { "备份存在重复记录 ID" }
    }
    val plans = hashSetOf<Long>()
    snapshot.plans.forEach {
        require(it.categoryId in categories && plans.add(it.categoryId) &&
            it.dailyGoalMinutes in 0..1440 && (it.intervalMinutes == 0 || it.intervalMinutes in 5..10080) &&
            it.fixedTimes.size <= 8 && it.fixedTimes.distinctBy { f -> f.minuteOfDay }.size == it.fixedTimes.size &&
            it.fixedTimes.all { f -> f.minuteOfDay in 0..1439 && f.leadMinutes in 0..180 }
        ) { "分类目标或提醒参数无效" }
    }
}
