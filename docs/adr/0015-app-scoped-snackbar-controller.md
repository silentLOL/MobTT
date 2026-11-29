# ADR-0015: One app-scoped controller shows every snackbar

**Status:** Accepted
**Date:** 2026-11-29
**Deciders:** Stefan Irndorfer

## Context
The app needs a short message that appears over the current screen, first for "No internet connection" with a Retry
action (the loading skeletons and no-connection snackbar feature). Any ViewModel can fail a load, on both platforms, and
the message has to sit above the bottom navigation, which only the shell owns. CLAUDE.md §11 sends one-off events from a
ViewModel through a `Channel` to its own screen, which then forwards them. For a snackbar that would mean every screen
collecting the event, owning a host, and resolving the text, and several screens or sections failing together would each
show their own.

## Decision
We will keep one app-scoped `SnackbarController` per platform: a Koin `single` in `:android:core:ui` and an `@Observable`
`SnackbarController.shared` on iOS. A ViewModel calls `show(message)` with one line; the shell renders the controller through
one host (`BatSnackbarHost` in the scaffold's snackbar slot on Android, `.batSnackbarHost()` over the tab view on iOS). The
controller queues messages in order, shows one at a time and drops a message equal to the one showing or to the last one
waiting. Messages are equal when they say the same thing; the action they run does not count. `BatSnackbar` itself is a
pure design-system component with no domain dependency.

## Options Considered

### Option A: App-scoped controller — chosen
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Low: a small queue and one host per platform |
| Cost             | A Koin `single` and a shared instance on iOS |
| Scalability      | Any future feature shows a snackbar with one call |
| Team familiarity | Same shape as the Favorites and result buses already in the app |

**Pros:** one call site, one host above the bottom bar, deduplication in one place, nothing to forward through screens.
**Cons:** a ViewModel reaches a shared object instead of its own event stream, which bends the CLAUDE.md §11 rule that
one-off events go to the screen.

### Option B: A one-off event per ViewModel, shown by each screen
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Med: every screen collects, resolves text and hosts |
| Cost             | A new event and a handler on every screen |
| Scalability      | Each new screen repeats the wiring |
| Team familiarity | High: the documented pattern |

**Pros:** keeps to the documented rule; no shared state.
**Cons:** no single host above the bottom bar, duplicates when sections of one screen fail together, repeated code on
both platforms.

## Trade-off Analysis
The snackbar belongs to the shell, not to a screen, and its main job (saying once that the connection is gone) needs
deduplication across everything on screen. Only a shared controller does that without each screen knowing about the
others. The cost, a shared object that ViewModels reach directly, is small because the controller holds no business
state, and iOS ViewModels take it as an initializer parameter that tests replace.

## Consequences
- Easier: a snackbar is one call from any ViewModel; deduplication and placement are fixed in one place.
- Harder: a ViewModel's snackbars are not part of its own state or events, so its tests assert them on the controller.
- Messages carry text by resource on Android, so a ViewModel never holds a Context.
- Revisit if a second kind of transient message (a toast with an undo, for example) needs a different place on screen or
  a priority over queue order.
