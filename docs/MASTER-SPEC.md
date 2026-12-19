# Ä German C1 Mastery — Master Specification (requirements baseline)

> **Reading this baseline (19 Dec 2026, Instinct):** Current explicit owner decisions and [repository scope](../AGENTS.md) supersede conflicting older navigation, branding, workflow and feature directions below. Use the applicable product requirements without reviving dormant or excluded features.

> **Current product correction (30 Nov 2026):** this document is a long-lived requirements baseline containing historical and superseded decisions. The current primary navigation is **Heute · Entdecken · Studio · Bibliothek**. The five-destination shell in older sections (Heute · Entdecken · Üben · Coach · Profil) is historical and does not describe the live shell. Studio is the practice surface; reading, listening, speaking and writing are experiences launched from it. Coach/Profile/progress/settings are contextual surfaces. Current consolidated truth, screen responsibilities, immersive navigation rules, source verification and open QA are in [CURRENT-STATE-2026-11-30.md](CURRENT-STATE-2026-11-30.md). Do not silently use older navigation or historical build/test figures as current. This note does not claim the redesign is complete or device-verified.



> **Last status (27 Nov 2026):** this file is the requirements baseline and is not edited per
> commit. Implementation status against it is tracked in
> [qa/master-spec-traceability.md](qa/master-spec-traceability.md) (reconciled 26 Nov, updated
> 27 Nov) and summarised in [README.md](README.md) → Current state; the §47.7 Coach-hub and
> photography batch is committed on `main`, as is the premium visual/UX mission (`a60263c`,
> `3f8ba4b`, `291f323`).

Source: owner, WhatsApp, 23 November 2026 ("Then compare against this requirements ... Update documentation in the repo ... This the new standard").

**Revision — 24 November 2026 (§47, owner instruction, added by Instinct):** full UX & visual redesign. It sets the definitive navigation to HEUTE · ENTDECKEN · ÜBEN · COACH · PROFIL and supersedes earlier navigation requirements. **Owner decision — 25 November 2026:** the product is dark-only; §47.13's light-mode requirement is descoped. The 25 Nov decision supersedes the 24 Nov light-mode wording; the four dark accent themes remain.
Status: REQUIREMENTS BASELINE. Where this document conflicts with older requirements
(including the earlier fixed-lime design rules), this document wins, except where a later
dated owner decision in this header explicitly supersedes it.
This file describes the DESIRED state. It is not evidence that anything is implemented.
Implementation and verification status lives in `master-spec-traceability.md`.
Revisions by Instinct, 23 Nov 2026 (owner instruction: changes are dated and labeled "Instinct" because several tools work on this repo concurrently): dark-only per owner decision; light-mode requirements descoped; §41 replaced per owner decision: no entry wizard/questionnaire; progressive personalization with the retained s0-diagnose diagnostic engine. The 24 Nov revision temporarily reinstated light mode; the 25 Nov owner decision descoped it again.
The earlier 30-item FUNino pilot list stays as historical pilot scope, a subset of this standard.

---

THE COMPLETE MASTER SPECIFICATION

Product Vision · Learning System · UX · Visual Design · Themes · Content · AI · Android Architecture · Engineering · Roadmap

Product: Ä German C1 Mastery
Tagline: UNDERSTAND MORE. EXPRESS BETTER.
Platform: Native Android
Primary stack: Kotlin · Jetpack Compose · Material 3 · MVVM · Clean Architecture principles

---

00. EXECUTIVE PRODUCT DEFINITION

Ä is a premium, adaptive German-learning application designed to transform intermediate and advanced German learners into confident, spontaneous, natural, precise, and independent German speakers.

Ä combines:

- Authentic German content
- Narrative learning
- Visual micro-lessons
- Real German podcasts, articles, and videos
- Contextual vocabulary
- Grammar learning
- Listening comprehension
- Speaking practice
- Writing practice
- Discussion and argumentation
- Intelligent correction
- Spaced repetition
- Adaptive learning
- Personalized learning pathways
- Evidence-based progress

Ä is not a collection of disconnected exercises.

It is a connected learning system in which every activity contributes to the learner's development.

The central objective

Move the learner from:

«"I understand German, but I struggle to express myself naturally."»

To:

«"I can understand, think, respond, argue, explain, and communicate naturally in German without constantly translating."»

Product positioning

Ä should feel like a combination of:

- A premium German digital magazine
- An intelligent language coach
- A curated media platform
- A sophisticated visual learning system
- A personalized language-training environment
- An editorial experience
- A modern technology product

The user should open the application because they genuinely want to discover something interesting and improve their German, not because they need to complete meaningless tasks.

---

01. PRODUCT PHILOSOPHY

Every product decision must follow these principles.

1.1 Authenticity over artificial exercises

Prioritize real German.

Examples:

- Real podcasts
- Real articles
- Real interviews
- Real videos
- Real conversations
- Authentic situations
- Naturally occurring expressions

Artificial exercises are still necessary, but they should reinforce skills discovered through meaningful context.

1.2 Active learning over passive consumption

The learner should not only read or listen.

They should:

- Recall
- Explain
- Summarize
- Speak
- Write
- Reformulate
- Argue
- Apply
- Reuse
- Retrieve

1.3 Naturalness over grammatical perfection alone

A sentence can be grammatically correct but sound unnatural.

Ä must help distinguish:

- Correct
- Understandable
- Natural
- Precise
- Idiomatic
- Appropriate to the situation
- Professional
- Conversational

1.4 Context over memorization

Expressions should be learned through:

- Situations
- Stories
- Conversations
- Articles
- Podcasts
- Arguments
- Examples
- Repeated contextual use

1.5 Visual understanding

When a concept is difficult to explain verbally, use visual learning.

Examples:

- Grammar diagrams
- Sentence transformations
- Comparisons
- Infographics
- Illustrated situations
- Vocabulary maps
- Timelines
- Concept relationships

1.6 Personalization

Learning should adapt to:

- Weaknesses
- Interests
- Performance
- Retention
- Confidence
- Available time
- Preferred formats
- Goals

1.7 Evidence-based progress

Progress must reflect actual learning evidence.

Do not reward the user simply for opening the app.

1.8 Quality over quantity

A single excellent learning activity is better than five repetitive, poorly designed exercises.

---

02. TARGET LEARNER

Ä primarily targets B2–C1 learners, with progression toward advanced proficiency.

The learner typically:

- Understands German grammar but cannot always apply it spontaneously.
- Reads German relatively comfortably.
- Understands many conversations but struggles with natural speed.
- Knows words but frequently cannot retrieve them.
- Uses basic vocabulary repeatedly.
- Translates from their native language while speaking.
- Struggles with collocations.
- Makes recurring grammatical errors.
- Has difficulty using complex sentence structures naturally.
- Struggles with nuanced expressions.
- Wants to understand native speakers more easily.
- Wants to speak more spontaneously.
- Wants to sound natural rather than textbook-like.
- Wants to communicate professionally and socially.
- Wants to understand humor, tone, intention, and implicit meaning.

Ä must target the gap between passive knowledge and active competence.

---

03. LEARNING OUTCOME FRAMEWORK

The learner develops across multiple independent but connected dimensions.

3.1 Vocabulary

- Recognition
- Recall
- Contextual understanding
- Collocations
- Expression selection
- Active usage
- Retention
- Transfer

3.2 Grammar

- Understanding
- Recognition
- Accuracy
- Sentence construction
- Complexity
- Automaticity
- Transfer

3.3 Listening

- Word recognition
- Connected speech
- Natural speed
- Accent tolerance
- Main idea
- Detail
- Inference
- Tone
- Intent
- Argument

3.4 Speaking

- Fluency
- Spontaneity
- Comprehensibility
- Naturalness
- Precision
- Vocabulary
- Grammar
- Sentence complexity
- Argumentation
- Register
- Confidence

3.5 Reading

- Comprehension
- Speed
- Vocabulary
- Inference
- Argument
- Nuance
- Critical reading

3.6 Writing

- Accuracy
- Structure
- Cohesion
- Naturalness
- Precision
- Register
- Argumentation
- Concision

3.7 Pragmatic competence

- Formality
- Politeness
- Humor
- Irony
- Social appropriateness
- Implicit meaning
- Conversational interaction
- Cultural context

These dimensions should be tracked independently when sufficient evidence exists.

---

04. THE CORE LEARNING ENGINE

The entire product is built around the following learning loop:

```
DISCOVER
    ↓
UNDERSTAND
    ↓
NOTICE
    ↓
EXTRACT
    ↓
PRACTICE
    ↓
PRODUCE
    ↓
REFINE
    ↓
RETRIEVE
    ↓
REUSE
    ↓
TRANSFER
    ↓
ADAPT
```Discover

Encounter interesting German through authentic or contextual content.

Understand

Understand the meaning, context, situation, argument, intention, and structure.

Notice

Identify useful expressions, grammar patterns, collocations, tone, and linguistic features.

Extract

Save and contextualize valuable learning material.

Practice

Use guided exercises and targeted activities.

Produce

Speak or write independently.

Refine

Improve the original production.

Retrieve

Recall material without looking at the answer.

Reuse

Use the same language in different contexts.

Transfer

Apply learned skills to unfamiliar situations.

Adapt

The application changes future learning based on demonstrated performance.

Every feature must connect to this loop.

---

05. INFORMATION ARCHITECTURE

> CURRENT (3 Dec 2026, Instinct, lane I — audit reconciliation): the application has four
> primary destinations, per the owner order of 30 Nov 2026 ("one connected app", flat
> navigation, bottom nav visible inside menus) and the product correction at the top of
> this document. The five-destination shells below (Nov 23 and the 24 Nov §47.1 update)
> are historical and superseded; they are kept here as the decision trail, not as current
> requirements. This closes the open reconciliation item in
> docs/qa/master-spec-traceability.md.

The application has four primary destinations.

```
HEUTE
ENTDECKEN
STUDIO
BIBLIOTHEK
```

5.1 Heute

Personalized daily learning. Coach, Profil, Fortschritt and Roadmap open from here as
contextual sub-screens (Heute stays the lit dock parent under them).

5.2 Entdecken

Authentic content, library, independent exploration, and topic discovery.

5.3 Studio

The practice surface: speaking, listening, reading and writing experiences launch from it,
plus Üben drills and the exam stage.

5.4 Bibliothek

Saved words, saved content and the Lesesaal reading room.

Navigation requirements

- Four primary destinations only.
- Navigation must remain predictable.
- Avoid duplicate feature destinations.
- Features may be accessed contextually.
- Current navigation state must be obvious (every sub-screen lights its dock parent).
- Navigation must not interrupt active sessions unexpectedly.
- The active session must survive navigation and app interruption.

> Historical (Nov 23, superseded): five primary destinations HEUTE · ENTDECKEN · SPRECHEN ·
> FORTSCHRITT · PROFIL. Historical (24 Nov 2026, owner, §47.1, superseded): SPRECHEN and
> FORTSCHRITT replaced by ÜBEN and COACH — HEUTE · ENTDECKEN · ÜBEN · COACH · PROFIL.

---

06. HEUTE: THE DAILY LEARNING HOME

Heute is the personalized starting point.

The home screen must answer five questions immediately:

1. What should I do today?
2. What will I learn?
3. Why is it relevant to me?
4. How long will it take?
5. What is the next action?

6.1 Layout hierarchy

A. Header

Contains:

- Greeting
- Date
- Personalized context
- Optional small progress indicator

The header must not dominate the screen.

B. Featured learning session

The most important element.

Contains:

- Session title
- Topic
- Short description
- Learning objective
- Estimated duration
- Skill focus
- Activity format preview
- Start or Continue CTA

C. Adaptive focus

Show one or two current priorities.

Examples:

- Heute: natürlicher sprechen
- Fokus: Verben mit Präpositionen
- Hörverständnis: Umgangssprache
- Ziel: Argumente spontan formulieren

The focus must be derived from learner evidence.

D. Vocabulary review

A small, relevant preview of expressions due for review.

E. Progress insight

A concise meaningful observation.

Example:

«You used 8 expressions independently this week that previously required hints.»

F. Resume

If the learner has an interrupted session, resume must be prominent.

G. Quick speaking

A short, low-friction spontaneous speaking activity.

6.2 Recommendation order

1. Resume interrupted session.
2. Complete urgent high-value review.
3. Address critical weakness.
4. Continue an unfinished learning pathway.
5. Complete the recommended daily session.
6. Introduce new learning.
7. Offer optional exploration.

6.3 Home screen visual requirements

