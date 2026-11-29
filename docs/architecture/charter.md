# Monorepo charter

Status: accepted. This charter governs repository structure and is the authoritative statement of
how Hiki IDE is developed.

## Repository strategy and development philosophy

Hiki IDE is developed, maintained and evolved through a single unified Git monorepository. The
entire Hiki ecosystem lives in one repository, which is the definitive source of truth for Hiki IDE
and every technology, subsystem, service, framework and development tool that belongs to it: the
Android application, Hiki API, Hiki Engine, Editor Engine, Extension Engine, SDK, Linux development
environment, native infrastructure, supporting technologies, documentation, tests and development
utilities are all components of the same product.

The purpose of this strategy is to eliminate unnecessary repository fragmentation and make the
development of Hiki a unified engineering effort. Instead of separate repositories for components
that must constantly communicate, evolve together and maintain compatibility, Hiki keeps its
complete source code and development history in one repository.

This must simplify collaboration, architectural development, code maintenance, dependency
coordination, testing, documentation and changes that span components. A developer must be able to
work on the Android application, modify the underlying engine, extend the public API, improve the
editor and update the Linux integration without coordinating independent repository versions or
managing fragmented development histories.

## Android product platform

Hiki IDE is a native Android application. Android is the only product platform.

- The application UI is Kotlin and Jetpack Compose. HTML, CSS, JavaScript and TypeScript do not
  implement the primary application interface, and a WebView is not a substitute for native UI.
- TypeScript and JavaScript remain valid for extension authoring, developer tooling, automation and
  language integrations. They do not justify a browser edition of Hiki IDE.
- Hiki services may use local IPC, HTTP or other transports internally. A transport is
  infrastructure, not a product platform.
- Minimum supported Android version is 15 (API 35). Android 16 (API 36) is the target and reference
  platform for the complete feature set.
- Native packaging must cover the intended ABI ecosystem, not only ARM64.

## Unified platform development

Hiki is an integrated software platform, not a collection of unrelated applications and libraries.

- All major components share compatible architectural contracts, consistent engineering standards
  and a coordinated development lifecycle.
- Changes to the API, Core, Editor Engine, Extension Engine, SDK or Android application are
  evaluated in the context of their interactions with the rest of the ecosystem.
- The repository must make coordinated cross-component changes practical to implement, test and
  review, and must keep a consistent understanding of the architecture.
- Unity does not require tight coupling. Components preserve their own responsibilities,
  interfaces, tests and internal boundaries. Selective builds and component-specific testing remain
  possible without compromising validation of the complete ecosystem.

## Specialized IDEs and independent distributions

The repository must support an open and extensible ecosystem.

- The primary Hiki IDE remains a general-purpose development environment.
- Developers may create extensions that add functionality and specialized distributions that
  substantially modify or extend the platform: different interfaces, workflows, tools, language
  integrations, engines, services and configurations.
- Extensions and specialized distributions are distinct. An extension adds or modifies
  functionality inside an existing installation. A specialized distribution establishes its own
  product identity and may make deeper architectural changes.
- Specialized implementations may live in this repository or in independent forks. This repository
  must never prevent independent Hiki-based projects.
- All development and distribution respects the Apache License 2.0, including attribution,
  licensing notices and third-party dependency obligations.

## Long-term maintenance and governance

- This repository remains the authoritative location for source code, architectural
  specifications, engineering documentation, technical decisions, tests and development standards.
- Contribution guidelines, review expectations, release management, compatibility policies and
  documentation practices are consistent across components.
- The layout accommodates long-term growth in modules, contributors, integrations and specialized
  distributions without making collaboration unnecessarily complicated.
- The monorepo does not impose a single implementation strategy on every component. It provides a
  common environment in which different technologies and independently designed subsystems
  cooperate as one platform.

## Fundamental principle

**One platform. One repository. One unified ecosystem.**
