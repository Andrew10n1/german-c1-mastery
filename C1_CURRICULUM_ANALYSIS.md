# German C1 Mastery Curriculum - Critical Analysis & Remediation Plan

> **Historical analysis (21 Nov 2026).** Describes the pre-expansion bundle (78 exercises,
> 36 vocab/quiz probes across 5 JSON files). The curriculum has since grown to 46 units
> with the 26 Nov curriculum map. Kept for its severity findings and remediation plan;
> do not read its counts as current.

## Executive Summary

After thorough analysis of all exercise content across 5 JSON files (78 total exercises + 36 vocab/quiz probes + 16 media missions), I've confirmed both issues you identified and quantified their severity:

| Issue | Severity | Impact |
|-------|----------|--------|
| **Reading Comprehension Grounding** | **CRITICAL** | 28 COMPREHENSION-type questions exist, but **0 have associated reading passages** - they're all audio-transcript-based or standalone |
| **Domain Over-Concentration** | **HIGH** | 73% of exercises cluster in just 3 domains (Automotive, Football, Everyday) |

---

## Issue 1: Reading Comprehension Not Properly Grounded

### The Problem

**28 COMPREHENSION-type questions** exist across the curriculum, but **none have associated reading passages**. Every single one is either:
- Based on audio transcript turns (listening comprehension disguised as reading)
- Standalone questions with no source text
- Based on short context snippets (1-2 sentences) insufficient for C1-level reading assessment

### Evidence

From `c1_personalized_library.json` (20 exercises, each with 3 comprehension tasks = 60 questions):
```json
{
  "comprehensionTasks": [
    {"type": "COMPREHENSION", "question": "Was signalisiert die Rückfrage...", ...},
    {"type": "INTENTION", "question": "Warum wirkt 'versehentlich'...", ...},
    {"type": "IMPLICIT_MEANING", "question": "Was ist an Ihrem realen Satz...", ...}
  ]
}
```
All questions reference the `transcript` or `transcriptTurns` fields - **audio content, not reading passages**.

From `c1_year_chunks_probes.json` (8 quiz probes with COMPREHENSION type):
- `yr_q_01`: Context snippet is 1 sentence ("Durch die optimierte Ölkühlung...")
- `yr_q_03`: Context snippet is 1 sentence ("Die im Übergangsbereich...")
- `yr_q_05`: Context snippet is 1 sentence ("___ wiederholter Hinweise...")
- `yr_q_09`: Context snippet is 1 clause ("Dadurch, dass unsere Außenverteidiger...")

### C1 Reading Requirements (Goethe-Zertifikat C1)

Per official Goethe C1 specification, reading comprehension requires:
- **Teil 1**: 6 short texts (100-150 words each) with multiple-choice questions
- **Teil 2**: 1 longer text (550-650 words) with 6-8 multiple-matching questions  
- **Teil 3**: 1 complex text (600-700 words) with 4-6 multiple-choice questions

**Total**: ~1,300-1,500 words of authentic reading material per exam

**Current state**: ~0 words of authentic reading passages with comprehension questions

---

## Issue 2: Domain Over-Concentration

### Current Distribution (78 scenario exercises)

| Domain | Exercises | Percentage |
|--------|-----------|------------|
| **AUTOMOTIVE_ENGINEERING** | 28 | **36%** |
| **EVERYDAY_UMGANGSSPRACHE** | 22 | **28%** |
| **FOOTBALL_COACHING** | 14 | **18%** |
| **GENERAL/SOCIAL/ENGINEERING/COACHING** (repo_bundle) | 14 | **18%** |

**Top 3 domains = 82% of all content**

### Missing/Underrepresented C1 Domains (per Goethe/CEFR C1 specification)

| Domain | Current | Required for C1 | Gap |
|--------|---------|-----------------|-----|
| **Academic/Scientific Discourse** | 0 | High | **CRITICAL** |
| **Legal/Administrative German** | 3 (brief) | High | **CRITICAL** |
| **Medical/Health Communication** | 0 | Medium | **HIGH** |
| **Business/Corporate Communication** | 2 (brief) | High | **CRITICAL** |
| **Media/Journalism Analysis** | 0 | Medium | **HIGH** |
| **Literature/Cultural Analysis** | 0 | Medium | **HIGH** |
| **Politics/Society Debate** | 2 (brief) | High | **HIGH** |
| **Environment/Sustainability** | 0 | Medium | **MEDIUM** |
| **Digital/Technology Ethics** | 0 | Medium | **MEDIUM** |
| **Intercultural/Professional Mobility** | 1 | High | **HIGH** |

---

## Remediation Plan

### Phase 1: Fix Reading Comprehension Grounding (Priority: CRITICAL)