- One dominant featured area.
- One dominant CTA.
- Clear visual hierarchy.
- Restrained accent use.
- Limited number of visible sections.
- No crowded dashboard.
- No meaningless statistics.
- No multiple competing primary buttons.
- Sections should have distinct visual weight.
- Scroll should reveal secondary content progressively.

---

07. THE UNIFIED DAILY SESSION

7.1 Core concept

A daily session is a flexible, connected learning journey.

It can contain multiple activity types with different layouts, interactions, and objectives.

The daily plan is unified.

The activity formats are not.

7.2 Three primary session formats

FORMAT A: STORY SCENES

Narrative-based learning.

The learner enters an illustrated or contextualized situation and interacts with the language.

Possible contexts:

- Workplace
- University
- Social situations
- Travel
- Daily life
- Negotiation
- Conflict
- Problem-solving
- Cultural misunderstandings

Each story may contain:

- Scene
- Characters
- Dialogue
- Context
- Expressions
- Vocabulary
- Decisions
- Reactions
- Consequences
- Comprehension
- Production

The story should feel like an actual situation, not a repetitive quiz disguised as a narrative.

FORMAT B: INFOGRAPHIC LESSONS

Approximately five-minute visual lessons.

The format:

- Swipeable
- Visual-first
- Editorial
- Concise
- Interactive

Examples:

- Grammar
- Collocations
- Idioms
- Expressions
- Sentence structure
- Word order
- Nuanced vocabulary
- Common mistakes
- Register
- Professional German

The style should resemble high-quality visual editorial learning, inspired by Imprint-style card experiences.

Each idea should be represented visually whenever useful.

FORMAT C: REAL-MEDIA SESSIONS

Authentic German-language content.

Examples:

- Podcasts
- Articles
- Videos
- Interviews
- News
- Documentaries
- YouTube
- Discussions

The session integrates the original content with:

- Transcript
- Vocabulary
- Expression analysis
- Listening support
- Reading
- Comprehension
- Inference
- Speaking
- Discussion
- Retrieval

Examples of source categories:

- Deutschlandfunk
- ZEIT
- SWR Wissen
- Quarks
- Easy German
- ARTE
- Terra X
- Tagesschau
- fluter
- Rasenfunk
- Moove
- auto motor und sport

These are potential sources, not automatically verified content.

7.3 Session combinations

The system can combine any formats.

Example:

Sequence| Activity| Format| Purpose
1| Einstieg| Story Scene| Context and exposure
2| Sprachfokus| Infographic Lesson| Grammar or expressions
3| Vertiefung| Real-media| Authentic listening
4| Anwendung| Speaking| Active production
5| Festigung| Retrieval| Retention

Another session could be:

- Infographic
- Real-media article
- Vocabulary
- Discussion

Another:

- Story
- Speaking
- Writing

The system must not force all activities into every session.

7.4 Session duration

Flexible duration:

- 10 minutes
- 15 minutes
- 25 minutes
- 35 minutes
- 45 minutes
- Custom/flexible

The system must intelligently adjust the content and activity depth.

7.5 Example 35-minute session

- Story scene: 8 minutes
- Infographic: 5 minutes
- Real-media listening: 12 minutes
- Speaking: 7 minutes
- Retrieval: 3 minutes

The total is illustrative.

The session engine should adapt the plan according to:

- Time available
- Learning objective
- Skill weakness
- Content quality
- User preference
- Performance
- Session history

7.6 Session interaction

The player must support:

- Back
- Continue
- Pause
- Resume
- Skip
- Hint
- Exit
- Progress
- Current activity
- Activity completion
- Estimated remaining time

The player must persist state immediately.

7.7 Session completion

At the end, provide:

- What was learned
- Expressions encountered
- Expressions successfully used
- Skill practiced
- Performance
- Important correction
- Suggested next step

The completion screen must not be a meaningless score screen.

---

## 7.8–7.14 The connected daily session (owner instruction, 24 Nov 2026; added by Instinct)

The daily session is the **core learning experience of the app**, not a playlist of unrelated
exercises. It must feel like a personalized German immersion session where one topic, one
authentic anchor and one learning objective connect every activity. The learner finishes having
understood something interesting, acquired useful German and used it themselves. This refines
7.1–7.7 above; where a detail conflicts, this subsection wins.

### 7.8 The seven-phase learning loop

ONE TOPIC · MULTIPLE SKILLS · ONE CONNECTED EXPERIENCE. Every session is assembled around one
topic and one authentic content anchor, then runs these phases:

1. **ENTDECKEN / Discover** — visual introduction, one provocative question, 2–3 sentences of
   context, one prediction prompt. Max 3 min. No lecture, no vocab list, no AI article, no filler.
2. **INPUT / Lesen–Verstehen** — one authentic article, excerpt, podcast segment or interview.
   Uninterrupted reading first; tap-to-explain, save expression, optional translation/audio.
   Immersive reader mode (distraction-free typography) is available on any article; the word
   sheet offers whole-sentence translation and TTS pronunciation alongside the word sense; in
   the transcript player, auto-follow scrolls the transcript to the playback position (toggleable).
   A short comprehension task answered from the text, not general knowledge. Do not mine vocab
   every 10 seconds.
3. **SPRACHGEFÜHL / Language** — 3–5 high-value expressions from the anchor (collocations,
   verb+preposition, idiomatic, modal particles, register) plus 2–3 previously learned ones.
   For each: understand → recognize → retrieve (hidden) → produce in a personal sentence.
4. **HÖREN / Listen** — real spoken German related to the same topic, not the article read aloud.
   First listen global meaning, second listen focus (argument/attitude/implication), transcript
   only after an attempt. Adaptive: stronger → more speed/less support; weaker → shorter chunks.
5. **PRODUZIEREN / Produce** — learner generates language independently: spontaneous response,
   opinion, roleplay, retelling, discussion or transfer. Prompt requires using today's language
   and a personal example. No full model answer before the attempt. AI follow-up is based on the
   learner's actual answer, not a fixed script.
6. **VERBESSERN / Refine** — AI identifies the 2–3 most valuable improvements, distinguishing
   incorrect / understandable-but-unnatural / correct-but-imprecise / stylistically weak / already
   natural. Learner must reformulate using one improvement. Correction without reuse is passive.
7. **RETAIN / Retrieve** — a few meaningful retrieval questions from today's expressions, recent
   mistakes, forgotten vocab and grammar patterns. Reveal answer only after an attempt. Not 20
   flashcards.

Not every day needs seven equally sized sections; this is a framework, not a rigid checklist.
Emphasis shifts by profile (7.10) while the structure stays familiar.

### 7.9 Duration variants and activity composition

15 / 25 / 35 / 45–60 min selectable. Default 35 min with phase budgets: Discover 3, Read 8,
Language 6, Listen 6, Produce 8, Refine 4. The 15-min session is its own complete loop
(Input → Learn → Produce → Feedback → Retrieve), not a truncated 35-min session.

**Activity composition (added 26 Nov 2026, `JourneyComposer.kt`).** The journey is composed
around ONE anchor/topic: each phase of the Discover→Input→Language→Listen→Produce→Refine→Retain
loop receives the concrete activities that can actually be played. Contracts:

1. **Content dependencies** — a phase is composed only when at least one prerequisite phase
   has selected activities: Language extraction and Produce presuppose Input, Refine
   presupposes the produced output it reforms, Retain presupposes the extracted language it
   retrieves. A phase whose prerequisites have no selected activity is left empty — an honest
   gap, not filler.
2. **Duration is calculated, not claimed** — the session length is the sum of the effective
   minutes of the activities that survived composition, never the requested duration. Depth
   adapts: 15/25-min sessions pick COMPACT variants, 35-min STANDARD, 45/60-min DEEP (variants
   exist only where the content declares them).
3. **Honest underfill** — when playable material does not cover the requested duration, the
   journey reports a shorter actual duration (`underfilled` + `shortfallMinutes`) instead of
   pretending a 35-minute session contains 35 minutes of learning.

The strict dependency map governs anchor-first journeys; the optimizer's mixed queue uses a
relaxed map (`OPTIMIZER_DEPENDENCIES`) because its SRS bursts, writing prompts and adaptive
probe bursts are self-contained (they carry their own material or draw on stored evidence),
while its refine stage presupposes any comprehension phase. Covered by
`JourneyComposerTest` (12 tests: phase coverage, dependencies, durations, underfill, short
sessions, 60-minute sessions, interruption/resume).

### 7.10 Session profiles

READING-FOCUSED, LISTENING-FOCUSED, SPEAKING-FOCUSED, WRITING-FOCUSED, SPRACHGEFÜHL, and
REAL-LIFE IMMERSION. Profiles reallocate phase time (e.g. Listening-focused gives Listen 12,
Read 5, Produce 7; Speaking-focused gives Produce 14, Read 5). Profiles are selected and blended
by the adaptive engine, not fixed weekdays.

### 7.11 Planner inputs and weights

Before the session starts, a Daily Session Planner selects: topic, authentic source, primary and
secondary skill, activity sequence, difficulty and review items from learner skill profile,
recent performance, current weaknesses, due vocabulary, recent mistakes, preferred topics,
previously consumed content, available authentic material, selected duration and weekly emphasis.
Initial design weights: weaknesses 30%, recent performance/recurring mistakes 25%, spaced
repetition due 20%, weekly skill focus 15%, interests/topic diversity 10%. Tune from observed
outcomes. **Do not overcorrect**: a single poor listening result must not produce seven listening
sessions; distinguish recurring weakness, hard source, unfamiliar topic, temporary dip and speech
type, and respond proportionally.

### 7.12 Weekly rhythm versus adaptation

Default light preference: MO Sprachgefühl, DI Hören, MI Sprechen, DO Beruf & Studium,
FR Schreiben & Präzision, SA Immersion, SO Review & Adapt. The weekly rhythm prevents monotony;
**adaptive need always overrides** it — if listening is weak, train listening before Tuesday.

### 7.13 Authenticity and connectedness

One authentic source anchors the session. Content selection uses topic, interests, difficulty,
length, previous exposure, weaknesses, availability and duration. Reading/listening come from real
publishers (or honestly labelled original material) and relate to the same topic. No fabricated
sources or transcripts; when a provider exposes no transcript, say so rather than invent one.

**Provenance for listening (26 Nov 2026).** `ContentTrustGate` verifies each mission before it
may enter the daily lesson composer: audio provenance is a direct URL on an approved publisher
host **or** a registered live-verified RSS feed (`PodcastRssClient.feedForId`) — bundled missions
stream the current episode from the feed, so no perishable hard-coded episode URL is fabricated.
A mission must also carry `authenticityVerified`, a named source, a real transcript and a valid
segment; the gate fails closed on all of these.

### 7.14 Anti-patterns (explicitly forbidden)

Seven unrelated mini-games; vocab lists detached from context; AI-generated texts every day;
15 comprehension questions after a reading; listening to the same text already read; random
grammar exercises; repetitive prompts; model answers shown before an attempt; correcting every
sentence; repeating mastered vocab to fill time; forcing every skill equally daily; a rigid
non-adaptive sequence; fake C1 scores and meaningless progress metrics.

---

## 7.15–7.20 AI Coach Debrief (owner instruction, 24 Nov 2026; added by Instinct)

The daily session must not end with a score screen. It closes with a **dedicated AI Coach
Debrief screen** after every completed session. The learner leaves with (1) a clear understanding
of how they performed, (2) one or two specific things to improve, and (3) a transparent plan of
exactly how the app will respond next. The coach's power move is: *"I understand where you're
improving, where you're struggling, and what we're going to do about it next."*

### 7.15 Flow
LEARN (complete session) → ASSESS (analyze evidence) → COACH DEBRIEF (strengths/weaknesses)
→ ADAPT (what changes) → NEXT SESSION PLAN (what comes next and why).

### 7.16 Evidence-based, never generic
The coach evaluates from the learner's actual session evidence — never "Great job, keep going."
It assesses only skills with evidence that day: speaking (fluency, naturalness, precision, vocab,
grammar, spontaneity), listening (main idea, details, inference, intention, connected speech),
vocabulary (recognition, recall, contextual use, collocations), grammar (accuracy, automaticity,
recurring errors), writing (clarity, coherence, register, precision), Sprachgefühl (idioms,
collocations, particles). If the learner did not speak, no speaking assessment is invented.

### 7.17 Six feedback elements (concise)
Strength (with evidence) · Weakness · Pattern (recurring vs new) · Correction (1–2 examples) ·
Retention (what to revisit) · Action (what the coach changes next).

### 7.18 "Mein Plan für dich" — visible adaptation
The coach explicitly explains its decision: more spontaneous reactions, re-train 3 expressions,
deepen Listening with shorter/faster audio, stop re-drilling a mastered structure. The learner
sees what was noticed, why, what will change, and what is different tomorrow. The coach must not
silently change the curriculum.

