package com.julesmeister.deutschcraft.feature.sync

import com.julesmeister.deutschcraft.core.database.entity.mission.MissionObjectiveProgressEntity
import com.julesmeister.deutschcraft.feature.sync.domain.SyncMergePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionProgressNormalizationTest {

    private fun progress(
        missionId: String,
        objectiveId: String,
        completed: Boolean = true
    ): MissionObjectiveProgressEntity {
        return MissionObjectiveProgressEntity(
            conversationMissionId = missionId,
            objectiveId = objectiveId,
            isCompleted = completed,
            completedAt = if (completed) 1_700L else null,
            completedByMessageId = if (completed) "message-1" else null,
            confidence = if (completed) 0.85f else 0f,
            updatedAt = 1_800L
        )
    }

    @Test
    fun foreignMissionIdIsReownedToCanonicalMission() {
        val result =
            SyncMergePolicy.normalizeObjectiveProgress(
                canonicalMissionId = "mission-canonical",
                validObjectiveIds = setOf("objective-1"),
                downloadedProgress = listOf(
                    progress("mission-stale", "objective-1")
                )
            )

        assertEquals(1, result.size)
        assertEquals("mission-canonical", result.single().conversationMissionId)
    }

    @Test
    fun progressForUnknownObjectiveIsDropped() {
        val result =
            SyncMergePolicy.normalizeObjectiveProgress(
                canonicalMissionId = "mission-canonical",
                validObjectiveIds = setOf("objective-1"),
                downloadedProgress = listOf(
                    progress("mission-canonical", "objective-1"),
                    progress("mission-canonical", "objective-unknown")
                )
            )

        assertEquals(listOf("objective-1"), result.map { it.objectiveId })
    }

    @Test
    fun completionEvidenceSurvivesNormalization() {
        val result =
            SyncMergePolicy.normalizeObjectiveProgress(
                canonicalMissionId = "mission-canonical",
                validObjectiveIds = setOf("objective-1"),
                downloadedProgress = listOf(
                    progress("mission-stale", "objective-1")
                )
            ).single()

        assertTrue(result.isCompleted)
        assertEquals(1_700L, result.completedAt)
        assertEquals("message-1", result.completedByMessageId)
        assertEquals(0.85f, result.confidence, 0.0001f)
        assertEquals(1_800L, result.updatedAt)
    }

    @Test
    fun incompleteProgressIsPreserved() {
        val result =
            SyncMergePolicy.normalizeObjectiveProgress(
                canonicalMissionId = "mission-canonical",
                validObjectiveIds = setOf("objective-2"),
                downloadedProgress = listOf(
                    progress("mission-stale", "objective-2", completed = false)
                )
            ).single()

        assertEquals(false, result.isCompleted)
        assertEquals(null, result.completedAt)
        assertEquals(null, result.completedByMessageId)
    }

    @Test
    fun emptyInputProducesEmptyOutput() {
        val result =
            SyncMergePolicy.normalizeObjectiveProgress(
                canonicalMissionId = "mission-canonical",
                validObjectiveIds = emptySet(),
                downloadedProgress = emptyList()
            )

        assertTrue(result.isEmpty())
    }
}
