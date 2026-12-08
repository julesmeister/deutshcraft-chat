# DeutschCraft Agent Engineering Instructions

## Purpose

DeutschCraft is an offline-first Android application built with Kotlin,
Jetpack Compose, Room, Hilt, WorkManager, and authenticated AWS services.

This file defines the operating rules for AI coding agents working in
this repository.

The goal is reliable, evidence-driven engineering.

## Core Workflow

Every implementation must follow:

1. Diagnose
2. Plan
3. Implement
4. Verify
5. Report

Do not skip diagnosis.

## Before Editing

- Inspect the relevant existing files.
- Identify affected repositories, DAOs, entities, and use cases.
- Check existing tests.
- Inspect related architecture contracts under harness/contracts.
- Check Git status.
- Preserve unrelated user changes.
- Prefer the smallest correct implementation.

Never rewrite unrelated components to solve a localized problem.

## Source Code Rules

- Preserve existing package organization.
- Follow established Kotlin conventions.
- Keep domain logic outside Compose UI components.
- Preserve existing public contracts unless a change is required.
- Avoid introducing duplicate repositories or competing sources of truth.
- Prefer existing dependency-injection patterns.
- Do not introduce dependencies without explaining their necessity.

## Offline-First Rules

Room is the local source of truth.

Local mutations must not depend on successful network requests.

Network synchronization must happen after successful local persistence.

Never perform network requests inside Room transactions.

## Database Rules

Read harness/contracts/room.md before changing:

- Room entities
- DAOs
- Database version
- Migrations
- Database initialization

Never introduce destructive migration fallback without explicit approval.

Never delete historical migration definitions.

## Cloud Synchronization Rules

Read harness/contracts/sync.md before changing synchronization.

Preserve:

- Dirty-state tracking
- Upload acknowledgement
- Incremental cursors
- Tombstones
- Local conflict protection
- Mission snapshot integrity

## Mission Rules

Read harness/contracts/mission.md before modifying mission logic.

Preserve mission identity and objective progress relationships.

## Authentication Rules

Read harness/contracts/authentication.md before changing authentication.

Never log:

- Access tokens
- Refresh tokens
- Passwords
- API keys
- Authorization header values
- Sensitive personal claims

## Qwen Rules

Read harness/contracts/qwen.md before changing AI requests.

A successful Android build does not prove model compatibility.

Model changes require request-contract validation.

## Verification

Use:

powershell.exe -NoProfile -ExecutionPolicy Bypass -File harness/verification/verify.ps1

The verification runner performs repository checks and JVM unit tests.

Additional instrumentation and live backend checks must be reported separately.

## Completion Reporting

Every completed task must report:

### Inspected
Files and systems actually inspected.

### Modified
Exact files changed.

### Verification
Commands actually executed and their outcomes.

### Remaining Risks
Anything not verified.

### Result
PASS, FAIL, or PARTIAL.

Never claim a build or test passed without execution evidence.

Never claim live AWS behavior was verified using only local static checks.

## Safety

- Do not commit secrets.
- Do not modify unrelated files.
- Do not silently delete user data.
- Do not force-push.
- Do not automatically deploy AWS infrastructure.
- Do not automatically change production credentials.
- Do not remove tests to make a build pass.
- Do not report generated code as tested code.
