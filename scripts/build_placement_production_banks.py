#!/usr/bin/env python3
"""Build the Schreiben and Sprechen placement banks (15 Dec 2026, scored placement).

Writes app/src/main/assets/c1_placement_schreiben_proto.json and
c1_placement_sprechen_proto.json.

Item model: guided production, scored deterministically by PlacementProduction.kt
against acceptable answers; the CAT sees one right/wrong answer (c = 0.03).

Provenance rule (15 Dec 2026, integrator requirement): no bundled third-party
text. Source-authentic wording is not required for guided-production scoring, so
EVERY sentence, task and acceptable answer here is ORIGINAL: written for this
bank and quality-checked (grammar, idiomaticity, answer validity) by the lane
that owns it. Nothing is copied from Tatoeba, Wikipedia or any other source;
licence labels were never permission to copy. Items are labelled
"modellgeschaezt" in the app, which now covers the sentences too.

Deterministic: the item table below is the single input; output is stable
sorted JSON. Run: python3 scripts/build_placement_production_banks.py
"""
import json
import os

ASSETS = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets")

ORIGINAL_NOTE = "Originalsatz, fuer diese Bank geschrieben und geprueft (kein Quelltext)."

# ---------------------------------------------------------------- Schreiben
# Guided written production. Formats: UMFORMUNG (rewrite with a target
# structure), PRODUKTION (register shift). Every required word occurs in every
# acceptable answer.

