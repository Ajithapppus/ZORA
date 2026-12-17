package com.example.domain

import com.example.data.model.MotivationCategory
import com.example.data.model.MotivationHistoryEntry
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SleepSession

data class MotivationCandidate(
    val id: String,
    val category: MotivationCategory,
    val text: String
)

object MotivationEngine {

    private val goodSleepMessages = listOf(
        MotivationCandidate("good_1", MotivationCategory.GOOD_SLEEP, "Amazing! You had a great night's sleep. Your body is ready for a fresh new day!"),
        MotivationCandidate("good_2", MotivationCategory.GOOD_SLEEP, "Well done! Your body got the rest it deserved. Keep building this healthy habit!"),
        MotivationCandidate("good_3", MotivationCategory.GOOD_SLEEP, "You did it! Another beautiful night of quality rest. Stay consistent!"),
        MotivationCandidate("good_4", MotivationCategory.GOOD_SLEEP, "Your sleep routine is improving. Every good night makes a lasting difference!"),
        MotivationCandidate("good_5", MotivationCategory.GOOD_SLEEP, "Wonderful work! You're building a healthier sleep routine. Keep taking care of yourself and make today amazing!")
    )

    private val lowSleepMessages = listOf(
        MotivationCandidate("low_1", MotivationCategory.LOW_SLEEP, "Not your best night? That's okay. Tonight is another opportunity to rest better."),
        MotivationCandidate("low_2", MotivationCategory.LOW_SLEEP, "Your body needs a little extra care today. Take it easy and listen to yourself."),
        MotivationCandidate("low_3", MotivationCategory.LOW_SLEEP, "Every day is a new beginning. Let's work towards a better night's sleep tonight."),
        MotivationCandidate("low_4", MotivationCategory.LOW_SLEEP, "Don't worry about one difficult night. Small improvements create lasting habits."),
        MotivationCandidate("low_5", MotivationCategory.LOW_SLEEP, "Rest is important. Give yourself time to recharge and keep things gentle today.")
    )

    private val recoveryExcellentMessages = listOf(
        MotivationCandidate("rec_exc_1", MotivationCategory.RECOVERY_EXCELLENT, "Your recovery looks great! Make the most of your day."),
        MotivationCandidate("rec_exc_2", MotivationCategory.RECOVERY_EXCELLENT, "Fantastic recovery! You're making great progress. Keep it up!")
    )

    private val recoveryGoodMessages = listOf(
        MotivationCandidate("rec_good_1", MotivationCategory.RECOVERY_GOOD, "You're doing well! Keep maintaining your healthy routine.")
    )

    private val recoveryModerateMessages = listOf(
        MotivationCandidate("rec_mod_1", MotivationCategory.RECOVERY_MODERATE, "Take a balanced approach today. Give your body time to recharge.")
    )

    private val recoveryLowMessages = listOf(
        MotivationCandidate("rec_low_1", MotivationCategory.RECOVERY_LOW, "Your body may need additional rest. Prioritize recovery and avoid pushing yourself too hard.")
    )

    fun selectMorningMotivation(
        userId: String,
        dateKey: String,
        session: SleepSession,
        recovery: RecoveryRecord?,
        streakCount: Long,
        recentMessageIds: List<String>
    ): MotivationHistoryEntry {
        if (streakCount >= 3L && !recentMessageIds.contains("streak_$streakCount")) {
            return MotivationHistoryEntry(
                userId = userId,
                messageId = "streak_$streakCount",
                category = MotivationCategory.STREAK.name,
                messageText = "Congratulations! You've achieved your sleep goal for $streakCount consecutive nights!",
                sleepSessionId = session.id.takeIf { it.isNotBlank() },
                dateKey = dateKey
            )
        }

        val pool = mutableListOf<MotivationCandidate>()
        if (session.sleepScore >= 75L) {
            pool.addAll(goodSleepMessages)
        } else {
            pool.addAll(lowSleepMessages)
        }

        val recoveryStatus = RecoveryStatus.fromRaw(recovery?.recoveryStatus)
        if (recovery?.recoveryScore != null && recoveryStatus != RecoveryStatus.INSUFFICIENT_DATA) {
            when (recoveryStatus) {
                RecoveryStatus.EXCELLENT -> pool.addAll(recoveryExcellentMessages)
                RecoveryStatus.GOOD -> pool.addAll(recoveryGoodMessages)
                RecoveryStatus.MODERATE -> pool.addAll(recoveryModerateMessages)
                RecoveryStatus.NEEDS_ATTENTION -> pool.addAll(recoveryLowMessages)
                RecoveryStatus.INSUFFICIENT_DATA -> Unit
            }
        }

        val fresh = pool.filterNot { it.id in recentMessageIds }
        val chosen = (fresh.ifEmpty { pool }).first()

        return MotivationHistoryEntry(
            userId = userId,
            messageId = chosen.id,
            category = chosen.category.name,
            messageText = chosen.text,
            sleepSessionId = session.id.takeIf { it.isNotBlank() },
            dateKey = dateKey
        )
    }
}
