# Android Defensive Research Index

Date: 2026-04-29

## Scope

This file records safe, defensive references related to Android background work,
system observers, inter-app IPC, and platform interaction risks. It intentionally
does not save exploit repositories, persistence toolkits, bypass chains, or code
intended to keep an app alive against user or OS intent.

The source request included high-risk topics such as abuse of accessibility
services, system component impersonation, SDK-based process revival, hidden API
or HAL callbacks, app virtualization/plugin containers, and PendingIntent abuse.
For those topics, this index keeps only official documentation, benign samples,
and defensive audit resources.

## Saved repository and source index

### Accessibility and system observer APIs

- Android platform samples - accessibility
  - URL: https://github.com/android/platform-samples/tree/main/samples/accessibility
  - Use: Official sample catalog for legitimate accessibility APIs.
  - Defensive notes: Accessibility services are powerful and should be limited
    to assistive functionality, explicit user consent, and policy-compliant
    disclosure.
- Android TV accessibility demo
  - URL: https://github.com/android/tv-samples/tree/main/AccessibilityDemo
  - Use: Official sample for building accessible UI behavior.
- Google Accessibility Test Framework for Android
  - URL: https://github.com/google/accessibility-test-framework-for-android
  - Use: Automated checks for accessibility quality in Android apps.

### Background work, JobScheduler, and WorkManager

- Android background tasks samples
  - URL: https://github.com/android/background-tasks-samples
  - Use: Official samples for compliant background execution patterns.
- WorkManager codelab sample
  - URL: https://github.com/google-developer-training/basic-android-kotlin-compose-training-workmanager
  - Use: Official WorkManager codelab repository.
- Android Architecture Components WorkManager sample
  - URL: https://github.com/android/architecture-components-samples/tree/main/WorkManagerSample
  - Use: Archived sample showing WorkManager usage.
  - Note: Archived in 2025; prefer current official docs and codelabs.
- Google archived JobScheduler sample
  - URL: https://github.com/googlearchive/android-JobScheduler
  - Use: Historical JobScheduler API sample.
  - Note: Deprecated; Google recommends WorkManager for most app background
    tasks.

### PendingIntent security and static analysis

- CodeQL query help - implicit PendingIntents
  - URL: https://codeql.github.com/codeql-query-help/java/java-android-implicit-pendingintents/
  - Use: Defensive detection of implicit PendingIntent vulnerabilities.
- GitHub Security Lab discussion on PendingIntent query modeling
  - URL: https://github.com/github/securitylab/issues/512
  - Use: Background on static-analysis tradeoffs and false positives.

### AOSP framework source for platform internals

- AOSP frameworks/base - UEventObserver.java
  - URL: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/master/core/java/android/os/UEventObserver.java
  - Use: Authoritative framework source for internal kernel uevent observer
    behavior.
  - Defensive notes: This is a hidden/internal platform API. Third-party apps
    should not rely on hidden APIs or native hooks to bypass Android background
    execution policy.
- AOSP frameworks/base - android_os_UEventObserver.cpp
  - URL: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/master/core/jni/android_os_UEventObserver.cpp
  - Use: JNI implementation reference for platform maintainers and auditors.

## Official documentation

- Accessibility service guide:
  https://developer.android.com/guide/topics/ui/accessibility/service
- AccessibilityService API reference:
  https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- Google Play AccessibilityService policy:
  https://support.google.com/googleplay/android-developer/answer/10964491
- Background execution limits:
  https://developer.android.com/about/versions/oreo/background
- Background task restrictions:
  https://developer.android.com/develop/background-work/background-tasks/bg-work-restrictions
- JobScheduler API reference:
  https://developer.android.com/reference/android/app/job/JobScheduler
- PendingIntent security guidance:
  https://developer.android.com/privacy-and-security/risks/pending-intent
- PendingIntent sender trust guidance:
  https://developer.android.com/privacy-and-security/risks/sender-of-pending-intents
- Google Play remediation guidance for implicit PendingIntent:
  https://support.google.com/faqs/answer/10437428

## Defensive audit checklist

- Confirm that any AccessibilityService exists for an assistive user benefit,
  has prominent disclosure where required, and does not request broad event or
  gesture capability without a documented need.
- Prefer WorkManager or documented foreground services for legitimate background
  work; avoid hidden APIs, undocumented component binding, or process-priority
  manipulation.
- Review manifest-declared services, receivers, providers, input methods,
  wallpaper services, and voice-assistant integrations for least privilege and
  accurate user-facing purpose.
- Audit SDKs for cross-app IPC behavior, exported components, content providers,
  local sockets, dynamic code loading, and unexpected service binding.
- Require explicit immutable PendingIntent usage by default. Mutable
  PendingIntents should be rare, explicitly justified, and use explicit target
  components.
- Treat virtualization, plugin loading, dynamic proxying, and runtime hooking as
  high-risk areas requiring security review, provenance checks, and policy
  review.
- Monitor for hidden API usage, JNI native threads, and hardware/event observer
  patterns that are not tied to a legitimate user-visible function.

## Excluded from this index

The following categories were not saved as repository links because they can
directly enable persistence, stealth, policy bypass, or privilege-escalation
workflows:

- App keepalive or "unkillable" demo repositories.
- Hidden API bypass repositories used to alter process priority or policy.
- Hooking, dynamic instrumentation, and ActivityThread interception frameworks
  when used for plugin containers or arbitrary remote logic execution.
- Virtualization/container repositories used to hide business logic from the
  Android app lifecycle.
- Exploit proof-of-concept repositories for PendingIntent privilege escalation,
  sync-account bypasses, or force-stop bypass chains.
- SDK mesh or cross-app revival implementations.

## Search log

Searches were limited to official Android documentation, AOSP source, Google or
Android GitHub samples, and defensive static-analysis resources. High-risk
exploit repository searches were intentionally not performed or saved.