### 7.19 Learner can respond
"Passt dieser Plan für dich?" with Ja / Anpassen / Feedback zum Feedback geben. "Anpassen" lets
the learner request more speaking, less grammar, harder/easier content, professional vs everyday
German, different topics, shorter sessions, or no repetition of a skill — the coach recalculates
the next session **without losing actual learning data**. Disagreement distinguishes temporary
retrieval failure from a genuine knowledge gap and can revise the assessment.

**Implemented (25 Nov 2026).** Every answer is persisted (DataStore `coach_feedback_requests_v1`,
last debrief in `coach_last_debrief_v1`, both restored at app start) and applied by
`CoachFeedbackPolicy`: "mehr Sprechen"/"mehr Schreiben" raise those beats, "weniger Grammatik"
lowers grammar, "kürzere Sessions" shrinks the planned session length, "leichteres Hören" and
"schwerere Inhalte" set the difficulty, "anderes Thema" rotates the topic. The debrief screen
shows the resulting next-session change ("Nächste Session: …") from
`coachAdjustmentSummaryDe`. Requests older than 14 days stop steering the plan. Engine-level
proof: `CoachFeedbackPlanImpactTest`.

### 7.20 Data after the session + daily vs weekly
Evidence updates vocabulary memory, skill profile, weakness patterns and the learning plan;
accumulate across sessions — one bad answer must not dramatically shift an estimate. Daily
debrief = today's strengths/mistakes/vocab/plan; weekly review = trends, persistent weaknesses,
retention, next-week strategy. Both are core, not hidden analytics pages.

---

08. SESSION PLAYER: VISUAL AND INTERACTION REQUIREMENTS

8.1 Shared player shell

The shell should contain only elements necessary for session continuity.

Top area

- Session progress
- Current position
- Pause or exit controls
- Minimal context

Main content

The main content region is owned by the current activity renderer.

It must support radically different activity layouts.

Bottom interaction region

Contains activity-specific actions.

Examples:

- Continue
- Submit
- Speak
- Reveal
- Replay
- Skip
- Next card

Do not force every activity to use identical buttons.

8.2 Progress indicator

Progress may be displayed as:

- Segmented progress
- Activity progress
- Step count
- Subtle progress line

The progress indicator must reflect the actual session state.

It must not imply completion of activities that have not been completed.

8.3 Transitions

Activity transitions should be:

- Smooth
- Subtle
- Fast
- Predictable

Avoid excessive animation.

Animations must not interfere with accessibility or reduce responsiveness.

8.4 Activity-specific layout ownership

The session shell must not dictate:

- Card shape
- Content hierarchy
- Interaction model
- Typography scale
- Media controls
- Lesson navigation

These are owned by each activity.

---

09. STORY SCENE ENGINE

Story scenes provide contextual language exposure.

9.1 Visual composition

A scene should contain:

- Illustration or visual environment
- Context
- Characters
- Dialogue
- Situation
- Progression

9.2 Interaction

Possible interactions:

- Read dialogue
- Listen
- Respond
- Select an approach
- Explain a choice
- Continue conversation
- Complete a task
- React to unexpected events

9.3 Learning content

Extract:

- Vocabulary
- Collocations
- Idioms
- Grammar
- Sentence patterns
- Pragmatic expressions
- Cultural information

9.4 Narrative quality

Stories must:

- Be plausible
- Be interesting
- Have meaningful context
- Use natural German
- Avoid artificial textbook dialogue
- Avoid repetitive structures
- Maintain continuity
- Match difficulty

---

10. INFOGRAPHIC LESSON ENGINE

Infographic lessons are short visual learning units.

10.1 Duration

Approximately five minutes.

The duration is flexible based on complexity.

10.2 Design style

Inspired by premium editorial visual education.

Characteristics:

- Swipeable cards
- Strong typography
- Visual diagrams
- Clean illustrations
- Concise explanations
- Highlighted linguistic patterns
- Comparisons
- Minimal text density

10.3 Card structure

A lesson may contain:

Card 1: The idea

Introduce the concept.

Card 2: Visual explanation

Show the structure visually.

Card 3: Example

Present authentic or natural German.

Card 4: Contrast

Compare alternatives.

Card 5: Application

Apply the concept.

Card 6: Retrieval

Recall or produce independently.

This sequence is flexible.

Not every lesson needs six cards.

10.4 Example grammar lesson

Topic: expressing concessions naturally.

Possible visual sequence:

- What concession means.
- Structure of the expression.
- Example in context.
- Comparison with a similar connector.
- Tone and register.
- Independent production.

10.5 Visual requirements

Every card must have a clear purpose.

Use:

- Typography
- Illustrations
- Diagrams
- Sentence highlighting
- Color coding
- Spatial relationships
- Comparison
- Before/after transformation

Avoid:

- Text-only cards
- Excessive decoration
- Unnecessary gradients
- Tiny text
- Repetitive templates
- Generic quiz cards

10.6 Roadmap integration

The same visual lesson architecture may be used for:

- Grammar roadmap nodes
- Expression chapters
- Learning pathways
- Topic modules
- Chapter artwork
- Skill explanations

The visual lesson engine should be reusable.

---

11. REAL-MEDIA ENGINE

11.1 Authentic media

Use real content from external sources.

Types:

- Podcasts
- Interviews
- Articles
- Videos
- Documentaries
- News
- Discussions

11.2 Media interface

The listening experience must include:

- Media title
- Source
- Duration
- Playback
- Pause
- Seek
- Replay
- Playback speed
- Segment navigation where available

11.3 Transcript

The transcript should:

- Be readable
- Be correctly associated with the media
- Support segment navigation where feasible
- Allow tappable words and expressions
- Highlight useful language
- Support comprehension

11.4 Listening workflow

1. Listen without transcript.
2. Identify main idea.
3. Answer a comprehension question.
4. Replay a difficult segment.
5. Open transcript if necessary.
6. Explore expressions.
7. Listen again.
8. Summarize.
9. Discuss.

This workflow should be flexible.

Do not force the learner to complete every step.

11.5 Real-media reading

For articles:

- Editorial presentation
- Source
- Title
- Reading time
- Text
- Highlighting
- Vocabulary
- Comprehension
- Argument analysis
- Discussion

11.6 Authenticity requirement

The original content must remain authentic.

Do not:

- Fabricate sources
- Invent transcripts
- Claim AI-generated content is original media
- Misrepresent excerpts
- Invent media availability

---

12. ENTDECKEN: CONTENT LIBRARY

Entdecken is an independent exploration environment.

12.1 Content categories

- Society
- Technology
- Science
- Culture
- Economics
- Politics
- Psychology
- Environment
- Mobility
- Automotive
- Sports
- Education
- Professional German
- Everyday German
- News
- Podcasts
- Interviews
- Documentaries
- Articles
- Videos
- Visual lessons

12.2 Content filters

- Topic
- Skill
- Format
- Difficulty
- Duration
- Source
- New
- Seen
- Saved
- Recommended

12.3 Content cards

Each card should contain:

- Thumbnail
- Title
- Source
- Topic
- Format
- Difficulty
- Duration
- Short description

Optional:

- Why recommended
- Skill focus
- Progress

12.4 Content actions

- Open
- Read
- Listen
- Watch
- Save
- Bookmark
- Extract vocabulary
- Start practice
- Discuss
- Resume
- Explore related content

12.5 Content verification states

DISCOVERED → VERIFIED → AVAILABLE → EXPIRED / UNAVAILABLE

Verification includes:

- Source
- Existence
- Accessibility
- German language
- Difficulty
- Duration
- Transcript
- Media functionality
- Usage restrictions

---

13. READING ENGINE

13.1 Reading visual design

The reading interface should feel like a premium editorial publication.

Header

- Source
- Category
- Article title
- Subtitle
- Reading time
- Editorial image

Body

- Refined serif typography
- Comfortable line height
- Paragraph spacing
- Reading progress
- Adjustable text size
- Clear hierarchy
- Minimal distraction

Reader controls

- Highlight
- Save expression
- Tap vocabulary
- Notes
- Bookmark
- Reading progress

13.2 Contextual word interaction

When a learner taps a word or expression, show a compact contextual panel.

It may contain:

- Expression
- Meaning
- Contextual meaning
- Example
- Collocations
- Register
- Synonyms
- Usage restrictions
- Common mistakes
- Pronunciation
- Save action

The popup should not cover excessive content.

13.3 Comprehension

Question types:

- Main idea
- Specific detail
- Argument
- Inference
- Intention
- Tone
- Implicit meaning
- Vocabulary
- Critical analysis
- Summary
- Opinion

---

14. VOCABULARY ENGINE

14.1 Vocabulary scope

The vocabulary system includes:

- Individual words
- Collocations
- Idioms
- Redewendungen
- Verbs with prepositions
- Modal particles
- Sentence patterns
- Connectors
- Professional expressions
- Nuanced synonyms
- Register
- Fixed expressions

14.2 Vocabulary item structure

- Expression
- Meaning
- Context
- Original source
- Example
- Collocations
- Register
- Synonyms
- Usage
- Restrictions
- Common mistakes
- Pronunciation
- Personal relevance
- Review history
- Mastery state

14.3 Mastery states

NEW
↓
RECOGNIZED
↓
RECALLED
↓
USED CORRECTLY
↓
USED NATURALLY
↓
RETAINED

These states should not be treated as a simple checkbox.

14.4 Review system

Use adaptive spaced repetition.

Consider:

- Previous recall
- Confidence
- Naturalness
- Difficulty
- Importance
- Errors
- Forgetting
- Time since review
- Context
- Independent usage

14.5 Review priority

1. Overdue
2. Repeated failures
3. Recurring errors
4. Important weak expressions
5. Upcoming review
6. New expressions

14.6 Vocabulary design

Avoid overwhelming the learner with dozens of expressions per session.

Prioritize high-value language.

Saved expressions must not automatically become mastered expressions.

---

15. LISTENING ENGINE

15.1 Content

- Podcasts
- Interviews
- Conversations
- News
- Documentaries
- YouTube
- Street interviews
- Professional discussions
- Regional speech
- Colloquial speech

15.2 Listening skills

- Natural speed
- Connected speech
- Reduced forms
- Unstressed words
- Accents
- Speaker intention
- Tone
- Humor
- Sarcasm
- Inference
- Implicit meaning
- Argument

15.3 Listening modes

- Pure listening
- Transcript support
- Replay
- Segment analysis
- Expression analysis
- Comprehension
- Shadowing
- Reconstruction
- Discussion

15.4 Activities

- Summarize
- Identify arguments
- Explain a speaker's position
- Identify agreement
- Identify disagreement
- Reconstruct speech
- Infer meaning
- Explain expressions
- Respond
- Shadow
- Replay difficult segments

Listening assistance should adapt to the learner.

---

16. SPEAKING ENGINE

Speaking is one of the application's highest-priority capabilities.

16.1 Objective

Develop spontaneous, natural, independent German.

16.2 Modes

- Free conversation
- Everyday situations
- Discussion
- Professional German
- University German
- Storytelling
- Spontaneous reaction
- Argumentation
- Roleplay
- Problem-solving

16.3 Speaking workflow

1. Present context.
2. Define the task.
3. Let the learner speak independently.
4. Listen to the response.
5. Analyze.
6. Identify priority issues.
7. Explain.
8. Request reformulation.
9. Repeat.
10. Transfer to another context.

16.4 Feedback dimensions

- Comprehensibility
- Fluency
- Spontaneity
- Naturalness
- Grammar
- Vocabulary
- Precision
- Collocations
- Sentence complexity
- Register
- Argumentation
- Hesitation
- Repetition
- Translation dependency

16.5 Feedback behavior

Do not correct everything at once.

Prioritize the most important one or two issues.

The learner must actively reformulate.

Avoid:

- Artificial praise
- Excessively formal language
- Unnecessary vocabulary
- Repeated model answers
- Immediate full rewrites
- Overcorrection
- Treating stylistic preferences as errors

---

17. WRITING ENGINE

17.1 Writing formats

- Emails
- Professional messages
- University communication
- Opinion pieces
- Arguments
- Summaries
- Reports
- Complaints
- Requests
- Explanations
- Reviews
- Essays
- Comments
- Discussion responses

17.2 Workflow

DRAFT
↓
ANALYZE
↓
FEEDBACK
↓
REFINE
↓
REWRITE INDEPENDENTLY
↓
REASSESS

17.3 Feedback dimensions

- Grammar
- Structure
- Naturalness
- Precision
- Vocabulary
- Collocations
- Cohesion
- Argumentation
- Tone
- Register
- Concision
- Style

