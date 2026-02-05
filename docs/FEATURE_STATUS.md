# Alpha Chat feature status

This document clarifies what was and was not delivered in the recent rebrand-focused work.

## Implemented

- Rebrand to **Alpha Chat** in Android app display strings.
- Existing OpenPGP-based E2EE capabilities from Delta Chat core remain available.
- Android compatibility remains API 21+ (Android 5.0 and newer), as configured in Gradle.

## Not implemented

- Full WhatsApp feature parity.
- WhatsApp-style Communities backend model and end-to-end product behavior.
- Proprietary ecosystem features that depend on non-open WhatsApp infrastructure.

## Why not

Delivering complete parity requires a dedicated long-term product and protocol effort across backend services, clients, moderation tools, migration strategy, legal/privacy requirements, and quality/security validation. It is outside the scope of a small patch set.
