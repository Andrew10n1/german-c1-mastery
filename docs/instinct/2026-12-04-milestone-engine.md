# Milestone engine (weeks to C1), 2026-12-04 (Instinct)

Status: data model and engine only, no UI, nothing persists weekly readings yet. UNVERIFIED on device.

MilestoneEngine.project(history, target) takes weekly readiness readings (use ReadinessProjection.gatedReadiness from the speaking-dose branch) and returns a status, pace in points per week, weeks to target and a range. Rules: fewer than 3 weekly readings gives TOO_LITTLE_DATA, a flat or falling trend gives NO_PROGRESS, never a date. Target default 75 is my config default, not a user number. Pace is a least-squares fit; the range compares it with the recent half. More than 52 weeks is labelled SLOW; estimates cap at 104 weeks.

Not done (visible UI, waits for the user's go, needs a render): the dashboard screen, weekly storage of readings, wording in du-form without orange or amber.