Do not remove the learner's independent effort by rewriting everything immediately.

---

18. GRAMMAR ENGINE

Grammar must be learned through contextualized, visual, and active use.

18.1 Topics

- Word order
- Nebensätze
- Relativsätze
- Konjunktiv I
- Konjunktiv II
- Passiv
- Nominalisierung
- Partizipialkonstruktionen
- Präpositionen
- Verben mit Präpositionen
- Adjektivdeklination
- Konnektoren
- Temporale Strukturen
- Kausale Strukturen
- Modal expressions
- Idiomatic constructions

18.2 Learning cycle

RECOGNIZE → UNDERSTAND → APPLY → PRODUCE → RETRIEVE

18.3 Grammar lesson

- Authentic example
- Context
- Visual explanation
- Structure
- Comparison
- Examples
- Interactive practice
- Independent production
- Retrieval
- Future reuse

18.4 Grammar visuals

Use:

- Sentence diagrams
- Highlighted structures
- Before/after
- Transformation
- Comparison
- Spatial explanation
- Color coding

The goal is automatic use, not memorization of rules.

---

19. DISCUSSION ENGINE

Develop advanced conversational and argumentative competence.

The learner must be able to:

- Express opinions
- Explain reasoning
- Support claims
- Construct arguments
- Counter arguments
- Agree
- Disagree
- Qualify
- Express uncertainty
- Make concessions
- Clarify
- Interrupt
- Summarize
- Reconsider

Topics

- AI
- Technology
- Society
- Work
- Education
- Politics
- Environment
- Mobility
- Culture
- Economics
- Psychology
- Ethics
- Current affairs

Topics should include multiple perspectives.

The AI should not force the learner into a predetermined opinion.

---

20. SITUATIONAL SIMULATION

Situations

- Shopping
- Authorities
- Work
- University
- Travel
- Social interaction
- Negotiation
- Problem-solving
- Complaints
- Appointments
- Misunderstandings

Scenario structure

- Situation
- Context
- Goal
- Character
- Character personality
- Relevant information
- Dynamic interaction
- Follow-up questions
- Unexpected developments
- Difficulty
- Pace
- Feedback
- Outcomes

The system should feel like a real interaction.

---

21. VISUAL LEARNING SYSTEM

Visual learning is a core pillar of Ä.

21.1 Visual formats

- Infographics
- Diagrams
- Flowcharts
- Maps
- Illustrations
- Comparison charts
- Timelines
- Annotated sentences
- Vocabulary maps
- Grammar diagrams
- Concept cards
- Sentence transformations
- Visual explanations

21.2 Visual principles

- One concept per visual.
- Strong hierarchy.
- Clear focal point.
- Accurate information.
- Minimal clutter.
- Appropriate contrast.
- C1-level substance.
- Editorial quality.
- Meaningful illustration.
- No unnecessary decoration.

21.3 Grammar visualizations

Show:

- Original sentence
- Target sentence
- Structural transformation
- Highlighted changes
- Reason
- Meaning
- Common mistakes

Visuals must communicate the concept, not merely decorate the screen.

---

22. AI COACH

The AI coach is the intelligent learning layer.

It is not a generic chatbot.

Responsibilities

- Correct language
- Explain mistakes
- Evaluate output
- Detect weaknesses
- Generate targeted exercises
- Adapt difficulty
- Recommend content
- Track patterns
- Support speaking
- Support writing
- Improve naturalness
- Improve vocabulary
- Improve grammar
- Develop argumentation

Feedback hierarchy

1. Meaning
2. Naturalness
3. Precision
4. Grammar
5. Style

AI rules

- No artificial praise.
- No unnecessary complexity.
- No forced advanced vocabulary.
- No unnatural reformulations.
- No excessive corrections.
- Distinguish errors from preferences.
- Explain relevant corrections.
- Provide alternatives.
- Acknowledge uncertainty.
- Prioritize.
- Track repeated issues.
- Follow up on weaknesses.

The AI should help the learner become increasingly independent.

---

23. ADAPTIVE LEARNER MODEL

23.1 Profile

Track:

- Current level
- Goals
- Topics
- Interests
- Available time
- Learning preferences
- Performance
- Confidence

23.2 Skills

- Speaking
- Listening
- Reading
- Writing
- Vocabulary
- Grammar
- Naturalness
- Precision
- Register
- Argumentation
- Inference
- Retention

23.3 Evidence

- Recognition
- Recall
- Independent use
- Errors
- Repeated errors
- Naturalness
- Hesitation
- Complexity
- Translation dependency
- Confidence
- Transfer
- Forgetting
- Context

23.4 Adaptation

Adjust:

- Content
- Difficulty
- Session structure
- Duration
- Vocabulary
- Grammar
- Review
- Speaking
- Listening
- Recommendations
- Repetition
- Progression

23.5 Mastery progression

Recognition
→ Contextual understanding
→ Prompted recall
→ Independent production
→ Spontaneous use
→ Transfer

Mastery should require repeated evidence across different contexts.

---

24. PROGRESS SYSTEM

24.1 Skills dashboard

Display:

- Speaking
- Listening
- Reading
- Writing
- Vocabulary
- Grammar
- Naturalness
- Argumentation
- Register
- Inference

24.2 Insights

- Strengths
- Weaknesses
- Recent improvement
- Active vocabulary
- Expressions retained
- Expressions independently used
- Recurring mistakes
- Trends
- Activity history
- Recommendations

24.3 Evidence examples

- 14 expressions used independently this month.
- Improved comprehension of native-speed interviews.
- Recurring weakness in verb-preposition combinations.
- Improved argument structure.
- Reduced hesitation.
- More varied sentence construction.

Never invent proficiency percentages.

Never present arbitrary numbers as evidence of C1 mastery.

---

25. PROFILE AND PERSONALIZATION

25.1 Learning profile

- Level
- Goals
- Topics
- Skills
- Preferences
- Available time
- Performance

25.2 Settings

- Session duration
- Topic preferences
- Content formats
- Speaking intensity
- Audio speed
- Feedback intensity
- Review frequency
- Notifications
- Goals
- Accessibility
- Privacy

25.3 Personalization

The learner should be able to influence the experience without manually configuring every learning decision.

The system should adapt automatically but remain transparent.

---

26. THE Ä BRAND IDENTITY

26.1 Logo

The Ä symbol is the core identity.

Requirements:

- Recognizable
- Minimal
- Geometric
- Premium
- Clean
- Consistent
- Scalable
- Legible at small sizes

The umlaut dots are part of the brand identity.

26.2 Logo behavior

The logo may use the theme accent for the umlaut or selected accent elements.

The main logo body must remain consistent.

Theme changes must never:

- Distort geometry
- Change proportions
- Replace the logo
- Alter typography
- Change the identity
- Introduce additional symbols

26.3 Brand character

Ä should feel:

- Intelligent
- Editorial
- Modern
- Premium
- Minimal
- Confident
- Precise
- Calm
- Sophisticated

Avoid childish, overly gamified, or generic educational branding.

---

27. COMPLETE VISUAL DESIGN SYSTEM

27.1 Design direction

Dark Editorial Intelligence

The interface combines:

- Premium magazine design
- Automotive digital interfaces
- Modern technology
- Editorial learning
- Minimalist visual hierarchy

The application should feel like a premium product rather than a generic education app.

27.2 Dark mode palette

Token| Value| Usage
Background| "#101214"| Main application background
Surface| "#1A1D20"| Cards and primary surfaces
Surface Elevated| "#262A2E"| Elevated panels
Text Primary| "#F2F0E9"| Main text
Text Secondary| "#9BA1A5"| Supporting text
Border| Subtle neutral| Dividers and outlines
Accent| "#D5FF55"| Standard accent

27.3 Light mode palette (descoped)

Owner decision (23 Nov 2026): the product is dark-only. This palette is retained as reference material only and is not a requirement. All four accent themes (Standard acid lime, Safran saffron, Zinnober vermilion, Lagune cyan) use the dark palette in 27.2 and share the same layout, typography and component structure.

Token| Value| Usage
Background| "#F4F3EE"| Main background
Surface| "#FFFFFF"| Cards
Surface Elevated| Soft neutral| Elevated surfaces
Text Primary| "#17191B"| Main text
Text Secondary| "#686D70"| Supporting text
Border| Soft neutral| Dividers
Accent| Theme accent| Selected theme

27.4 Surface hierarchy

The application must establish depth through subtle differences.

Dark mode:

- Background
- Surface
- Elevated surface
- Interactive surface

Light mode (not applicable — dark-only product, see 27.3):

- Background
- Card
- Elevated card
- Interactive surface

Do not rely on heavy borders around every component.

Use spacing, tonal differences, and hierarchy.

27.5 Typography system

UI typography

Use Manrope or Inter.

Use for:

- Navigation
- Buttons
- Labels
- Cards
- Controls
- Headers
- Progress

Editorial typography

Use Literata or another refined serif.

Use for:

- Article body
- Reading
- Editorial content
- Selected learning content

27.6 Typography hierarchy

Use clearly defined scales.

- Display
- Page title
- Section title
- Card title
- Body
- Supporting body
- Caption
- Metadata

Requirements:

- Consistent weights.
- Consistent line heights.
- Clear contrast.
- No excessive typography styles.
- No arbitrary font changes between states.
- No layout jitter when text changes.

27.7 Spacing system

Use shared spacing tokens.

Avoid independently assigning arbitrary padding and gaps across every component.

Define a coherent scale for:

- Screen padding
- Card padding
- Section spacing
- Element spacing
- Text spacing
- Navigation
- Buttons

Consistency must be structural.

27.8 Corner radius

Use a restrained consistent radius system.

- Small: controls and small surfaces
- Medium: cards
- Large: major panels
- Pill: selected controls where appropriate

Avoid mixing excessive rounded and sharp styles.

27.9 Shadows

Use subtle shadows only when they materially improve depth.

Dark mode should primarily use surface contrast.

Light mode may use subtle elevation. (Descoped — dark-only product, see 27.3.)

Avoid strong floating shadows throughout the interface.

27.10 Iconography

Use a consistent icon family.

Requirements:

- Simple
- Recognizable
- Consistent stroke
- Appropriate scale
- No unnecessary decorative icons
- No mixed icon styles

27.11 Buttons

Primary

- Theme accent background
- High-contrast text
- Clear action
- Consistent height
- Appropriate corner radius

Secondary

- Neutral surface
- Outline or tonal treatment
- Clearly subordinate

Tertiary

- Text or icon
- Minimal

Only one primary action should dominate a screen.

27.12 Cards

Cards should be used only when they establish a meaningful grouping.

A card should contain:

- Clear purpose
- Hierarchy
- Appropriate spacing
- Relevant content

Avoid nesting cards inside cards without justification.

27.13 Animation

Animations should:

- Communicate transitions
- Provide feedback
- Improve continuity
- Be subtle
- Be fast
- App-specific reduced-motion behavior is descoped by owner decision (26 Nov 2026); the reduced-motion feature itself (setting, LocalReducedMotion, code paths, tests) was removed app-wide 2 Dec 2026 (Berlin) by Instinct

Avoid:

- Excessive bounce
- Unnecessary animation
- Long transitions
- Decorative motion

---

28. THEME SYSTEM: DEIN STIL

The theme system is a prominent personalization feature.

Users select a theme representing their preferred aesthetic.

Themes change the accent color and selected visual details without changing the application's structure or identity.

28.1 Theme options

STANDARD: Ä Acid Lime

```
Accent: #D5FF55
```Visual identity:

- Acid lime
- Minimal
- Modern
- Technology-inspired
- Default Ä identity

Safran

Saffron-yellow-inspired theme.

Visual identity:

- Strong yellow accent
- Sport-inspired energy
- Dark surfaces
- High contrast

Zinnober

Vermilion-red-inspired theme.

Visual identity:

- Restrained premium automotive accent
- Sophisticated
- Minimal
- Performance-oriented

Lagune

Lagoon-cyan-inspired theme.

Visual identity:

- Cyan accent
- Technical
- Futuristic
- Modern electric character

Themes should be inspired by these identities without unnecessarily reproducing proprietary logos or artwork.

28.2 Theme parameters

Theme selection changes:

- Accent color
- Primary CTA
- Selected navigation
- Progress
- Highlights
- Interactive states
- Selection
- Switches
- Slider active states
- Charts
- Visual lesson accents
- Logo accent
- Selected control elements

Theme selection does not change:

- Logo geometry
- Layout
- Typography
- Navigation structure
- Component structure
- Brand identity
- Content hierarchy

28.3 Theme application

