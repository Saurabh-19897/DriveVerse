# Notification System

Use Android local notifications subject to permission/OS scheduling. FCM is no-cost but best-effort; protected sending needs trusted credentials. Backend dispatch is unapproved. Do not use FCM topics as authorization. Keep payload minimal and sensitive location/message text off lock screen by default. Deduplicate event IDs; distinguish queued/sent/ack/read. Acknowledgement is not delivery/read proof. Never rely on notifications for SOS.