SCHREIBEN = [
    {
        "id": "schr_nom_01",
        "format": "UMFORMUNG",
        "difficultyTier": 3,
        "sourceSentenceDe": "Die Stadt muss alles versuchen, um den alten Marktplatz zu erhalten.",
        "promptDe": "Formen Sie den Satz um: ersetzen Sie den Infinitivsatz „um den alten Marktplatz zu erhalten“ "
                    "durch eine Nominalisierung (erhalten → der Erhalt).",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Die Stadt muss alles zum Erhalt des alten Marktplatzes versuchen.",
            "Die Stadt muss alles versuchen, zum Erhalt des alten Marktplatzes.",
        ],
        "requiredWordsDe": ["Erhalt"],
        "explanationDe": "Nominalisierung: „erhalten“ wird zum Nomen „der Erhalt“; aus dem Infinitivsatz wird eine "
                         "Präpositionalgruppe („zum Erhalt des alten Marktplatzes“).",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_nom_02",
        "format": "UMFORMUNG",
        "difficultyTier": 3,
        "sourceSentenceDe": "Es war sehr schwer, sich auf die Arbeit zu konzentrieren.",
        "promptDe": "Ersetzen Sie die Konstruktion „Es war sehr schwer, sich auf die Arbeit zu konzentrieren“ durch "
                    "eine Nominalisierung mit „Schwierigkeiten“ (zum Beispiel „Das Konzentrieren …“).",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Das Konzentrieren auf die Arbeit bereitete große Schwierigkeiten.",
            "Sich auf die Arbeit zu konzentrieren bereitete große Schwierigkeiten.",
            "Die Konzentration auf die Arbeit bereitete große Schwierigkeiten.",
        ],
        "requiredWordsDe": ["Schwierigkeiten"],
        "explanationDe": "Nominalisierung: aus „sich konzentrieren“ wird „das Konzentrieren“ oder „die Konzentration“; "
                         "die es-Konstruktion wird zur Nominalphrase mit Verbfügung („bereitete große Schwierigkeiten“).",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_kon1_01",
        "format": "UMFORMUNG",
        "difficultyTier": 4,
        "sourceSentenceDe": "Es ist unmöglich, alle Bewerber persönlich zu prüfen.",
        "promptDe": "Berichten Sie die Aussage in indirekter Rede (Konjunktiv I). Beginnen Sie mit "
                    "„Der Personalchef behauptet, …“. Aussage: „Es ist unmöglich, alle Bewerber persönlich zu prüfen.“",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Der Personalchef behauptet, es sei unmöglich, alle Bewerber persönlich zu prüfen.",
            "Der Personalchef behauptet, dass es unmöglich sei, alle Bewerber persönlich zu prüfen.",
        ],
        "requiredWordsDe": ["sei"],
        "explanationDe": "Indirekte Rede steht im Konjunktiv I: „ist“ wird zu „sei“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_kon2_01",
        "format": "UMFORMUNG",
        "difficultyTier": 3,
        "sourceSentenceDe": "Ich wünschte, der Urlaub würde nie enden.",
        "promptDe": "Ersetzen Sie die Form mit „würde“ durch den echten Konjunktiv II: „Ich wünschte, der Urlaub … nie.“",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Ich wünschte, der Urlaub endete nie.",
            "Ich wünschte, der Urlaub endete niemals.",
        ],
        "requiredWordsDe": ["endete"],
        "explanationDe": "Bei regelmäßigen Verben ersetzt der echte Konjunktiv II die würde-Form: „würde enden“ → „endete“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_pass_01",
        "format": "UMFORMUNG",
        "difficultyTier": 3,
        "sourceSentenceDe": "Die Tatsache, dass der Plan gescheitert ist, kann nicht bestritten werden.",
        "promptDe": "Ersetzen Sie das Passiv „kann nicht bestritten werden“ durch die Passiversatzform mit „sich lassen“.",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Die Tatsache, dass der Plan gescheitert ist, lässt sich nicht bestreiten.",
        ],
        "requiredWordsDe": ["lässt"],
        "explanationDe": "Passiversatz: „kann nicht bestritten werden“ → „lässt sich nicht bestreiten“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_pass_02",
        "format": "UMFORMUNG",
        "difficultyTier": 4,
        "sourceSentenceDe": "Jeder Bewerber sollte die gleichen Chancen erhalten.",
        "promptDe": "Formen Sie den Satz ins Passiv um: aus „erhalten“ wird „geboten werden“.",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Jedem Bewerber sollten die gleichen Chancen geboten werden.",
            "Die gleichen Chancen sollten jedem Bewerber geboten werden.",
        ],
        "requiredWordsDe": ["geboten"],
        "explanationDe": "Passiv: der Akkusativ (die gleichen Chancen) wird zum Nominativ, die Person (jeder Bewerber) "
                         "rückt in den Dativ: „Jedem Bewerber sollten die gleichen Chancen geboten werden.“",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_konn_01",
        "format": "UMFORMUNG",
        "difficultyTier": 2,
        "sourceSentenceDe": "Trotz meiner dringenden Bitte weigerte sich der Vermieter, die Heizung zu reparieren.",
        "promptDe": "Ersetzen Sie „Trotz meiner dringenden Bitte“ durch einen Nebensatz mit „obwohl“.",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Obwohl ich ihn dringend darum bat, weigerte sich der Vermieter, die Heizung zu reparieren.",
            "Der Vermieter weigerte sich, die Heizung zu reparieren, obwohl ich ihn dringend darum bat.",
        ],
        "requiredWordsDe": ["obwohl"],
        "explanationDe": "Aus der Präposition „trotz“ wird der Konzessivsatz mit „obwohl“; das Subjekt "
                         "(„meine Bitte“ → „ich bat“) muss mitgedacht werden.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_konn_02",
        "format": "UMFORMUNG",
        "difficultyTier": 3,
        "sourceSentenceDe": "Wenn du etwas verändern willst, fange bei dir selbst an.",
        "promptDe": "Ersetzen Sie den Konditionalsatz durch einen verallgemeinernden Relativsatz mit „wer“.",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Wer etwas verändern will, fängt bei sich selbst an.",
            "Wer etwas verändern will, fängt bei sich selber an.",
        ],
        "requiredWordsDe": ["wer"],
        "explanationDe": "„Wenn du … willst, fange an“ wird verallgemeinernd: „Wer … will, fängt an“; das Verb "
                         "zieht in die dritte Person („fängt“).",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "schr_reg_01",
        "format": "PRODUKTION",
        "difficultyTier": 2,
        "sourceSentenceDe": "Das Geschäft macht seit Monaten nur noch Verluste.",
        "promptDe": "Formulieren Sie den Satz formell: ersetzen Sie „macht … nur noch Verluste“ "
                    "durch „verzeichnet … Verluste“.",
        "instructionDe": "Schreiben Sie den ganzen Satz. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
        "acceptableAnswersDe": [
            "Das Geschäft verzeichnet seit Monaten nur noch Verluste.",
            "Das Geschäft verzeichnet seit Monaten ausschließlich Verluste.",
        ],
        "requiredWordsDe": ["verzeichnet"],
        "explanationDe": "Register: das umgangssprachliche „Verluste machen“ wird formell zu „Verluste verzeichnen“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
]

# ----------------------------------------------------------------- Sprechen
# VORLESEN: read one sentence aloud; the on-device transcript is scored against
# it. All sentences are original, written for this bank (see header).

VORLESEN = [
    ("spr_vor_01", "Die Aussagekraft der Studie wird von mehreren Forschenden angezweifelt."),
    ("spr_vor_02", "Nachhaltiger Konsum beginnt oft mit kleinen Entscheidungen im Alltag."),
    ("spr_vor_03", "Die Verhandlungen zwischen den beiden Tarifparteien gestalteten sich überraschend schwierig."),
    ("spr_vor_04", "Seine Rede zeichnete sich durch bemerkenswerte Klarheit und Präzision aus."),
    ("spr_vor_05", "Der zuständige Ausschuss hat die vorgeschlagene Änderung einstimmig gebilligt."),
    ("spr_vor_06", "Voraussichtlich wird sich die Lage auf dem Arbeitsmarkt weiter entspannen."),
]

