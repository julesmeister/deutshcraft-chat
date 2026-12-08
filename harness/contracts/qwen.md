# Qwen Integration Contract

## Protected Components

- QwenAiGateway
- QwenApi
- QwenChatCompletionRequest
- QwenChatCompletionResponse
- Mission generation gateways
- Besser evaluation gateways
- Adaptive-learning AI gateways

## Model Configuration

The Android model identifier is configured through BuildConfig.

A generated BuildConfig value proves only that Gradle emitted the
configured value.

It does not prove that the backend or provider accepts the model.

## Invariants

1. Preserve the expected request schema.
2. Preserve validated response parsing.
3. Never fabricate an assistant reply after an API failure.
4. Preserve the learner's locally saved message.
5. Never expose provider API keys in Android.
6. Handle HTTP errors explicitly.
7. Do not silently remove structured-output requirements.
8. Do not assume all Qwen models support identical parameters.

## Model Change Verification

When changing the model:

1. Identify every affected gateway.
2. Inspect request serialization.
3. Check supported provider parameters.
4. Run available request-contract tests.
5. Run response-parsing tests.
6. Inspect actual backend errors when available.
7. Perform a live smoke test where authorized.

## Important

HTTP 400 may indicate a rejected model, unsupported parameter,
invalid payload, or backend validation failure.

Do not guess the cause without response evidence.


## Verified Models (harness)

harness/contracts/qwen-verified-models.txt lists models observed working
end to end in the app.

QwenModelGuardTest fails when the configured QWEN_MODEL is not listed.

Add a model only after a live smoke test returns HTTP 200 and any
backend error body has been inspected.
