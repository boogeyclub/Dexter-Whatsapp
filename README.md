# Dexter-Whatsapp

A JavaFX desktop shell for managing multiple WhatsApp Web accounts. The current first development slice provides an account sidebar, saved account labels, per-account WebViews, and separate local WebKit profile directories so each account can retain its own browser data.

## Current state

- Add and name accounts from the sidebar.
- Account names and IDs are saved using Java Preferences.
- WebKit profile data is stored under `~/.dexter-whatsapp/profiles/<profile-id>`.
- Select an account to open WhatsApp Web and link it using the QR code.
- No backend service or WhatsApp credentials are used by Dexter.

This is an early wrapper around WhatsApp Web, not an official WhatsApp client. Embedded-browser compatibility and true profile isolation must be verified on the target platforms. In particular, confirm the JavaFX WebKit runtime's cookie and local-storage separation behavior before relying on simultaneous accounts. No build or tests have been run as requested.