Theme changes must be instantaneous.

The user should see the change immediately.

Theme state must persist across:

- App restart
- Navigation
- Session
- Activities
- Screens

28.4 Theme consistency

Every feature must use the same design tokens.

No feature may introduce a separate accent color without a deliberate semantic reason.

Theme colors must be applied consistently to:

- Buttons
- Progress
- Navigation
- Highlights
- Selected cards
- Interactive controls
- Charts
- Lesson visualizations

28.5 Semantic colors

Status colors may be used for:

- Success
- Error
- Warning
- Information

They must remain distinguishable from the theme accent.

Theme accent must not be used to communicate every semantic status.

28.6 Theme accessibility

Every theme must be tested for:

- Text contrast
- Button contrast
- Selection contrast
- Dark mode
- Disabled states
- Small text
- Color blindness considerations

Accent colors must not be the only means of communicating meaning.

---

29. SCREEN-BY-SCREEN VISUAL SPECIFICATION

29.1 HEUTE

Visual priority

1. Header
2. Featured session
3. Adaptive focus
4. Vocabulary
5. Progress
6. Secondary content

Requirements

- One dominant session card or featured section.
- Clear title.
- Topic.
- Description.
- Duration.
- Learning focus.
- CTA.
- Optional preview imagery.
- Resume behavior.

Avoid:

- Dashboard clutter
- Too many progress indicators
- Excessive statistics
- Multiple primary CTAs
- Repetitive cards

29.2 SESSION PLAYER

Visual requirements

- Minimal shell
- Clear progress
- Activity-specific content
- Appropriate interaction controls
- Visible pause/exit
- Consistent navigation

Main content

Must change according to activity type.

Story scene should not look like a vocabulary card.

Infographic should not look like a generic article.

Real media should not look like a quiz.

Speaking should not look like a reading screen.

29.3 INFOGRAPHIC

Visual requirements

- Full-screen visual-first experience
- Clear card progression
- Swipe interaction
- Consistent typography
- Strong focal point
- Minimal text
- Meaningful illustration
- Diagram
- Comparison
- Sentence highlighting

Interaction

- Swipe
- Tap
- Reveal
- Select
- Answer
- Recall
- Continue

29.4 REAL-MEDIA PLAYER

Visual requirements

- Media-focused layout
- Title
- Source
- Progress
- Playback
- Transcript
- Segment controls
- Vocabulary interactions

The player must prioritize the media.

Do not crowd the screen with unrelated controls.

29.5 LESEN

Visual requirements

- Editorial
- Premium
- Comfortable
- Focused
- Text-centered

29.6 HÖREN

Visual requirements

- Audio-focused
- Clear waveform or progress where appropriate
- Transcript access
- Segment replay
- Vocabulary access

29.7 SPRECHEN

Visual requirements

- Voice-first
- Minimal distractions
- Clear prompt
- Recording state
- Listening state
- Processing state
- Feedback
- Retry
- Reformulation

29.8 WORTSCHATZ

Visual requirements

- Expression-focused
- Context
- Meaning
- Recall
- Review
- Progress

Avoid making the screen look like a traditional flashcard app.

29.9 FORTSCHRITT

Visual requirements

- Evidence-based
- Editorial
- Clear
- Minimal
- Meaningful charts
- Trend explanations

Avoid decorative analytics.

29.10 PROFIL

Visual requirements

- Clear settings hierarchy
- Theme selection
- Learning goals
- Preferences
- Privacy
- Accessibility

---

30. CONTENT QUALITY AND VALIDATION

Every activity must be validated.

Linguistic validation

- Correct German
- Natural German
- Appropriate level
- Appropriate register
- Context
- Nuance

Exercise validation

- Clear instructions
- Valid expected answer
- Correct evaluation
- Appropriate difficulty
- Meaningful skill

Content validation

- Authenticity
- Source
- Availability
- Relevance
- Duration
- Level
- Transcript accuracy

Avoid

- Fake links
- Fake transcripts
- Incorrect German
- Artificial C1 vocabulary
- Repetitive model answers
- Formulaic exercises
- B1 content disguised as advanced
- Filler
- Arbitrary difficulty
- Unnecessary complexity

---

31. NOTIFICATIONS

Notifications should be user-controlled.

Possible notifications:

- Daily session
- Vocabulary review
- Interrupted session
- Weekly progress
- Recommended content
- Important learning milestone

Requirements:

- Quiet hours
- Frequency controls
- No guilt
- No urgency
- No manipulative messaging
- No excessive notifications

---

32. ANDROID TECHNOLOGY

Platform

Native Android.

Stack

- Kotlin
- Jetpack Compose
- Material 3
- MVVM
- Clean Architecture principles
- Hilt
- Coroutines
- Flow
- Navigation Compose
- Room
- DataStore
- Retrofit
- OkHttp
- Kotlin Serialization
- Media3
- Android speech APIs
- Coil
- WorkManager
- Testing frameworks

Architecture principles

- Separation of concerns
- Testability
- Maintainability
- Predictable state
- Reactive UI
- Explicit dependencies
- Structured concurrency
- Reliable persistence

Avoid excessive abstraction.

Avoid unnecessary Gradle modules.

---

33. APPLICATION ARCHITECTURE

Presentation

- Compose screens
- Components
- Navigation
- UI state
- Events

Domain

- Learner
- Learning session
- Activity
- Vocabulary
- Review
- Skill
- Adaptation
- Assessment
- Recommendation

Data

- Local database
- Repository
- Content
- User state
- Progress
- Learning history

Infrastructure

- AI
- Media
- Audio
- Networking
- Preferences
- Notifications

Logical organization

Core

- Common
- Design system
- Database
- Network
- AI
- Audio
- Preferences

Features

- Home
- Discover
- Sessions
- Story
- Infographic
- Reading
- Listening
- Speaking
- Vocabulary
- Grammar
- Writing
- Progress
- Profile
- Settings

Domain

- Learner
- Learning
- Session
- Adaptive
- SRS
- Assessment

---

34. SESSION ENGINE ARCHITECTURE

The session engine must remain independent of activity layouts.

SessionController

Responsible for:

- Session ID
- Session state
- Topic
- Activity sequence
- Current activity
- Pause
- Resume
- Exit
- Completion
- Evaluation
- Persistence
- Learning events

FlowController

Responsible for:

- Activity order
- Dependencies
- Optional activities
- Required activities
- Conditional activities
- Skip
- Repetition
- Transition validation

ActivityController

Each activity owns:

- Activity lifecycle
- Content
- UI state
- Interaction
- Evaluation
- Feedback
- Result

ActivityResult

An activity returns structured results.

Examples:

- Completion
- Score or performance
- Vocabulary
- Skills practiced
- Errors
- Feedback
- Confidence
- Learning evidence

Rules

- Activities do not advance sessions themselves.
- Session engine owns progression.
- Activity completion is idempotent.
- State transitions are validated.
- Progress persists immediately.
- AI failure must not destroy progress.
- UI renders state, not business logic.

---

35. DATA MODEL

UserProfile

Level, goals, interests, preferences, available time, theme.

LearnerSkill

Skill, ability estimate, confidence, evidence, trend, last assessment.

LearningSession

ID, topic, activities, current activity, state, progress, timestamps, evaluation.

SessionActivity

ID, type, content, state, position, required/optional, result, learning evidence.

ContentItem

ID, title, source, type, topic, difficulty, duration, media, transcript, verification.

ContentSource

Source, URL, access, verification, expiry.

VocabularyItem

Expression, meaning, context, source, collocations, register, synonyms, usage, mastery.

VocabularyReview

Review date, performance, confidence, interval, result.

Exercise

Type, content, prompt, expected answer, difficulty, skill.

ExerciseAttempt

Response, result, feedback, errors, confidence, timestamp.

SpeakingAttempt

Audio, transcript, assessment, feedback, corrections, skills.

WritingAttempt

Draft, assessment, feedback, revisions, skills.

GrammarSkill

Topic, level, mastery, evidence, errors.

LearningEvent

Type, activity, skill, result, timestamp.

Recommendation

Content, reason, priority, skills, state.

ThemePreference

Theme, mode, accent, preferences.

Relationships

User → Skills, Sessions, Preferences

Session → Activities

Activity → Content, Exercises

Exercise → Attempts → Learning Events → Skills

Content → Vocabulary → Reviews

Attempt → Feedback → Learning Evidence

---

36. AI ARCHITECTURE

Provider abstraction

interface AIProvider {
    suspend fun generate(
        request: AIRequest
    ): AIResponse
}

Requirements

- Multiple providers
- Model selection by task
- Retries
- Rate limits
- Token cost tracking
- Timeouts
- Errors
- Structured outputs
- Validation

Context management

Send only relevant information.

Do not send the entire learner history.

Use:

- Current task
- Relevant activity
- Relevant learner weaknesses
- Necessary context
- Relevant vocabulary
- Previous attempts where needed

Validation

Validate:

- Output structure
- Required fields
- Empty content
- Excessive length
- German quality
- Correctness
- Relevance
- Exercise answers
- Hallucinations
- Format

Failure handling

- Preserve input.
- Preserve state.
- Retry.
- Provide fallback.
- Avoid endless loading.
- Do not lose activity progress.

Security

- Never place secret API keys in the APK.
- Use secure backend architecture.
- Protect sensitive data.
- Avoid unnecessary logs.
- Apply request limits.

---

37. OFFLINE SUPPORT AND RELIABILITY

Offline support should include:

- Downloaded reading
- Saved vocabulary
- Vocabulary reviews
- Grammar lessons
- History
- Progress
- Notes
- Bookmarks
- Settings
- Basic exercises

AI-dependent activities may require connectivity.

Clearly communicate this.

The app must support:

- Recovery
- Persistence
- Cache
- Database migrations
- Cancellation
- Retry
- Offline states
- Error states

Avoid:

- Lost progress
- Duplicate activities
- Crashes
- Broken navigation
- Infinite loading
- Silent failures
- Unrecoverable interruptions

---

38. PRIVACY

- Secure API handling
- No exposed secrets
- Minimal data
- Secure storage
- Explicit voice recording consent
- AI data transparency
- Recording controls
- User data control
- Data deletion
- Privacy transparency
- No undisclosed tracking

---

39. PERFORMANCE

Target a premium responsive experience.

- Cold launch ideally under 2 seconds on modern devices.
- Smooth scrolling.
- Immediate theme switching.
- Immediate local persistence.
- Non-blocking UI.
- Efficient media loading.
- Cached content.
- Reliable audio.
- Cancellable AI.
- Low memory use.
- No unnecessary recompositions.

---

40. TESTING STRATEGY

Unit

- Session engine
- State transitions
- Adaptive learning
- SRS
- Skill tracking
- Assessment
- Content validation
- Theme
- Activity results

Integration

- Database
- Repository
- AI
- Session
- Audio
- Navigation
- Persistence
- Errors

UI

- First-run learning experience (no wizard, see 41)
- Home
- Session
- Pause
- Resume
- Skip
- Theme
- Reader
- Speaking
- Vocabulary
- Progress
- Settings

End-to-end

- Complete session
- Interrupt
- Restart
- Resume
- Complete activity
- Persist learning evidence
- Review vocabulary
- Recover from AI failure

Device

Test on a real Android device.

Emulator alone is insufficient for audio, voice, media, performance, permissions, and real interaction.

---

41. PROGRESSIVE PERSONALIZATION & DIAGNOSTIC SYSTEM

The application has no mandatory onboarding questionnaire or entry wizard. Users can access the learning experience immediately without selecting their level, goals, topics or preferences in advance.

The existing diagnostic engine (s0-diagnose) remains. Assessment is introduced progressively and may be integrated into the initial learning experience or early sessions. It establishes a baseline without creating a separate onboarding barrier.

The learner profile is populated progressively through diagnostic results, activity performance, vocabulary retention, speaking and writing output, content engagement and observed weaknesses.

Personalization is continuously updated as new evidence becomes available. Users retain the ability to manually customize preferences through Settings.

Decision (owner, 23 Nov 2026): onboarding wizard removed; s0-diagnose retained and integrated; the entry wizard is replaced by progressive personalization. This resolves the conflict without deleting the diagnostic system or weakening the adaptive-learning architecture.

---

42. GAMIFICATION

Minimal and learning-focused.

Possible:

- Streak
- Consistency
- Milestones
- Weekly achievements
- Personal bests
- Progress
- Completion
- Mastery

Avoid:

- XP inflation
- Coins
- Leaderboards
- Excessive rewards
- Guilt
- Urgency
- Manipulative engagement loops

---

43. DEVELOPMENT ROADMAP

PHASE 1: FOUNDATION

