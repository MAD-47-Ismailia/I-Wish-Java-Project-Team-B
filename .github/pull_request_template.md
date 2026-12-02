## What and why
Card: T-

## Before merging
- [ ] `build-and-smoke` and `windows-build` are green
- [ ] `team-review` is green (a teammate approved the latest commit)
- [ ] Code is in the right feature and layer, names follow `docs/CONVENTIONS.md` section 3
- [ ] SQL uses `PreparedStatement`, money uses `BigDecimal`, no network or database call on the JavaFX thread
- [ ] The secret gift chat never reaches the wish-list owner

Merge with "Rebase and merge" or a merge commit. Don't squash.
