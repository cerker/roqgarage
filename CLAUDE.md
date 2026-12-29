# RoqGarage

See [README.md](README.md) for what the plugin does and how to build and test it.

## Tickets

Planned and finished work is tracked in `tickets/`, one Markdown file per ticket, named `<number>-<short-title>.md`.

- Copy the format of an existing ticket. `status` is `open`, `in progress`, `done` or `dropped`.
- Only work worth remembering gets a ticket, not every small fix.
- Change a ticket in the same commit as the code, and mention it in the commit message, for example `T-003`.
- Record decisions and findings under **Notes**.
- Finished tickets stay in place, so that numbers stay valid. New tickets get the next free number.
- There is no overview file. `grep -r "^status:" tickets` shows the state of all tickets.
- The repository is meant to become public: no private information in tickets.
