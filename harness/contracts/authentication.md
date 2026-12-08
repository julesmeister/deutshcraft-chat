# Authentication and Security Contract

## Authentication

DeutschCraft uses Amazon Cognito for authenticated cloud access.

Protected API requests use access tokens.

## Protected Components

- CognitoAuthRepository
- AuthRepository
- AuthInterceptor
- Authentication session handling
- Authentication diagnostics
- API Gateway integration

## Invariants

1. Never place AI provider secrets inside Android source.
2. Never log access tokens or refresh tokens.
3. Never log passwords or Authorization header values.
4. Never trust client-supplied user IDs for cloud ownership.
5. Backend identity must come from verified authentication context.
6. Session changes must not silently continue another user's sync.
7. Authentication failures must not delete locally saved work.
8. Release diagnostics must not expose sensitive authentication data.

## Verification

- Missing token
- Expired token
- Refresh failure
- Session change
- Unauthorized response
- Safe diagnostic output

## Important

JWT decoding is not equivalent to cryptographic token verification.

Authorization decisions must rely on trusted verification boundaries.