- Architecture
- Design system
- Navigation
- Database
- Profile
- Themes
- Settings

PHASE 2: CORE EXPERIENCE

- Heute
- Session engine
- Activity architecture
- Persistence
- Content system
- Discovery
- Reading

PHASE 3: LEARNING MECHANICS

- Vocabulary
- SRS
- Exercises
- Grammar
- Learning events
- Skill evidence

PHASE 4: AI

- Provider
- Feedback
- Corrections
- Adaptive exercises
- Recommendations

PHASE 5: LISTENING AND SPEAKING

- Voice
- Audio
- Transcript
- Real-media
- Speaking interface
- Listening comprehension

PHASE 6: WRITING

- Writing workspace
- Draft evaluation
- Feedback
- Revision
- Independent rewrite

PHASE 7: ADAPTATION

- Learner model
- Weakness detection
- Difficulty
- Session adaptation
- Recommendations

PHASE 8: PROGRESS

- Skills
- Evidence
- Trends
- Retention
- Insights

PHASE 9: POLISH

- Visual review
- Device testing
- Performance
- Accessibility
- Reliability
- Recovery
- Offline

---

44. MVP PRIORITIES

Essential MVP

- Premium design system
- Dark mode
- Theme customization
- Progressive personalization and diagnostic baseline (no entry wizard, see 41)
- Personalized home
- Session engine
- Session persistence
- Story scenes
- Infographic lessons
- Real-media integration
- Authentic content
- Discovery
- Reading
- Contextual vocabulary
- Vocabulary review
- SRS
- Grammar
- Contextual exercises
- AI feedback
- Speaking
- Listening
- Writing
- Recommendations
- Progress
- Settings
- Basic offline
- Error handling
- Reliable navigation

Later development

- Advanced voice
- Pronunciation
- Advanced listening segmentation
- Sophisticated adaptation
- Long-term pathways
- Expanded media integrations
- Roadmap visualization
- Professional German
- Regional German
- Advanced analytics
- AI visual explainers
- Expanded scenario engine

MVP implementation principle

Build vertically.

Do not implement every feature superficially.

A smaller number of complete, high-quality learning experiences is preferable to a large collection of broken or shallow screens.

---

45. DEFINITION OF DONE

A feature is not complete when its UI exists.

It must have:

- Functional interaction
- Correct navigation
- State management
- Persistence
- Loading
- Error
- Empty states
- Valid content
- AI validation
- Theme support
- Accessibility
- Tests
- No regressions
- Real-device verification where relevant

Every completed feature must be reviewed for:

- Visual quality
- Functional quality
- Learning value
- Reliability
- Consistency

Placeholder features must never be reported as complete.

---

46. FINAL PRODUCT EXPERIENCE

The user opens Ä.

The application understands what they need to improve.

It presents a relevant learning journey.

The learner encounters interesting German through a story, a visual lesson, or real media.

They understand the content.

They notice useful language.

They extract expressions.

They practice.

They speak or write.

They receive focused feedback.

They reformulate.

They retrieve the language later.

The application recognizes what is improving and what remains weak.

The next session adapts.

Over time, the learner:

- Understands more authentic German.
- Responds faster.
- Translates less.
- Speaks more naturally.
- Uses vocabulary more precisely.
- Understands nuance.
- Builds complex sentences automatically.
- Argues more effectively.
- Writes better.
- Retains expressions.
- Becomes increasingly independent.

---

THE Ä PRODUCT PRINCIPLE

Ä is not designed to maximize the number of screens, activities, features, points, or minutes spent in the application.

It is designed to maximize meaningful German-language development.

AUTHENTIC INPUT
↓
DEEP UNDERSTANDING
↓
ACTIVE PRODUCTION
↓
INTELLIGENT REFINEMENT
↓
LONG-TERM RETENTION
↓
NATURAL EXPRESSION
↓
INDEPENDENCE

UNDERSTAND MORE. EXPRESS BETTER.

---

47. UX & VISUAL REDESIGN — THE DEFINITIVE DIRECTION (owner instruction, 24 Nov 2026; added by Instinct)

This section supersedes earlier navigation and visual requirements where they conflict, including
the five destinations in §05. (3 Dec 2026, Instinct: §47.1's destination list is itself superseded
by the four-destination reconciliation noted in §05 and §47.1; the visual direction stands.)
The 25 Nov owner decision is a later exception for theme mode:
dark-only is restored and §47.13 is descoped. The app is one connected loop: Discover → Learn →
Apply → Get coached → Adapt → Return. The daily session is the center; everything else supports
it. Ä must feel like one intelligent learning product with five ways of interacting, not five
menus containing features.

47.1 Product architecture and destinations
> CURRENT (3 Dec 2026, Instinct, lane I — audit reconciliation): four destinations, per the
> owner order of 30 Nov 2026 — Heute · Entdecken · Studio · Bibliothek. The five-destination
> text below (24 Nov 2026) is historical and superseded; Üben and Coach live inside Studio
> and Heute today. Heute tells you what to do; Entdecken gives something worth learning;
> Studio is where deliberate practice happens; Bibliothek stores your learning life. Every
> completed session feeds the coach; every coach decision influences the next session.

Historical (24 Nov 2026, superseded): Heute (next session + daily priorities), Entdecken
(authentic content/editorial exploration), Üben (speaking, writing, scenarios, targeted
practice), Coach (feedback, learner model, weaknesses, adaptive plan), Profil (vocabulary,
saved content, progress, preferences/themes). Sprechen and Fortschritt were replaced by Üben
and Coach because they grouped functions more clearly and prevented fragmentation.

47.2 Visual identity: Editorial Intelligence
Digital-magazine sophistication + engineering precision + premium-productivity clarity + personal
coach intelligence. Must not resemble Duolingo, a generic AI chat app, or an LMS.
Colors: Obsidian #101214, Graphite #1A1D20, Slate #262A2E, Warm white #F2F0E9, Acid Lime
#D5FF55. Rules: near-black primary environment; tonal layering instead of borders everywhere;
off-white dominant text; lime scarce and intentional; no gradients by default; no rainbow colors;
no unnecessary colored icons; no excessive shadows; theme accents must respect contrast.

47.3 Navigation behavior
Persistent bottom nav on the four primary browsing screens; hidden during immersive activities,
full article reading, recording and coaching detail views. Preserve each tab's scroll position;
one consistent bottom nav component; selected tab uses theme accent, unselected muted; labels
never disappear on selection; no oversized floating nav; no second bottom nav inside sessions;
native Android transitions.

47.4 Heute — editorial dashboard
Order: (1) greeting + date + search, (2) large featured session card with one CTA, (3) resume
unfinished session if applicable, (4) "Dein Coach" one actionable insight, (5) "Wiederholen"
vocabulary due, (6) "Entdecke etwas Neues" small editorial selection, (7) "Diese Woche" compact
weekly progress. Session hero ≈40% of initial screen; real contextual imagery, not generic AI
decoration; ≤2 secondary cards side by side; ≤1 prominent CTA; priorities change per learner;
"Weiterlernen" replaces "Session beginnen" when unfinished; completed → next opportunity, no fake
urgency.

47.5 Entdecken — editorial content library
Feels like a magazine, not a database. Headline, search, topic filters, featured story, curated
editorial sections. Categories: Wissenschaft, Gesellschaft, Technologie, Automobil, Geschichte,
Kultur. Three content formats: featured story (large image, editorial title, source, reading
duration), horizontal collections, compact list (podcasts/short video/new). Filters: Lesen,
Hören, Video, Schwierigkeit, Dauer, Thema, Quelle. Any content can be saved and used later in a
daily session or independent activity.

47.6 Üben — practice hub
Targeted practice instead of today's session. Categories: spontaneous speaking, AI conversations,
roleplay, discussion/argumentation, listening, reading, writing, vocabulary retrieval, grammar,
natural expression, professional German, situational German. Selecting an activity offers optional
duration/difficulty then starts immediately — no lengthy setup screen. Independent practice still
produces learning evidence used in future session planning.

47.7 Coach — adaptive intelligence center (most important addition)
A structured learning intelligence center, not a buried chatbot. Four sections: Rückblick
(session debriefs/feedback history), Dein Lernprofil (strengths/weaknesses/patterns), Lernplan
(what the AI plans next), Gespräch mit deinem Coach (free-form with learning context). Coach home
shows current priority with "Warum das wichtig ist", strengths/focus, next session preview.
Rückblick: timeline of completed sessions (topic/date/duration/skills/coach summary/corrections/
learner-model changes), opening the full debrief. Lernprofil: persistent evidence-based profile
(fluency, spontaneity, listening, lexical precision, naturalness, collocations, grammar
automaticity, reading, writing, retention) showing "What the coach knows → Evidence → Confidence
→ What is being trained". Lernplan: transparent adaptive priorities for the next 3 sessions —
flexible priorities, not fixed appointments.

47.8 Immersive session design
Separate immersive product. Consistent header: × / DEINE SESSION / ••• / 03/07 / SPRACHGEFÜHL.
Activity layouts: Discover immersive photography + editorial headline; Read serif article with
progress and contextual phrases; Vocabulary one expression/contextual recall; Listen audio-first
waveform/repeat segment; Speak recording-focused large mic; Grammar visual sentence diagrams;
Write clean editor; Exercise one task one interaction; Refine original vs improved; Review
retrieval-first minimal clues. The activity changes the layout; the design system stays the same.
Session nav: close/exit, progress, overview, pause, previous where appropriate, continue.
Completed activities, responses and progress auto-save.

47.9 Coach debrief as session ending
The session finishes only after the debrief and understanding of the next decision. Hierarchy:
(1) completion understated, (2) strongest performance one observation, (3) one main improvement,
(4) takeaways to retain, (5) "Mein Plan für dich", (6) learner control accept/adjust, (7) return
home. Concise by default with "Details anzeigen" expansion. Interactions: Plan übernehmen,
Anpassen, Feedback ansehen, Ausdruck wiederholen, Zurück zu Heute. Never auto-force another
session after completion.

47.10 Profil — library and settings
Two areas. Library: Wortschatz, Lesezeichen, Verlauf, Meine Notizen, Wiederholung. Settings:
Dein Stil, Appearance (dark-only), Accent, Learning duration (15/25/35/45/60),
Difficulty (adaptive/user-adjustable), Interests, Audio (speed/voice/pronunciation), AI
(provider/model/feedback), Notifications, Privacy, Language, About. Four style presets keep the
same UI structure: Standard editorial lime, Zinnober vermilion, Lagune lagoon cyan, Safran saffron
yellow; the app logo stays recognizable with theme accent.

47.11 Shared design components
One coherent component system: editorial cards, bottom sheets, audio components, progress
components; primary/secondary buttons, icon buttons, cards, editorial hero cards, content cards,
expression cards, progress indicators, activity headers, audio player, recording interface, text
editor, answer input, contextual bottom sheets, dialogs, search, filter chips, feedback blocks,
coach insight cards, session activity overview, empty/loading/error states. Every component has
defined dimensions, padding, typography, color, corner radius, interaction behavior and
accessibility rules.

47.12 Motion and micro UX
Premium = responsive and deliberate, not everything animating. Tab switch subtle + retain state;
start session immersive + nav disappears; next activity smooth + preserve; reveal expression
subtle; save vocab immediate feedback no intrusive popup; audio persistent responsive controls;
recording dedicated state; submission clear processing; feedback progressive reveal; finish →
debrief transition; accept plan confirmation + learner-model update; theme switch immediate
app-wide. 150–250 ms common transitions; subtle fades/slides; no bounce; no excessive loaders;
no decorative animation during reading; the reduced-motion feature was removed app-wide 2 Dec 2026 (Berlin) by Instinct; app-specific reduced-motion behavior descoped by
owner decision (26 Nov 2026); nothing blocks interaction.

47.13 Light mode (DESCOPED — owner decision, 25 November 2026)
The product is dark-only. Do not implement the light palette or Dark/Light/System preference.
This later owner decision supersedes the 24 Nov light-mode requirement above; retain the four
dark accent themes and shared layout.

47.14 Density and final menu map
One dominant focus and ≤1 primary action per screen; secondary actions quieter; no card nesting,
dashboard-grid overload, redundant labels, cramped long content, tiny hidden metadata, or
overloaded bottom sheets. Density: Today low, Discover medium, Reading/Vocabulary/Listening/
Speaking/Writing low (Speaking very low), Exercise low–medium, Coach/Progress medium,
Profile/settings medium–high organized. Final menu map — HEUTE: daily session, resume, daily
review, focus, weekly overview. ENTDECKEN: for you, articles, podcasts, videos, topics, sources,
bookmarks. ÜBEN: spontaneous speaking, conversations, roleplay, discussion, listening, reading,
writing, grammar & Sprachgefühl. COACH: daily debrief, feedback history, learning profile,
weaknesses & strengths, adaptive learning plan, talk to coach. PROFIL: vocabulary, bookmarks,
history, goals, settings, Dein Stil.

