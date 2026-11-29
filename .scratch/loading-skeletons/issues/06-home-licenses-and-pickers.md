---
status: ready-for-agent
blocked_by: [4]
---

# 06: Home, Licenses and directory pickers

## What to build

Home (replacing its `isLoading` flag with a skeleton of its cards), the Licenses list and the directory pickers (Association, Club, Player drill-down) show skeletons instead of spinners and raise the no-connection snackbar where they load over the network, on both platforms, following the pattern of ticket 04. Licenses reads local data, so it gets a skeleton but no snackbar.

## Acceptance criteria

- [ ] Home, Licenses and the pickers show skeletons while loading, on both platforms
- [ ] Home and the pickers raise one snackbar on no-connection; other failures stay inline-only
- [ ] `no_connection_shown` is sent with `screen`
- [ ] ViewModel tests on both platforms cover the behaviour; previews cover each skeleton
