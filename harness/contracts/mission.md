# Mission Integrity Contract

## Protected Components

- LocalFirstMissionRepository
- MissionDao
- ConversationMissionEntity
- MissionTemplateEntity
- MissionObjectiveEntity
- MissionObjectiveProgressEntity

## Mission Lifecycle

OFFERED
  -> ACTIVE
  -> COMPLETED

Missions may also transition to DISMISSED when permitted by the
existing domain rules.

## Invariants

1. ConversationMission identity must remain stable during branching.
2. Generated branches must preserve the root mission relationship.
3. Objective progress must reference its owning conversation mission.
4. Completed objective evidence must not be silently discarded.
5. Objective completion must preserve timestamps and message evidence.
6. Required objectives determine automatic mission completion.
7. Optional objectives must not incorrectly block completion.
8. Branch replacement must preserve completed work according to
   existing domain behavior.
9. Related Room updates should be transactional.
10. Successful local changes must request synchronization.

## Cloud Snapshot

A mission snapshot includes:

- Conversation mission
- Current mission template
- Objectives
- Objective progress

## Verification

Test:

- Mission offering
- Mission start
- Objective completion
- Branch replacement
- Completion detection
- Mission dismissal
- Snapshot serialization
- Snapshot restoration
- Canonical mission identity
