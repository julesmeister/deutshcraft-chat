# Room Database Contract

## Source of Truth

Room is the operational source of truth for persistent learner data.

## Protected Components

- DeutschCraftDatabase
- DatabaseMigrations
- SyncDatabaseMigration
- MissionSyncDatabaseMigration
- Room entities
- Room DAOs
- Exported schemas

## Invariants

1. Existing learner data must survive supported database upgrades.
2. Existing migration history must remain intact.
3. New schema versions require a valid migration path.
4. Existing schema exports must not be deleted.
5. Database writes involving related entities should be transactional.
6. Network calls must not execute inside Room transactions.

## Required Verification

Before accepting a database change:

- Inspect the current database version.
- Inspect migration registration.
- Inspect the affected entity and DAO.
- Check exported schemas.
- Run relevant migration tests.
- Verify representative existing data is preserved.

A successful compilation alone does not prove migration safety.

## Prohibited Changes

- Silent destructive migration fallback
- Deleting historical migrations
- Dropping learner tables without an explicit data migration
- Recreating the database to avoid migration errors
