package com.smsintelligence.core.domain.model

/**
 * Nature of a message / sender with respect to user action.
 *
 * ACTION_BASED: sent because of a user action or an account transaction
 * (orders, delivery, payment, login/OTP, booking, ...).
 * ADVERTISING: promotional message inviting a purchase or participation.
 * INFORMATIONAL: general service / informational announcement.
 * MIXED: a sender that regularly sends both action-based and advertising
 * messages. Used only at sender level.
 */
object EngagementType {
    const val ACTION_BASED = "ACTION_BASED"
    const val ADVERTISING = "ADVERTISING"
    const val INFORMATIONAL = "INFORMATIONAL"
    const val MIXED = "MIXED"
    const val UNKNOWN = "UNKNOWN"
}

data class SenderEngagementCount(
    val senderId: Long,
    val engagementType: String,
    val count: Int
)

data class EngagementSummary(
    val actionCount: Int = 0,
    val advertisingCount: Int = 0,
    val informationalCount: Int = 0,
    val unknownCount: Int = 0
) {
    val classifiedCount: Int
        get() = actionCount + advertisingCount + informationalCount

    val behaviorType: String
        get() {
            if (classifiedCount == 0) return EngagementType.UNKNOWN
            val actionShare = actionCount.toFloat() / classifiedCount
            val advertisingShare = advertisingCount.toFloat() / classifiedCount
            val informationalShare = informationalCount.toFloat() / classifiedCount

            return when {
                // A sender that does both gets a clear mixed label.
                actionShare >= 0.20f && advertisingShare >= 0.20f -> EngagementType.MIXED
                advertisingShare >= 0.60f -> EngagementType.ADVERTISING
                actionShare >= 0.60f -> EngagementType.ACTION_BASED
                informationalShare >= 0.60f -> EngagementType.INFORMATIONAL
                actionCount >= advertisingCount && actionCount >= informationalCount ->
                    EngagementType.ACTION_BASED
                advertisingCount >= actionCount && advertisingCount >= informationalCount ->
                    EngagementType.ADVERTISING
                informationalCount > 0 -> EngagementType.INFORMATIONAL
                else -> EngagementType.UNKNOWN
            }
        }
}

/**
 * Group the per-sender engagement rows returned by the database into one
 * summary per sender.
 */
fun summarizeBySender(counts: List<SenderEngagementCount>): Map<Long, EngagementSummary> {
    val result = mutableMapOf<Long, EngagementSummary>()
    for (item in counts) {
        val current = result[item.senderId] ?: EngagementSummary()
        val updated = when (item.engagementType) {
            EngagementType.ACTION_BASED ->
                current.copy(actionCount = current.actionCount + item.count)
            EngagementType.ADVERTISING ->
                current.copy(advertisingCount = current.advertisingCount + item.count)
            EngagementType.INFORMATIONAL ->
                current.copy(informationalCount = current.informationalCount + item.count)
            else ->
                current.copy(unknownCount = current.unknownCount + item.count)
        }
        result[item.senderId] = updated
    }
    return result
}