#### 1.1 Create Authentic Reading Passages
**Target**: 15-20 reading passages covering all C1 text types:
- 6 short texts (100-150 words) → Goethe Teil 1 style
- 4 medium texts (300-400 words) → Goethe Teil 2 style  
- 4 long texts (550-650 words) → Goethe Teil 3 style
- 4-6 specialized texts per missing domain

#### 1.2 Passage Types Needed
| Text Type | Example Topics | Count |
|-----------|----------------|-------|
| **Fachartikel (Technical Article)** | Hybrid-Antriebsstrang-Thermodynamik, Battery degradation models | 3 |
| **Wissenschaftlicher Abstract** | Climate modeling, Materials science, AI ethics | 3 |
| **Gesetzestext/Verordnung** | EU-Batterieverordnung, ISO 26262 Auszüge, Aufenthaltsgesetz | 3 |
| **Geschäftsbericht/Stellungnahme** | Annual report excerpts, Works council statements | 3 |
| **Medienanalyse/Meinungsstück** | FAZ/ZEIT/SZ editorials on mobility transition | 3 |
| **Literarischer Essay/Kulturkritik** | German contemporary literature reviews | 2 |
| **Administrativer Schriftverkehr** | Bürgeramt correspondence, University admin | 2 |
| **Medizinischer Fachtext** | Patient information, Clinical study summaries | 2 |

#### 1.3 Question Design per Passage
Each passage needs 4-6 questions covering:
- **Global understanding** (main idea, author stance)
- **Detail comprehension** (specific facts, numbers, relationships)
- **Implicit meaning** (inference, tone, implication)
- **Vocabulary in context** (C1-level collocations, register)
- **Text structure** (argument flow, rhetorical devices)
- **Cross-text synthesis** (for paired passages)

### Phase 2: Diversify Domain Coverage (Priority: HIGH)

#### 2.1 New Scenario Families to Create

| Family ID | Domain | Title | Target Weakness | Exercises |
|-----------|--------|-------|-----------------|-----------|
| `fam_academic_research` | Academic/Scientific | "Promotionskolloquium: Methodenkritik & Ergebnisverteidigung" | Academic argumentation, hedging, nominalization | 3 |
| `fam_legal_admin` | Legal/Administrative | "Aufenthaltsrecht & Behördendeutsch: Fiktionsbescheinigung bis Verwaltungsgericht" | Administrative register, legal precision, Konjunktiv I | 3 |
| `fam_business_corporate` | Business/Corporate | "Projektsteuerung: Stakeholder-Management, Budgetverhandlung & Change Requests" | Corporate communication, diplomatic disagreement | 3 |
| `fam_medical_health` | Medical/Health | "Arzt-Patient-Gespräch: Diagnosevermittlung & Therapieentscheidung" | Empathetic clarity, lay-professional register switching | 2 |
| `fam_media_journalism` | Media/Journalism | "Presseclub-Diskussion: Mobilitätswende zwischen Ideologie & Ingenieursrealität" | Media literacy, argument analysis, rhetorical precision | 2 |
| `fam_cultural_literary` | Cultural/Literary | "Literaturhaus-Lesung: Zeitgenössischer Roman & Gesellschaftskritik" | Literary analysis, metaphor, cultural references | 2 |
| `fam_politics_society` | Politics/Society | "Bürgerforum: Wärmeplanung, Mieten & kommunale Daseinsvorsorge" | Civic discourse, compromise formulation, public speaking | 2 |
| `fam_digital_ethics` | Digital/Tech Ethics | "Ethik-Kommission: KI in der Fahrzeugsteuerung & Datenschutz" | Ethical argumentation, technical precision, modal verbs | 2 |
| `fam_sustainability` | Environment | "Transformationsdialog: Werksschließung vs. Green-Tech-Standort" | Stakeholder mediation, future scenarios, conditional structures | 2 |
| `fam_intercultural_mobility` | Intercultural | "Internationales Onboarding: Deutscher Arbeitsalltag, Betriebsrat & Feierabendkultur" | Cultural navigation, workplace pragmatics, register control | 2 |

**Total new exercises: 23** across 10 new domain families

#### 2.2 Rebalancing Target
| Domain | Current | Target | Action |
|--------|---------|--------|--------|
| Automotive | 36% | 20% | Freeze new automotive, repurpose 8 existing |
| Everyday | 28% | 20% | Keep core, add register variation |
| Football | 18% | 10% | Freeze new football, repurpose 4 existing |
| **NEW: Academic** | 0% | 8% | Add 6 exercises |
| **NEW: Legal/Admin** | ~2% | 8% | Add 6 exercises |
| **NEW: Business** | ~2% | 8% | Add 6 exercises |
| **NEW: Medical** | 0% | 4% | Add 3 exercises |
| **NEW: Media** | 0% | 4% | Add 3 exercises |
| **NEW: Cultural** | 0% | 4% | Add 3 exercises |
| **NEW: Politics** | ~2% | 4% | Add 3 exercises |
| **NEW: Digital Ethics** | 0% | 4% | Add 3 exercises |
| **NEW: Sustainability** | 0% | 4% | Add 3 exercises |
| **NEW: Intercultural** | ~1% | 4% | Add 3 exercises |

