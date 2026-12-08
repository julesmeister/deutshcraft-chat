package com.julesmeister.deutschcraft.feature.sync.domain

import com.julesmeister.deutschcraft.core.database.entity.SyncStatusEntity
import com.julesmeister.deutschcraft.core.database.entity.mission.MissionObjectiveProgressEntity

/**
 * Pure merge rules for applying downloaded cloud changes to Room.
 * Contract: harness/contracts/sync.md
 */
object SyncMergePolicy {

    private val locallyDirtyStatuses =
        setOf(
            SyncStatusEntity.LOCAL_ONLY,
            SyncStatusEntity.PENDING_UPLOAD,
            SyncStatusEntity.PENDING_DELETE
        )

    fun isLocallyDirty(
        status: SyncStatusEntity?
    ): Boolean {
        return status != null &&
            status in locallyDirtyStatuses
    }

    /**
     * Decides whether a downloaded change may overwrite the local row.
     */
    fun shouldApplyRemote(
        localSyncStatus: SyncStatusEntity?,
        localRemoteVersion: Long?,
        localUpdatedAt: Long?,
        remoteServerUpdatedAt: Long,
        remoteClientUpdatedAt: Long
    ): Boolean {
        if (isLocallyDirty(localSyncStatus)) {
            return false
        }

        if (
            localRemoteVersion != null &&
            localRemoteVersion >= remoteServerUpdatedAt
        ) {
            return false
        }

        if (
            localUpdatedAt != null &&
            localUpdatedAt > remoteClientUpdatedAt
        ) {
            return false
        }

        return true
    }

    /**
     * Keeps only progress for known objectives and re-owns every row
     * to the canonical conversation mission ID.
     */
    fun normalizeObjectiveProgress(
        canonicalMissionId: String,
        validObjectiveIds: Set<String>,
        downloadedProgress: List<MissionObjectiveProgressEntity>
    ): List<MissionObjectiveProgressEntity> {
        return downloadedProgress
            .filter { progress ->
                progress.objectiveId in validObjectiveIds
            }
            .map { progress ->
                progress.copy(
                    conversationMissionId = canonicalMissionId
                )
            }
    }
}
