package io.github.lycoreco_neneko.monotone.util

import kotlin.random.Random

/**
 * 生成随机播放顺序：当前歌曲保持在第一位，其余歌曲随机排列。
 */
object QueueOrder {
    fun <T> withCurrentFirst(items: List<T>, currentIndex: Int, random: Random = Random.Default): List<T> {
        if (items.isEmpty()) return emptyList()
        val safeIndex = currentIndex.coerceIn(items.indices)
        val remaining = items.filterIndexed { index, _ -> index != safeIndex }.shuffled(random)
        return listOf(items[safeIndex]) + remaining
    }
}
