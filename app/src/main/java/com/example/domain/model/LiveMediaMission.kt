package com.example.domain.model

/** Source-level listening task. No stored transcript or answer key is bound to a rolling episode. */
fun asLiveMediaMission(mission: AuthenticListeningMission): MediaImmersionMission = MediaImmersionMission(
    id = "live_${mission.id}", title = mission.title, sourceName = mission.sourceName,
    sourceType = mission.sourceType, podcastFeedId = mission.podcastFeedId,
    externalUrl = mission.externalUrl, contextTrack = mission.contextTrack,
    mappedPillar = mission.mappedPillar, difficulty = mission.difficulty,
    goetheExamPartTag = "", listeningMissionDe = mission.listeningMissionDe,
    keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "Aktuelle Folge beim Anbieter",
    checkQuestionDe = "", checkOptions = emptyList(), correctOptionIndex = 0,
    checkExplanationDe = "", activeReactionPromptDe = mission.speakingReactionPromptDe,
    sampleSovereignReactionDe = "",
    segmentStartSec = mission.segmentStartSec, segmentEndSec = mission.segmentEndSec
)
