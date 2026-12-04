# FSRS per-learner fitting (4 Dec 2026)
Code: FsrsParams (FsrsScheduler), FsrsFitter, FsrsReviewHistory. Guard: under 2,000 reviews the defaults are kept; last 20% of predictions is holdout and must gain 0.002 log-loss; weights bounded to 4x default.
Data source today: `learning_observations` rows of PERSONAL_VOCAB_SELF_REVIEW (real 1..4 grade in rawEvidenceJson.selfRating, card id in promptId). The main SRS path stores a mapped score and is not used.
## Proposal, NOT built (needs the user's eyes: Room migration)
Append-only table `srs_review_log(cardId TEXT, reviewedAt INTEGER, grade INTEGER)`, written in the same transaction as the card-state update, index on (cardId, reviewedAt). Fitted params stored as one DataStore JSON blob per learner, refit when 500 new reviews exist.
## Not done
Persistence of fitted params, trigger, passing params into VocabularySrsRollout (FSRS rollout is 0% today). Proven only on synthetic data.