47.15 Development roadmap (order matters; quality gates apply at every phase)

Phase 1 — Product art direction and visual-learning foundation. Establish and document Ä's
distinctive design language: design tokens, typography system, composition/grid, spacing, dark
palette and four accent themes, visual hierarchy, illustration/photography direction, graphic
grammar, motion principles, interaction states, accessibility, and reusable components.
Build representative high-fidelity prototypes for the core learning formats before mass screen
implementation. This is not merely a token/component setup phase.

Phase 2 — Core experience with premium execution. Build Heute, session planning, immersive
player, activity navigation, progress preservation, and reading. Each screen must have a
purposeful composition, a dominant focus, activity-specific layout, and complete states. Validate
the complete learner journey, not isolated screens.

Phase 3 — Visual-first learning and learning interactions. Vocab, listening, speaking, writing,
grammar, exercises, refinement, and retrieval must use activity-appropriate interaction and
visualization. When graphics improve understanding, they are part of the lesson, not decoration
or optional polish.

Phase 4 — Adaptive coaching. Analysis, debrief, learner model, learning plan, feedback
correction, adaptation, and review scheduling must be understandable to the learner through clear
visual evidence and actionable explanations, not opaque scores or decorative charts.

Phase 5 — Expansion. Discover, Üben, Coach hubs, analytics, Profil, library, settings, and theme
refinements. Expansion cannot bypass the visual, usability, learning-quality, and verification
gates of the core product.

No phase is considered complete because screens exist or the app compiles. Each phase must meet
functional acceptance, visual/interaction acceptance, content/pedagogy acceptance where relevant,
and evidence-based verification.

47.16 Visual-first pedagogy and premium experience (non-negotiable product requirement)

The visual learning system and premium user experience are core product capabilities, not a
decorative skin or post-launch polish. Ä must combine serious learning effectiveness with
exceptional art direction, visual explanation, interface design, interaction, and feel.

A. Visual-first teaching
- Prefer visual representation when it materially improves understanding, memory, comparison,
  pattern recognition, or application. Do not default to long explanatory text when a clearer visual
  teaching model is possible.
- Use purpose-built diagrams, sentence architecture, grammar transformations, timelines,
  comparisons, semantic maps, concept relationships, illustrated situations, infographics, charts,
  audio-linked graphics, and interactive visual models as pedagogically appropriate.
- Visuals must communicate a specific learning point, be accurate, legible, accessible, and
  integrated with the lesson. Decorative graphics without learning value do not count.
- Visual learning must support—not replace—authentic context, learner retrieval, independent
  production, feedback, and transfer.

B. Premium and distinctive design
- Ä must have recognizable art direction and visual identity. Screens must not look like generic
  AI-generated app templates or default component-library compositions.
- Composition, typography, spacing, contrast, hierarchy, image/illustration treatment, color,
  density, transitions, and micro-interactions are deliberate design decisions.
- Use a restrained, cohesive dark design system with the four supported accent themes; theme
  changes must remain consistent across screens and activity formats.
- Avoid repetitive card grids, nested cards, dashboard clutter, meaningless statistics, arbitrary
  gradients, filler graphics, excessive decoration, and identical layouts for different learning
  activities.
- Material 3 may provide implementation primitives but does not define or limit the product's
  art direction.

C. Activity-specific UX
- Each learning format must have a UI/interaction model suited to its educational purpose.
  Reading, listening, grammar, vocabulary, speaking, writing, story scenes, retrieval, feedback,
  and visual lessons must not be forced into one generic template.
- Interaction states must be designed: idle, selected, correct/incorrect, hint, reveal, loading,
  processing, success, empty, error, disabled, resume, and interruption as applicable.
- Motion is purposeful, responsive, polished, and restrained. It must clarify state or hierarchy,
  never obstruct learning, and respect system accessibility settings.
- Reading and focused learning must remain distraction-free. Premium does not mean animation or
  decoration everywhere.

D. Visual quality acceptance gate
Every feature/screen is evaluated on both behavior and presentation. Before acceptance, review:
1. Does the screen have a clear purpose and hierarchy, with one dominant focus and at most one
   primary action?
2. Does its visual design feel intentional, distinctive, and consistent with Ä rather than generic?
3. Is the layout appropriate for this activity instead of a recycled template?
4. Are graphics/illustrations/visualizations meaningful, accurate, and high quality where needed?
5. Are typography, spacing, alignment, contrast, density, and readability excellent?
6. Are interaction states, feedback, transitions, and motion polished and coherent?
7. Does it work across supported screen sizes, font scaling, themes, and accessibility needs?
8. Does the complete user journey feel cohesive, premium, and effortless?
9. Is the design free of visual bugs, clipping, awkward empty space, overflow, and accidental
   complexity?
10. Has visual evidence been inspected at realistic sizes, rather than relying only on code review?

A functional feature that fails this gate is not product-complete. Report it as implemented but
not visually accepted, and do not silently mark it done.

47.17 Product quality bar
The target is not simply a language-learning app with a good-looking interface. Ä is a premium,
visual-first German learning experience: compelling enough to create a strong first impression,
distinctive enough to be recognizable, and educationally useful enough that visual design and
learning substance reinforce each other over long-term use. The premium experience must be
sustained, not limited to screenshots or onboarding.

47.18 Existing engine and Coach: protect, validate, and leverage (owner requirement)

Ä already has a sophisticated learning-engine and Coach foundation. The product strategy is
not to repeatedly rebuild these systems or accumulate advanced algorithms for their own sake.
Treat the existing learner model, calibration, mastery estimation, adaptive planning, session
optimization, retention/retrieval scheduling, and Coach/debrief/adaptation capabilities as
established architectural investments. Their presence in source is not proof that their end-to-end
learning impact is validated; the requirements below govern how to work on them.

A. Protect existing intelligence
- Inspect and understand existing engine/Coach implementation before proposing a replacement,
  simplification, parallel subsystem, or rewrite.
- Preserve mature behavior and interfaces unless a concrete defect, evidence-backed limitation,
  or requirement change justifies altering them.
- No speculative rewrites, feature duplication, or algorithm accumulation for novelty.
- Improvements must be scoped to a demonstrated gap, have explicit acceptance criteria, and include
  regression tests for affected behavior.

B. Validate the complete evidence-to-learning loop
Trace real learner evidence through the pipeline: response/activity evidence → learner-state and
mastery updates → uncertainty/weakness/retention signals → planning and selection → actual
activity delivered → learner feedback and outcome → persisted evidence → next decision.
Verify that the data and decisions flow through the real production path. Unit tests for isolated
algorithms are not sufficient evidence of end-to-end adaptation.

C. Advanced capability must create visible learner value
The engine's complexity is justified only when it produces better activity selection, difficulty,
timing, variety, targeted repair, retention, transfer, or learner understanding. Do not expose
opaque scores, decorative analytics, or unexplained algorithmic terminology. The app and Coach
should translate evidence into clear, accurate, actionable learner-facing insights.

D. Coach is a tutor, not a generic chatbot or praise screen
The Coach should explain what evidence it noticed, what the learner is improving at, what needs
attention, why a recommendation was made, what action the learner can take, and how the plan will
change. Avoid generic encouragement, unsupported diagnoses, invented progress, and
recommendations disconnected from actual learner evidence. Coach statements must be traceable to
available data and clearly distinguish observations from inference.

E. Priority over further engine expansion
Unless an audit identifies a confirmed gap, prioritize the quality of activities, visual-first
teaching, authentic content, learner-facing feedback, premium UX, and end-to-end reliability over
adding another engine subsystem. Advanced engine and Coach work remains allowed and necessary
when it fixes a verified issue or measurably improves learning outcomes.

F. Honest maturity reporting
Report engine/Coach status by capability and evidence. Distinguish code existence, isolated tests,
integration verification, end-to-end flow verification, and demonstrated learning impact. Never
describe an algorithm or system as fully validated solely because it is implemented or unit-tested.

47.19 Authentic-content ingestion, immersive learning, vocabulary capture, and adaptive session integration (owner requirement)

Authentic German resources are a first-class learning substrate, not external links that merely send the learner away. The app must progressively support finding, retrieving, and consuming articles, podcasts/audio, videos, transcripts, and related authentic resources inside Ä, subject to source rights, technical availability, and platform restrictions. Do not falsely claim that every source can be downloaded or embedded; build source-specific adapters and honest fallback behavior.

A. Discover and retrieve real resources
- Discover and curate authentic German articles, podcast/audio episodes, video, transcripts, and other supported formats from approved sources.
- Where legally and technically permitted, retrieve the resource itself and present/play it in the app's internal reader/player. Do not default to opening the original URL as the primary learning experience.
- Prefer official APIs, RSS feeds, permitted embeds, publisher/player integrations, and direct media or transcript access where licensed/allowed. Respect copyright, access controls, rate limits, robots/source terms, attribution, and privacy.
- Provide graceful fallback when internal playback/reading is unavailable: transcript or accessible text when permitted, source summary/metadata, a clear reason, and an external-source link as a fallback, not a fake internal player.
- Support saving/bookmarking, offline access only for content whose rights and technical permissions allow it, and retain source/provenance metadata.

B. Unified immersive content experience
- Articles: internal reading experience with typography controls, section navigation, progress, contextual vocabulary/grammar, and comprehension/retrieval activities.
- Podcasts/audio: in-app audio player with playback controls, speed, seeking, progress, and transcript when available; transcript and playback should remain synchronized where possible.
- Videos: in-app playback or permitted embedded player, playback controls, captions/subtitles/transcript when available, and learning interactions that do not disrupt viewing.
- Transcripts: readable, navigable, timestamped where source provides timestamps, with audio/video synchronization when possible.
- Translation and explanation: offer learner-appropriate translations, contextual meaning, usage, register, and brief grammar explanations. Preserve original German and clearly distinguish translations from source text and AI-generated explanations.
- Make content interaction accessible, performant, and visually premium; avoid treating each content type as the same generic screen.

C. Contextual vocabulary capture into a connected vocabulary-training system
- Learners can tap/select a word or expression in supported article text, transcript, subtitles, or other text surfaces to inspect it without losing context.
- The contextual action must provide the word/phrase in context, lemma where applicable, contextual translation, meaning/usage, example(s), and relevant grammatical details where useful.
- With one explicit action, add the selected word/phrase to the learner's vocabulary-training/retrieval system. Avoid duplicate entries; preserve context, source attribution, example sentence, and capture date where appropriate.
- The captured item must become trainable, scheduled/retrievable, and available to the learner's vocabulary review. The UI must confirm whether saving succeeded or failed; do not merely create a decorative bookmark or disconnected list.

D. Authentic-content feed and adaptive controller integration
- Authentic content must feed into the daily learning session pipeline, not remain isolated in Entdecken or a library.
- The controller/planner should continuously use available authentic content plus learner evidence (performance, weaknesses, mastery uncertainty, retention/SRS, interests, recent activity, session constraints, and appropriate variety) to select and adapt content for future daily sessions.
- Select relevant source material and derive activities from it when appropriate: vocabulary retrieval, listening comprehension, reading comprehension, grammar noticing, collocations, paraphrase/reformulation, speaking, writing, discussion, and transfer tasks. The source should be reused meaningfully, not reduced to arbitrary filler questions.
- Adaptation must balance learner needs with authentic content, freshness, variety, difficulty, duration, and repeat exposure. Weakness targeting must not create monotonous or repetitive sessions; recent/learner-interest content should not override urgent learning needs blindly.
- The Coach should explain important content choices in learner-facing language, grounded in evidence (for example, why a clip or article was selected and which skill/expressions it targets), and show how learning from that content affects the next plan.
- Treat this as a closed loop: authentic-resource discovery/retrieval → internal consumption and interaction → vocabulary/content evidence captured → learner model updated → controller/planner chooses appropriate content and activities → daily session delivers them → outcomes are recorded → future selection adapts.
- New content should be incorporated as it becomes available, but not blindly or immediately: validate source reliability, language level, transcript/content quality, rights/access status, relevance, duplicates, safety, and pedagogical suitability before it enters recommendations or sessions.

