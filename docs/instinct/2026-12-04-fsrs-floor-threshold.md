# Short-session recall floor threshold 25 min (4 Dec 2026, Instinct)

SHSVL release spec v1 item 3 (model-only evidence): the short-session recall
floor applies under about 25 minutes (28 also tested safe), replacing the
earlier 20-minute candidate threshold. SHORT_SESSION_MINUTES = 25;
the floor itself (0.7) stays a config parameter. Boundary tests renamed
accordingly (25 = legacy order, 24 = short-session ordering).
