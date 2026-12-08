package com.julesmeister.deutschcraft.feature.sync

import com.julesmeister.deutschcraft.core.database.entity.SyncStatusEntity
import com.julesmeister.deutschcraft.feature.sync.domain.SyncMergePolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergePolicyTest {

    private fun apply(
        status: SyncStatusEntity? = SyncStatusEntity.SYNCED,
        localRemoteVersion: Long? = 100L,
        localUpdatedAt: Long? = 1_000L,
        serverUpdatedAt: Long = 200L,
        clientUpdatedAt: Long = 2_000L
    ): Boolean {
        return SyncMergePolicy.shouldApplyRemote(
            localSyncStatus = status,
            localRemoteVersion = localRemoteVersion,
            localUpdatedAt = localUpdatedAt,
            remoteServerUpdatedAt = serverUpdatedAt,
            remoteClientUpdatedAt = clientUpdatedAt
        )
    }

    @Test
    fun localOnlyRecordIsNeverOverwritten() {
        assertFalse(apply(status = SyncStatusEntity.LOCAL_ONLY))
    }

    @Test
    fun pendingUploadRecordIsNeverOverwritten() {
        assertFalse(apply(status = SyncStatusEntity.PENDING_UPLOAD))
    }

    @Test
    fun pendingDeleteRecordIsNeverOverwritten() {
        assertFalse(apply(status = SyncStatusEntity.PENDING_DELETE))
    }

    @Test
    fun missingLocalRecordAcceptsRemote() {
        assertTrue(
            apply(
                status = null,
                localRemoteVersion = null,
                localUpdatedAt = null
            )
        )
    }

    @Test
    fun syncedRecordAcceptsNewerRemote() {
        assertTrue(apply())
    }

    @Test
    fun alreadyAppliedServerVersionIsSkipped() {
        assertFalse(
            apply(localRemoteVersion = 200L, serverUpdatedAt = 200L)
        )
    }

    @Test
    fun olderServerVersionIsSkipped() {
        assertFalse(
            apply(localRemoteVersion = 300L, serverUpdatedAt = 200L)
        )
    }

    @Test
    fun localRecordNewerThanRemoteClientTimeIsSkipped() {
        assertFalse(
            apply(localUpdatedAt = 5_000L, clientUpdatedAt = 2_000L)
        )
    }

    @Test
    fun equalClientTimestampsStillAcceptNewerServerVersion() {
        assertTrue(
            apply(localUpdatedAt = 2_000L, clientUpdatedAt = 2_000L)
        )
    }

    @Test
    fun syncedStatusIsNotDirty() {
        assertFalse(SyncMergePolicy.isLocallyDirty(SyncStatusEntity.SYNCED))
        assertFalse(SyncMergePolicy.isLocallyDirty(null))
    }
}
