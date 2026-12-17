package com.cooler.control.update

/**
 * 版本号比较（兼容 SemVer 预发布标签与 v 前缀），纯函数便于单测。
 */
object VersionUtil {

    private data class ParsedVersion(
        val core: List<Int>,
        val preRelease: List<String>,
    )

    /** candidate 是否比 current 新 */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = parse(candidate) ?: return false
        val b = parse(current) ?: return true

        val maxCore = maxOf(a.core.size, b.core.size)
        for (i in 0 until maxCore) {
            val x = a.core.getOrElse(i) { 0 }
            val y = b.core.getOrElse(i) { 0 }
            if (x != y) return x > y
        }

        // 主版本号一致时：正式版 > 预发布版
        if (a.preRelease.isEmpty() && b.preRelease.isEmpty()) return false
        if (a.preRelease.isEmpty()) return true
        if (b.preRelease.isEmpty()) return false

        val maxPre = maxOf(a.preRelease.size, b.preRelease.size)
        for (i in 0 until maxPre) {
            val left = a.preRelease.getOrNull(i)
            val right = b.preRelease.getOrNull(i)
            if (left == null) return false
            if (right == null) return true
            if (left == right) continue
            val leftNum = left.toIntOrNull()
            val rightNum = right.toIntOrNull()
            return when {
                leftNum != null && rightNum != null -> leftNum > rightNum
                leftNum != null -> false // SemVer: 数字标识优先级低于字符标识
                rightNum != null -> true
                else -> left > right
            }
        }
        return false
    }

    private fun parse(raw: String): ParsedVersion? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("+")
            .trim()
        if (cleaned.isEmpty()) return null

        val dashIndex = cleaned.indexOf('-')
        val corePart = if (dashIndex >= 0) cleaned.substring(0, dashIndex) else cleaned
        val prePart = if (dashIndex >= 0) cleaned.substring(dashIndex + 1) else ""

        val core = corePart.split(".").map { it.trim().toIntOrNull() ?: return null }
        if (core.isEmpty()) return null

        val pre = if (prePart.isBlank()) emptyList() else prePart.split(".").map { it.trim() }.filter { it.isNotEmpty() }
        return ParsedVersion(core, pre)
    }
}
