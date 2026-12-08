# Cloud Synchronization Contract

## Architecture

Room
  -> SyncScheduler
  -> WorkManager
  -> SyncRepository
  -> API Gateway
  -> Lambda
  -> DynamoDB

## Protected Components

- SyncRepositoryImpl
- SyncScheduler
- DeutschCraftSyncWorker
- SyncPreferences
- Sync API models
- Conversation and message DAOs
- Mission DAO

## Invariants

1. Local changes are persisted before synchronization.
2. Locally dirty records are protected from remote overwrite.
3. Upload acknowledgement must not mark newer local changes as synced.
4. Uploads must respect the configured maximum batch size.
5. Incremental download cursors must not skip unapplied changes.
6. Tombstones must preserve deletion intent.
7. Authentication determines cloud data ownership.
8. Mission snapshots must preserve template, objectives, and progress.
9. Failed synchronization must not destroy local data.

## Dirty States

- LOCAL_ONLY
- PENDING_UPLOAD
- SYNCED
- PENDING_DELETE

## Mission Identity

The enclosing mission ID must match the canonical ID used for its
objective progress during synchronization.

## Verification Scenarios

- Initial upload
- Incremental download
- Empty incremental response
- Partial batch failure
- Concurrent local update
- Remote tombstone
- Mission snapshot reconstruction
- Repeated synchronization
- Authentication/session change

## Important

Static verification cannot prove that a remote API or DynamoDB
deployment is functioning correctly.

Live integration testing is required for that claim.
