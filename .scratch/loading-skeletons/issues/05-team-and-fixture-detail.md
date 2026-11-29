---
status: ready-for-agent
blocked_by: [4]
---

# 05: Team and Fixture detail

## What to build

The Team and Fixture screens show skeletons instead of spinners and raise the no-connection snackbar, on both platforms, following the pattern ticket 04 set (skeleton per screen and section, one snackbar per screen, inline state kept on an initial failure, content kept on a failed refresh, Retry reuses the inline retry, `no_connection_shown` with `screen`).

## Acceptance criteria

- [ ] Team and Fixture screens and their sections show skeletons while loading, on both platforms
- [ ] No-connection raises one snackbar; other failures stay inline-only
- [ ] `no_connection_shown` is sent with `screen`
- [ ] ViewModel tests on both platforms cover the behaviour; previews cover each skeleton