E. Content integrity, provenance, and quality
- Preserve resource identity and metadata: source/publisher/creator, original URL, title, publication date if available, retrieval date, media type, language, transcript source, and rights/access notes.
- Do not fabricate transcripts, quotations, metadata, timestamps, or source availability. AI-generated translations, summaries, exercises, and explanations must be labeled as such and traceable to the original resource/context.
- Verify generated activities against the actual retrieved content; reject questions that are unanswerable from it, ambiguous, or incorrect.
- Use deduplication and quality gates to prevent feed spam, repeated resources, low-quality material, and inaccessible resources from becoming session content.

F. Acceptance and implementation sequence
- Demonstrate at least one end-to-end working vertical slice for each supported resource type (article, audio/podcast, video, transcript) before claiming that type is complete.
- Demonstrate text selection/tap → contextual explanation/translation → save to vocabulary training → review/retrieval with persisted context.
- Demonstrate an authentic resource entering the planner/controller → selected for a daily session because of learner evidence → delivered as an internal reading/listening/video experience with relevant activity → evidence persisted → next plan demonstrably affected.
- Tests must verify the real integration path, persistence, failure/fallback behavior, duplicate handling, source-grounded activities, and adaptive selection. Isolated mock tests alone do not prove the full feature.
- Report source-specific limitations clearly. If internal retrieval/playback is prohibited or unavailable for a source, use the best permitted in-app learning experience and an honest fallback; never promise universal download/playback.

47.20 Premium immersive media players and reader experiences (owner requirement)

Internal content players/readers are signature product experiences, not commodity playback controls or generic embedded web views. They must feel outstanding, distinctive, immersive, polished, and purpose-built for learning. Premium visual/interaction quality is a mandatory acceptance criterion, not optional styling.

A. Shared design principles
- Give articles, audio, video, and transcript experiences distinct art direction and interaction patterns suited to each medium; do not force them into one generic player template.
- Establish a coherent Ä visual identity through typography, composition, motion, spacing, imagery, color, hierarchy, and sound/haptic feedback where appropriate and user-controlled.
- The content is the hero. Controls, metadata, learning overlays, and recommendations must support immersion rather than compete with it.
- Avoid default web-view appearance, generic media-player chrome, card stacks, clutter, unnecessary controls, and decorative visual effects that do not improve comprehension or experience.
- Motion and transitions should be purposeful, smooth, restrained, responsive, and accessible; avoid blocking playback or reading (the reduced-motion feature was removed 2 Dec 2026, Instinct — full motion always).
- Deliver high-quality responsive layouts for phone and larger screens, readable typography, strong contrast, accessible control targets, keyboard/screen-reader support where applicable, and proper loading/error/offline/empty states.

B. Article reader: editorial immersion
- Create a premium editorial reading environment with excellent typography, line length, rhythm, paragraph spacing, hierarchy, inline media, section structure, and reading progress.
- Support adjustable text size, comfortable reading settings, and focus/distraction-reduction options.
- Contextual word/expression selection should appear naturally and without disrupting reading; translation, explanation, grammar insight, and vocabulary-save actions must preserve the reading position and context.
- Provide content-specific visualizations or learning overlays only when they genuinely improve understanding.

C. Audio/podcast player: immersive listening
- Design an expressive listening screen with media artwork/identity, clear playback state, elegant progress/waveform visualization where available, seek, play/pause, skip, speed, elapsed/remaining time, and transcript access.
- Playback controls must be reliable, discoverable, and usable without visual distraction. Do not fabricate waveforms or metadata.
- Transcript interaction, contextual vocabulary, and learning prompts should not unexpectedly interrupt audio; support synchronized transcript highlighting when reliable timestamps exist.
- Handle audio focus, interruptions, background playback expectations, buffering, errors, and resumption gracefully.

D. Video experience: cinema-like, learning-aware
- Provide a polished in-app or permitted embedded viewing experience with responsive aspect ratio, unobtrusive controls, captions/subtitles, playback progress, and appropriate fullscreen behavior.
- Keep learning overlays, transcript, translation, vocabulary actions, and comprehension prompts accessible without obstructing or repeatedly interrupting the video.
- Respect the source's playback/embedding restrictions and never simulate unavailable playback.

E. Transcript experience: connected and synchronized
- Present transcripts as thoughtfully typeset, navigable content with timestamps/speaker cues when available, clear current-segment state, and synchronized audio/video seeking/highlighting when synchronization data is trustworthy.
- Transcript text supports contextual selection, translation/explanation, vocabulary capture, and content-grounded activities.

F. Learning interactions and player continuity
- Make contextual translation, explanation, grammar insight, save-to-vocabulary, bookmarks, and comprehension activities feel integrated into the player/reader rather than separate clunky dialogs.
- Preserve playback/reading position, selection context, and activity state when learners open/close learning tools, navigate to transcript, or return from an activity.
- Controls and gestures must have clear feedback and avoid conflicting actions; provide appropriate undo/recovery for vocabulary capture where feasible.

G. Visual acceptance and evidence
- Inspect actual rendered player/reader screens on realistic devices/sizes, including the full interaction flow, not just component code or screenshots of static states.
- Review visual hierarchy, immersion, control discoverability, motion quality, typography, responsiveness, accessibility, performance, and continuity.
- A generic player, default web view, unfinished mock, static screenshot, or functional but visually ordinary media surface does not satisfy this requirement.
- Report each media experience as **Visual verified**, **Implemented but not visually verified**, **Visual issues found**, or **Blocked**. Do not claim "premium", "immersive", or complete without inspected evidence.
47.21 Product experience is a core differentiator and non-negotiable quality bar

Ä must not become merely another German-learning app with familiar exercises, streaks, vocabulary lists, AI chat, progress bars, and a generic dashboard. Functional correctness and learning-engine sophistication are necessary, but they are not sufficient. The product's UI, UX, immersive learning, visual teaching, distinctive art direction, craft, and premium feel are central reasons people should choose Ä, willingly pay for it, and continue using it.

A. Product aspiration
- Create a distinctive, recognizable Ä experience with its own visual identity and interaction language. It must not feel like a template, a reskinned Material app, a collection of feature screens, or a clone of existing language-learning products.
- Every important surface should feel intentional, coherent, refined, and worthy of a premium product. The user's emotional response and ease of use are part of product quality.
- Design for genuine learner value and sustained voluntary use, not engagement gimmicks, manipulative streak pressure, filler rewards, or vanity metrics.

B. Five product experience pillars (all required)
1. Premium UI and art direction: exceptional hierarchy, typography, composition, spacing, visual consistency, meaningful imagery, restrained color, purposeful motion, micro-interactions, and polish. Establish distinctive visual character and do not default to generic cards, dashboards, or standard component layouts.
2. Visual-based learning: teach difficult concepts through purpose-built visual explanations, sentence architecture, grammar transformations, diagrams, semantic maps, comparisons, timelines, illustrations, contextual annotation, and interactive visual models when they materially improve comprehension. Visuals must teach, not decorate.
3. Immersive learning: integrate authentic German content, editorial reading, audio/podcasts, video, transcripts, conversation, roleplay, and contextual learning. Avoid making the learner feel they are merely completing repetitive worksheets or navigating disconnected features.
4. Exceptional UX: make journeys intuitive, responsive, fluid, accessible, coherent, and low-friction. Remove unnecessary taps, interruptions, clutter, repetitive layouts, dead ends, awkward transitions, confusing controls, and loss of state/context. Every interaction must provide understandable feedback and graceful recovery.
5. Adaptive personalization: make the experience demonstrably relevant to the learner's goals, interests, performance, errors, retention, uncertainty, skill and context. Adapt content, difficulty, activity type, pacing and session composition based on credible learner evidence; explain important decisions through Coach without generic or unsupported claims.

C. Product-wide quality rules
- Quality is end-to-end: requirements, learning value, content accuracy, interaction behavior, visual design, accessibility, performance, reliability, and persistence all matter.
- A screen or feature is not finished merely because it compiles, exists, or passes unit tests. Evaluate its complete learner journey and actual rendered states.
- Each feature must have a clear learner purpose and measurable or observable outcome. Avoid feature accumulation, decorative visuals, empty dashboards, arbitrary gamification, generic AI wrappers, and duplicated controls.
- Maintain consistency in the system while allowing activity-specific experiences. Reuse foundations, not generic shells that erase the identity of each learning activity.
- Prioritize a smaller number of exceptional, complete, reliable experiences over a large number of mediocre or unfinished screens.
- Inspect and validate the actual experience on realistic device sizes, including loading, empty, error, success, interruption, and recovery states where applicable. Record visual evidence and report status honestly.

D. Release and acceptance gate
- Before calling a meaningful feature complete, assess it against all five pillars and the feature's own requirements.
- Before a release or major milestone, review the app as a coherent product: navigation, Today/session flow, Explore/authentic content, Practice, Coach, Progress/profile, activities, readers/players, transitions, and visual consistency.
- Identify the weakest experience and fix it; do not only polish the most attractive screen.
- A functional but generic, visually ordinary, fragmented, frustrating, or non-immersive implementation does not meet the product quality bar.
- Product acceptance must include actual rendered inspection and learner-journey evidence. Clearly distinguish implemented, tested, integrated, visually verified, and user-impact validated.
47.22 Owner visual direction reference: premium cinematic editorial, across the entire app

The user-provided visual reference (27 Nov 2026) establishes the desired direction for Ä. It is a product-wide art-direction reference, not a requirement to copy individual screens or confine the aesthetic to article/audio/video players. Target this direction or exceed it, while preserving Ä's own distinct identity.

A. Visual character
- Premium, cinematic, editorial, immersive, composed, sophisticated and deliberately art-directed.
- Dark visual foundations with carefully controlled accent lighting/color, depth, atmospheric photography/artwork, elegant typography, high contrast, and generous intentional spacing. The existing four accent themes remain supported and must not become arbitrary color overlays.
- Use imagery, texture, subtle gradients, shadows, depth and visual framing selectively and purposefully. They should enhance mood and meaning, not create decoration or visual noise.
- Typography is a core part of the visual identity: strong editorial hierarchy, beautiful display/heading treatment, highly readable body text, intentional line length and rhythm, and nuanced type scale/weight.
- Interfaces should feel composed and crafted, not assembled from stock Material cards, standard app bars, grids, generic buttons, dashboard tiles, or repetitive containers.
- Use restrained, high-quality transitions and micro-interactions to convey continuity, state, focus and feedback. No animation spectacle or effects that impede usability.

B. Applies everywhere
This art direction applies across **every major surface and state**, not only the media players:
- HEUTE and daily session opening, transitions, activity screens, feedback, completion and debrief.
- ENTDECKEN and content discovery, resource detail, editorial reader, audio/podcast, video, captions and transcript.
- ÜBEN and vocabulary, grammar, retrieval, writing, speaking, roleplay and visual lessons.
- COACH and diagnostics, recommendations, explanation, conversation and learning-plan surfaces.
- PROFIL, progress, settings, history, goals and supporting flows.
- Onboarding/placement where present, dialogs, sheets, menus, notifications, empty/loading/error states, permission flows, and small supporting surfaces.
Do not force one identical layout or one visual gimmick everywhere. Keep the shared Ä design language coherent while each surface has its own purpose-built composition and visual personality.

C. Visual learning craft
- When teaching, prioritize visually meaningful explanations: sentence architecture, grammar transformations, semantic maps, comparisons, timelines, contextual annotation, illustrated concepts and interactive models.
- Visuals must be accurate, legible and directly connected to the learning objective. Do not use decorative graphics, generic AI imagery, or meaningless charts to simulate sophistication.
- Reading/listening/viewing should have clear immersive focus; practice should be expressive and activity-specific; progress should communicate real learning evidence rather than vanity metrics.

D. Premium feel must be earned
- Premium is not simply dark mode, gradients, rounded corners, large typography or expensive-looking artwork. It is the combination of original art direction, composition, content quality, interaction craft, accessibility, reliability, performance and a coherent end-to-end journey.
- Do not clone the reference. Extract its principles and create a recognizable Ä product identity that is more refined, more usable and more pedagogically effective.
- Avoid generic templates, repetitive card stacks, excessive chrome, clutter, gratuitous glow, fake depth, ungrounded visualizations, awkward empty space, inconsistent typography, and fragmented navigation.

E. Product-wide visual acceptance
- Review all major navigation hubs and their complete journeys, not just the touched feature or showcase screen.
- Inspect actual rendered screens at realistic sizes and states; verify typography scaling, accessibility, contrast, touch targets, motion (reduced-motion feature removed 2 Dec 2026, Instinct), loading, empty, error, success, interruption and recovery as relevant.
- Identify and fix the weakest visual/UX surface rather than repeatedly polishing already-strong screens.
- Report evidence and status honestly. Code-only review does not establish that the reference direction has been achieved.
END OF MASTER SPECIFICATION