SPRECHEN = [
    {
        "id": item_id,
        "format": "VORLESEN",
        "difficultyTier": 2,
        "referenceTextDe": sentence,
        "instructionDe": "Sprechen Sie deutlich und in normalem Tempo. Die Erkennung läuft auf Ihrem Gerät, "
                         "die Aufnahme verlässt es nicht.",
        "provenanceNote": ORIGINAL_NOTE,
    }
    for item_id, sentence in VORLESEN
] + [
    {
        "id": "spr_ant_01",
        "format": "ANTWORT",
        "difficultyTier": 3,
        "sourceSentenceDe": "Situation: Sie sitzen in einer Besprechung und es ist sehr warm im Raum.",
        "promptDe": "Bitten Sie laut höflich darum, das Fenster zu öffnen. Nutzen Sie „Würde es Ihnen etwas ausmachen, …“.",
        "instructionDe": "Antworten Sie in einem ganzen Satz. Die Erkennung läuft auf Ihrem Gerät.",
        "acceptableAnswersDe": [
            "Würde es Ihnen etwas ausmachen, das Fenster zu öffnen?",
            "Würde es Ihnen etwas ausmachen, wenn Sie das Fenster öffnen würden?",
        ],
        "requiredWordsDe": ["ausmachen"],
        "explanationDe": "Sehr höfliche Bitte mit der festen Wendung „Würde es Ihnen etwas ausmachen, …“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "spr_ant_02",
        "format": "ANTWORT",
        "difficultyTier": 2,
        "sourceSentenceDe": "Situation: Es hat geregnet und Sie haben Ihren Regenschirm zu Hause vergessen.",
        "promptDe": "Sagen Sie laut einen Satz des Bedauerns mit „Schade, dass …“.",
        "instructionDe": "Antworten Sie in einem ganzen Satz. Die Erkennung läuft auf Ihrem Gerät.",
        "acceptableAnswersDe": [
            "Schade, dass ich meinen Regenschirm nicht mitgenommen habe.",
            "Schade, dass ich meinen Regenschirm zu Hause vergessen habe.",
        ],
        "requiredWordsDe": ["Schade"],
        "explanationDe": "Bedauern mit „Schade, dass …“ plus Perfekt: „… nicht mitgenommen habe“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
    {
        "id": "spr_ant_03",
        "format": "ANTWORT",
        "difficultyTier": 4,
        "sourceSentenceDe": "Ein Kollege sagt: „Merkwürdig, dass dieser Fehler nicht in der Dokumentation steht.“",
        "promptDe": "Berichten Sie laut in indirekter Rede (Konjunktiv I). Beginnen Sie mit „Er sagte, …“.",
        "instructionDe": "Antworten Sie in einem ganzen Satz. Die Erkennung läuft auf Ihrem Gerät.",
        "acceptableAnswersDe": [
            "Er sagte, es sei merkwürdig, dass dieser Fehler nicht in der Dokumentation stehe.",
            "Er sagte, dass dieser Fehler nicht in der Dokumentation stehe, das sei merkwürdig.",
        ],
        "requiredWordsDe": ["stehe"],
        "explanationDe": "Indirekte Rede im Konjunktiv I: „steht“ wird zu „stehe“.",
        "provenanceNote": ORIGINAL_NOTE,
    },
]


def validate(items, skill):
    ids = set()
    for it in items:
        assert it["skill"] == skill
        assert it["id"] not in ids, it["id"]
        ids.add(it["id"])
        assert not any(c in it["id"] for c in ";,: "), it["id"]
        # no third-party text anywhere in the bank (integrator rule, 15 Dec 2026)
        blob = json.dumps(it, ensure_ascii=False).lower()
        assert "tatoeba" not in blob and "wikipedia" not in blob and "creativecommons" not in blob, it["id"]
        for ans in it.get("acceptableAnswersDe", []):
            assert len(ans.split()) >= 3, (it["id"], ans)
            for req in it.get("requiredWordsDe", []):
                # every required word must appear (case-insensitively) in every answer
                assert req.lower() in ans.lower(), (it["id"], req, ans)
        if it["format"] == "VORLESEN":
            assert len(it["referenceTextDe"].split()) >= 4, it["id"]


def write(name, items):
    path = os.path.join(ASSETS, name)
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"items": items}, f, ensure_ascii=False, indent=1, sort_keys=True)
        f.write("\n")
    print(f"wrote {path}: {len(items)} items")


def main():
    for it in SCHREIBEN:
        it["skill"] = "SCHREIBEN"
    for it in SPRECHEN:
        it["skill"] = "SPRECHEN"
    validate(SCHREIBEN, "SCHREIBEN")
    validate(SPRECHEN, "SPRECHEN")
    write("c1_placement_schreiben_proto.json", SCHREIBEN)
    write("c1_placement_sprechen_proto.json", SPRECHEN)


if __name__ == "__main__":
    main()
