# UI/UX Guidelines

## Visual direction
Create an original, calm automotive-inspired design: warm light surfaces, deep navy/charcoal dark surfaces, teal primary actions, amber caution and red for danger. Check WCAG 2.2 AA contrast and never use color alone. Follow system theme with override.

## Tokens and components
Use platform sans-serif, scalable type (16sp body baseline), 4dp spacing rhythm, and at least 48dp touch targets. Material 3 uses original DriveVerse tokens; label unfamiliar icons; use verb-first buttons and confirm destructive actions.

## Accessibility and driver safety
Support TalkBack, keyboard/switch access, large text, reduced motion and contrast. Avoid dense dashboards, typing, animation and interruptions while driving. Complex edits are for parked use. SOS is distinct but protected from accidental activation.

## States and motion
Every view defines loading, empty, offline, stale, permission-denied, quota and recoverable-error states. Show location age; never label stale data live. Explain consent before OS prompts. Confirm writes only after local persistence or remote acknowledgement; queued changes say pending. Respect reduced motion.