### Phase 3: Integration & Quality Assurance

#### 3.1 Data Structure Updates
Add to each exercise:
```json
{
  "readingPassage": {
    "id": "rp_academic_01",
    "text": "[Full 550-650 word German text]",
    "source": "Goethe-Institut Musterprüfung / FAZ / Bundesgesetzblatt / Original",
    "wordCount": 587,
    "cefrLevel": "C1",
    "domain": "ACADEMIC_RESEARCH",
    "textType": "SCIENTIFIC_ARTICLE"
  },
  "readingComprehensionTasks": [
    {"type": "GLOBAL_UNDERSTANDING", "question": "...", "options": [...], "correctIndex": 0},
    {"type": "DETAIL_COMPREHENSION", "question": "...", "options": [...], "correctIndex": 2},
    {"type": "IMPLICIT_MEANING", "question": "...", "options": [...], "correctIndex": 1},
    {"type": "VOCABULARY_IN_CONTEXT", "question": "...", "options": [...], "correctIndex": 3},
    {"type": "TEXT_STRUCTURE", "question": "...", "options": [...], "correctIndex": 0},
    {"type": "CROSS_TEXT_SYNTHESIS", "question": "...", "options": [...], "correctIndex": 2}
  ]
}
```

#### 3.2 Validation Checklist
- [ ] Every COMPREHENSION question has a `readingPassageId` reference
- [ ] Passage word counts meet Goethe specs
- [ ] Domain distribution matches target percentages (±2%)
- [ ] All 6 Goethe reading task types represented
- [ ] Vocabulary/probes align with new passages
- [ ] Audio exercises retain listening-specific tasks (separate from reading)

---

## Implementation Priority Order

| Week | Focus | Deliverable |
|------|-------|-------------|
| 1-2 | **Reading passages creation** | 15 authentic C1 passages + 90 comprehension questions |
| 2-3 | **New domain families (Academic, Legal, Business)** | 18 exercises across 3 families |
| 3-4 | **Remaining domain families (Medical, Media, Cultural, Politics, Digital, Sustainability, Intercultural)** | 23 exercises across 7 families |
| 4-5 | **Integration & rebalancing** | Update JSON files, validate distribution, add cross-references |
| 5-6 | **Quality review** | Native speaker validation, Goethe-format compliance check |

---

## File Modifications Required

### Primary Files to Update
1. `c1_personalized_library.json` - Add readingPassage objects, restructure comprehensionTasks
2. `c1_year_scenarios_pack1/2/3.json` - Add new scenario families
3. `c1_year_chunks_probes.json` - Add reading-comprehension-aligned quiz probes
4. `c1_repo_bundle.json` - Update media missions to reference new passages

### New Files to Create
1. `c1_reading_passages.json` - Standalone reading passage repository (recommended for maintainability)
2. `c1_domain_coverage_report.json` - Machine-readable domain distribution tracker

---

## Success Metrics

| Metric | Current | Target | Measurement |
|--------|---------|--------|-------------|
| Reading passages with COMPREHENSION questions | 0% | 100% | All 28+ COMPREHENSION tasks have passageId |
| Domain concentration (top 3) | 82% | ≤50% | Distribution analysis script |
| Missing C1 domains covered | 7/10 | 10/10 | Domain checklist |
| Goethe reading format compliance | 0% | 100% | Passage specs + question types |
| Vocabulary-probe alignment | Partial | 100% | Cross-reference audit |

---

## Risk Mitigation

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Native speaker validation bottleneck | High | High | Recruit 2-3 C1/C2 native reviewers early |
| Scope creep in passage creation | Medium | Medium | Fix word counts & types per spec; time-box |
| JSON structure breaking changes | Medium | High | Version schema; add migration script |
| Audio/reading confusion in app logic | High | Medium | Explicit `taskModality: "READING" | "LISTENING" | "SPEAKING"` field |

---

## Next Steps

1. **Approve this plan** - Confirm priorities and timeline
2. **Recruit validators** - 2 native C1+ speakers for passage review
3. **Create reading passage repository** - Start with 3 pilot passages (Academic, Legal, Business)
4. **Build validation script** - Automated domain distribution + compliance checker
5. **Begin Phase 1 implementation** - Reading passages first (blocker for everything else)

---

*Analysis completed: 2026-11-21 | Based on 78 exercises, 36 vocab/quiz probes, 16 media missions across 5 JSON files*