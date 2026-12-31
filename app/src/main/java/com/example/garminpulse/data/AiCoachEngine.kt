package com.example.garminpulse.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToInt

object AiCoachEngine {

    enum class TrainingFocus(val label: String, val sportType: String) {
        AUTO_READINESS("KI-Optimal (Readiness & Vorbelastung)", "RUNNING"),
        DYNAMIC_CUSTOM("✦ Individuell (aus Textfeld)", "ALL"),
        ACTIVE_RECOVERY("Aktive Regeneration & Mobility", "RUNNING"),
        ZONE2_ENDURANCE("Zone 2 Aerobe Basis", "RUNNING"),
        THRESHOLD_TEMPO("Laktatschwelle (Cruise Intervals)", "RUNNING"),
        VO2MAX_INTERVALS("VO2max 4x4 Intervalle", "RUNNING"),
        CYCLING_SWEETSPOT("Rad: Locker / Sweetspot", "CYCLING"),
    }

    fun generatePersonalizedWorkout(
        todayHealth: DailyHealthSummary,
        history: List<DailyHealthSummary>,
        recentActivities: List<GarminActivity>,
        focus: TrainingFocus = TrainingFocus.AUTO_READINESS,
        customGoalNote: String = "",
        thresholdOverrideSecKm: Int = 0,
    ): StructuredWorkout {
        val todayDate = runCatching { LocalDate.parse(todayHealth.date) }.getOrDefault(LocalDate.now())
        val avg30Rhr = history.take(30).map { it.restingHeartRate }.average().takeIf { !it.isNaN() } ?: 46.0
        val rhrDelta = todayHealth.restingHeartRate - avg30Rhr.roundToInt()
        val hrvDelta = todayHealth.hrvNightlyAvg - todayHealth.hrvWeeklyAvg

        // Inspect workouts in the last 48 hours (today & yesterday)
        val last48hActivities = recentActivities.filter { act ->
            runCatching {
                val actDate = LocalDate.parse(act.date)
                val daysBetween = ChronoUnit.DAYS.between(actDate, todayDate)
                daysBetween in 0..2
            }.getOrDefault(false)
        }

        val hardestRecentAct = last48hActivities.maxByOrNull {
            (it.aerobicTrainingEffect * 50f) + it.trainingLoad
        } ?: recentActivities.firstOrNull()

        val recentMaxAeroTe = last48hActivities.maxOfOrNull { it.aerobicTrainingEffect } ?: 0f
        val recentMaxLoad = last48hActivities.maxOfOrNull { it.trainingLoad } ?: 0
        val recentZone5Mins = last48hActivities.maxOfOrNull { it.hrZoneMinutes.getOrElse(4) { 0 } } ?: 0

        val isPostSevereOverreaching = recentMaxAeroTe >= 4.4f || recentMaxLoad >= 200 || recentZone5Mins >= 15
        val isPostHardSession = recentMaxAeroTe >= 3.7f || recentMaxLoad >= 145
        val isHrvCritical = todayHealth.hrvStatus.uppercase() in setOf("LOW", "POOR")
        val isHrvUnbalanced = todayHealth.hrvStatus.uppercase() == "UNBALANCED"
        val isRecoveryNeeded = isPostSevereOverreaching || todayHealth.trainingReadinessScore < 55 || todayHealth.estimatedRecoveryHours >= 24 || isHrvCritical || (isHrvUnbalanced && (todayHealth.trainingReadinessScore < 68 || todayHealth.estimatedRecoveryHours >= 12))

        // Decide effective focus if AUTO_READINESS is selected
        val effectiveFocus = if (focus != TrainingFocus.AUTO_READINESS) {
            focus
        } else {
            when {
                isRecoveryNeeded -> TrainingFocus.ACTIVE_RECOVERY
                isPostHardSession -> TrainingFocus.ZONE2_ENDURANCE
                isHrvUnbalanced -> TrainingFocus.ZONE2_ENDURANCE
                todayHealth.trainingReadinessScore >= 82 && hrvDelta >= -1 -> TrainingFocus.VO2MAX_INTERVALS
                todayHealth.trainingReadinessScore >= 68 -> TrainingFocus.THRESHOLD_TEMPO
                else -> TrainingFocus.ZONE2_ENDURANCE
            }
        }

        val hrvStatusDisplay = if (todayHealth.hrvWeeklyAvg > 0) todayHealth.hrvWeeklyAvg else todayHealth.hrvNightlyAvg
        val readinessSummary = buildString {
            append("Readiness ${todayHealth.trainingReadinessScore}/100 • ")
            if (hardestRecentAct != null) {
                append("Vorbelastung: „${hardestRecentAct.name}“ (TE ${hardestRecentAct.aerobicTrainingEffect} • Load ${hardestRecentAct.trainingLoad}) • ")
            }
            append("HRV-Status $hrvStatusDisplay ms (${todayHealth.hrvStatus}) • ")
            append("Ruhepuls ${todayHealth.restingHeartRate} bpm")
        }

        val overreachingWarning = if (isPostSevereOverreaching && effectiveFocus != TrainingFocus.ACTIVE_RECOVERY) {
            "⚠️ WARNUNG: Du hattest kürzlich „${hardestRecentAct?.name ?: "ein hartes Workout"}“ mit Training Effect $recentMaxAeroTe " +
                "(Load $recentMaxLoad, $recentZone5Mins Min in Zone 5)! Ein intensives Training heute birgt hohes Überlastungsrisiko – " +
                "der Coach rät dringend zu „Aktive Regeneration“! "
        } else {
            ""
        }

        val customGoalSuffix = if (customGoalNote.isNotBlank()) {
            " Dein Hinweis (\"${customGoalNote.trim()}\") wurde berücksichtigt."
        } else {
            ""
        }

        val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val todayStr = LocalDate.now().toString()

        val (z1Min, z1Max) = getGarminHrZoneRange(1, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z2Min, z2Max) = getGarminHrZoneRange(2, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z3Min, z3Max) = getGarminHrZoneRange(3, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z4Min, z4Max) = getGarminHrZoneRange(4, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z5Min, z5Max) = getGarminHrZoneRange(5, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)
        val p1 = paceZones.rangeForZone(1)
        val p2 = paceZones.rangeForZone(2)
        val p3 = paceZones.rangeForZone(3)
        val p4 = paceZones.rangeForZone(4)
        val p5 = paceZones.rangeForZone(5)

        val rawWorkout = when (effectiveFocus) {
            TrainingFocus.ACTIVE_RECOVERY, TrainingFocus.AUTO_READINESS -> {
                val specificReason = if (isPostSevereOverreaching && hardestRecentAct != null) {
                    "STOPP FÜR INTENSITÄT HEUTE: Dein letztes Training „${hardestRecentAct.name}“ (${hardestRecentAct.date}) hatte einen " +
                        "aeroben Training Effect von ${hardestRecentAct.aerobicTrainingEffect} (Overreaching!), eine enorme Trainingslast von ${hardestRecentAct.trainingLoad} " +
                        "und ${hardestRecentAct.hrZoneMinutes.getOrElse(4) { 0 }} Minuten in Herzfrequenzzone 5. " +
                        "Auch wenn Schlaf (${todayHealth.sleepScore}) und Ruhepuls (${todayHealth.restingHeartRate} bpm) solide aussehen, " +
                        "benötigen Muskulatur, Sehnen und autonomes Nervensystem nach einem TE 5.0 zwingend Erholung. " +
                        "Heute maximal 28 Min ultraleichtes Auslockern in Zone 1 (<$z1Max bpm) oder kompletter Ruhetag!$customGoalSuffix"
                } else {
                    "Deine aktuellen Biomarker und Vorbelastung sprechen heute klar für aktive Regeneration in Zone 1. " +
                        "Diese ganz lockere 28-Minuten-Einheit fördert die kapillare Durchblutung und den Laktat-/Stoffwechselabbau, " +
                        "ohne neuen Trainingsstress zu erzeugen.$customGoalSuffix"
                }

                StructuredWorkout(
                    id = "wkt-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = todayStr,
                    title = "Aktive Regeneration & Flush",
                    sportType = "RUNNING",
                    focusCategory = "Regeneration (Zone 1)",
                    readinessAssessment = readinessSummary,
                    coachReasoning = specificReason,
                    estimatedTrainingLoad = 28,
                    estimatedDurationMinutes = 28,
                    steps = listOf(
                        WorkoutStep(1, "WARMUP", "Lockeres Gehen & Mobilisieren", 5 * 60, 1, z1Min, z1Max, "Gehen / Mobility", "Gelenke sanft durchbewegen, kein Laufstress"),
                        WorkoutStep(2, "MAIN", "Recovery Flush Jog (Strikt Z1!)", 18 * 60, 1, z1Min, z1Max, p1, "STRIKT unter $z1Max bpm bleiben! Bei Pulsanstieg kurz gehen"),
                        WorkoutStep(3, "COOLDOWN", "Ausgehen & Stretching", 5 * 60, 1, z1Min, z1Max, "Locker", "Waden, Beinbeuger & Hüftbeuger sanft dehnen")
                    )
                )
            }

            TrainingFocus.ZONE2_ENDURANCE -> StructuredWorkout(
                id = "wkt-${UUID.randomUUID().toString().take(8)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "Zone 2 Dauerlauf",
                sportType = "RUNNING",
                focusCategory = "Aerobe Basis (Zone 2)",
                readinessAssessment = readinessSummary,
                coachReasoning = overreachingWarning +
                    "Nach deiner Vorbelastung (${hardestRecentAct?.name ?: "Workout"}) ist ein kontrollierter, " +
                    "rein aerober Zone-2-Lauf ($z2Min–$z2Max bpm, ca. $p2) ideal, um das Grundlagen-Volumen ohne Laktatakkumulation zu stützen.$customGoalSuffix",
                estimatedTrainingLoad = 78,
                estimatedDurationMinutes = 48,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Sanftes Einlaufen", 8 * 60, 1, z1Min, z1Max, p1, "Ganz entspannt starten"),
                    WorkoutStep(2, "MAIN", "Konstante Zone 2 Basis", 33 * 60, 2, z2Min, z2Max, p2, "Strikt unter $z2Max bpm bleiben! Reines Nasen-/Gesprächstempo"),
                    WorkoutStep(3, "COOLDOWN", "Auslaufen & Lockern", 7 * 60, 1, z1Min, z1Max, p1, "Entspannt ausrollen")
                )
            )

            TrainingFocus.VO2MAX_INTERVALS -> StructuredWorkout(
                id = "wkt-${UUID.randomUUID().toString().take(8)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "VO2max 4x4' Intervalle",
                sportType = "RUNNING",
                focusCategory = "VO2max (Zone 5)",
                readinessAssessment = readinessSummary,
                coachReasoning = overreachingWarning +
                    "4x4 Minuten in Zone 5 ($p5) maximieren dein Schlagvolumen und deine maximale Sauerstoffaufnahme.$customGoalSuffix",
                estimatedTrainingLoad = 148,
                estimatedDurationMinutes = 52,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Einlaufen & Lauf-ABC", 12 * 60, 2, z2Min, z2Max, p2, "Locker einrollen + 3x 60m Steigerung"),
                    WorkoutStep(2, "INTERVAL", "Intervall 1/4 (VO2max)", 4 * 60, 5, z5Min, z5Max, p5, "Hohe Schrittfrequenz, gleichmäßig"),
                    WorkoutStep(3, "RECOVERY", "Trabpause 1/4", 3 * 60, 2, z2Min, z2Max, p1, "Puls unter $z2Max bpm senken"),
                    WorkoutStep(4, "INTERVAL", "Intervall 2/4 (VO2max)", 4 * 60, 5, z5Min, z5Max, p5, "Saubere Laufökonomie halten"),
                    WorkoutStep(5, "RECOVERY", "Trabpause 2/4", 3 * 60, 2, z2Min, z2Max, p1, "Tief durchatmen"),
                    WorkoutStep(6, "INTERVAL", "Intervall 3/4 (VO2max)", 4 * 60, 5, z5Min, z5Max, p5, "Fokus auf Abdruck & Armarbeit"),
                    WorkoutStep(7, "RECOVERY", "Trabpause 3/4", 3 * 60, 2, z2Min, z2Max, p1, "Lockere Schultern"),
                    WorkoutStep(8, "INTERVAL", "Intervall 4/4 (VO2max)", 4 * 60, 5, z5Min, z5Max, p5, "Kontrolliertes letztes Intervall"),
                    WorkoutStep(9, "RECOVERY", "Erholungstrab", 3 * 60, 1, z1Min, z1Max, p1, "Kontrolliert herunterfahren"),
                    WorkoutStep(10, "COOLDOWN", "Auslaufen", 12 * 60, 1, z1Min, z1Max, p1, "Entspanntes Auslaufen in Zone 1")
                )
            )

            TrainingFocus.THRESHOLD_TEMPO -> StructuredWorkout(
                id = "wkt-${UUID.randomUUID().toString().take(8)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "3x8' Schwellenintervalle",
                sportType = "RUNNING",
                focusCategory = "Laktatschwelle (Zone 4)",
                readinessAssessment = readinessSummary,
                coachReasoning = overreachingWarning +
                    "3x 8 Minuten knapp unter deiner anaeroben Schwelle (Zone 4, ca. $p4) zur Verbesserung der Laktat-Clearance.$customGoalSuffix",
                estimatedTrainingLoad = 128,
                estimatedDurationMinutes = 50,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Warm-up Progressiv", 10 * 60, 2, z2Min, z2Max, p2, "Locker von Z1 in Z2 steigern"),
                    WorkoutStep(2, "INTERVAL", "Schwelle Block 1/3", 8 * 60, 4, z4Min, z4Max, p4, "Kontrolliert hart (RPE 7-8/10)"),
                    WorkoutStep(3, "RECOVERY", "Lockerer Trab 1", 2 * 60, 2, z2Min, z2Max, p1, "Kurze aktive Pause"),
                    WorkoutStep(4, "INTERVAL", "Schwelle Block 2/3", 8 * 60, 4, z4Min, z4Max, p4, "Konstante Pace halten"),
                    WorkoutStep(5, "RECOVERY", "Lockerer Trab 2", 2 * 60, 2, z2Min, z2Max, p1, "Ruhige Atmung"),
                    WorkoutStep(6, "INTERVAL", "Schwelle Block 3/3", 8 * 60, 4, z4Min, z4Max, p4, "Sauberer Rhythmus bis zum Schluss"),
                    WorkoutStep(7, "COOLDOWN", "Cool-down Zone 1-2", 12 * 60, 1, z1Min, z1Max, p1, "Auslaufen zur Laktat-Verwertung")
                )
            )

            TrainingFocus.CYCLING_SWEETSPOT -> StructuredWorkout(
                id = "wkt-${UUID.randomUUID().toString().take(8)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "Lockeres Aero-Spinning",
                sportType = "CYCLING",
                focusCategory = "Radtraining (Zone 1-2)",
                readinessAssessment = readinessSummary,
                coachReasoning = overreachingWarning +
                    "Gelenkschonende Einheit ohne exzentrischen Lauf-Impact – ideal nach intensiven Lauftagen.$customGoalSuffix",
                estimatedTrainingLoad = 58,
                estimatedDurationMinutes = 45,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Einrollen (90+ rpm)", 10 * 60, 1, 105, 122, "140 - 165 W", "Hohe Trittfrequenz ohne Widerstand"),
                    WorkoutStep(2, "MAIN", "Aero-Spin Zone 2", 25 * 60, 2, 122, 138, "175 - 205 W", "Runder Tritt (90 rpm), Beine durchbluten"),
                    WorkoutStep(3, "COOLDOWN", "Cool-down Spin", 10 * 60, 1, 100, 118, "120 - 140 W", "Beine locker ausschütteln")
                )
            )

            TrainingFocus.DYNAMIC_CUSTOM -> {
                val lowerNote = customGoalNote.lowercase()
                val isBackOrRehab = "bandscheibe" in lowerNote || "rücken" in lowerNote || "reha" in lowerNote || "wirbel" in lowerNote
                val isCycling = "rad" in lowerNote || "bike" in lowerNote || "cycling" in lowerNote

                if (isCycling) {
                    StructuredWorkout(
                        id = "wkt-${UUID.randomUUID().toString().take(8)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Individuell: Schonendes Radtraining",
                        sportType = "CYCLING",
                        focusCategory = "Low-Impact Rad",
                        readinessAssessment = readinessSummary,
                        coachReasoning = "Basierend auf deiner Eingabe (\"${customGoalNote.trim()}\") wurde ein gelenkschonendes Radtraining gewählt.$customGoalSuffix",
                        estimatedTrainingLoad = 45,
                        estimatedDurationMinutes = 40,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Locker Einrollen (90 rpm)", 8 * 60, 1, 100, 120, "130-150 W", "Sehr leichter Widerstand, hohe Kadenz"),
                            WorkoutStep(2, "MAIN", "Zone 2 Grundlagen-Spin", 24 * 60, 2, 120, 138, "160-190 W", "Gleichmäßiger runder Tritt"),
                            WorkoutStep(3, "COOLDOWN", "Ausrollen", 8 * 60, 1, 95, 115, "110-130 W", "Beine ausschütteln")
                        )
                    )
                } else if (isBackOrRehab) {
                    StructuredWorkout(
                        id = "wkt-${UUID.randomUUID().toString().take(8)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Individuell: LWS & Reha Run/Walk",
                        sportType = "RUNNING",
                        focusCategory = "Reha Run/Walk (Zone 1)",
                        readinessAssessment = readinessSummary,
                        coachReasoning = "Basierend auf deiner Notiz (\"${customGoalNote.trim()}\") schützt diese Einheit deine Wirbelsäule durch geplante Gehintervalle und hohe Schrittfrequenz.$customGoalSuffix",
                        estimatedTrainingLoad = 32,
                        estimatedDurationMinutes = 28,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Aufrechtes Gehen & Rumpfaktivierung", 6 * 60, 1, 90, 110, "Flottes Gehen", "Aufrechte Haltung, Becken stabil"),
                            WorkoutStep(2, "INTERVAL", "Sanfter Trab (Kadenz >175)", 4 * 60, 2, z2Min, z2Max, p1, "Kurze Schritte, leiser Fußaufsatz"),
                            WorkoutStep(3, "RECOVERY", "Gehpause (Rücken entlasten)", 1 * 60, 1, z1Min, z1Max, "Gehen", "Tief durchatmen"),
                            WorkoutStep(4, "INTERVAL", "Sanfter Trab (Zone 2)", 4 * 60, 2, z2Min, z2Max, p2, "Aufrechte Wirbelsäule"),
                            WorkoutStep(5, "RECOVERY", "Gehpause (Locker)", 1 * 60, 1, z1Min, z1Max, "Gehen", "Schultern kreisen"),
                            WorkoutStep(6, "INTERVAL", "Sanfter Trab (Ausrollen)", 4 * 60, 2, z2Min, z2Max, p2, "Gleichmäßiger Rhythmus"),
                            WorkoutStep(7, "COOLDOWN", "Ausgehen & sanfte Dehnung", 8 * 60, 1, z1Min, z1Max, "Gehen", "Waden & Hüftbeuger sanft dehnen")
                        )
                    )
                } else {
                    StructuredWorkout(
                        id = "wkt-${UUID.randomUUID().toString().take(8)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Individuelles Training",
                        sportType = "RUNNING",
                        focusCategory = "Individuell (Zone 2)",
                        readinessAssessment = readinessSummary,
                        coachReasoning = "Angepasst an deine Notiz: \"${customGoalNote.trim()}\".$customGoalSuffix",
                        estimatedTrainingLoad = 55,
                        estimatedDurationMinutes = 35,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Einlaufen", 8 * 60, 1, z1Min, z1Max, p1, "Locker einrollen"),
                            WorkoutStep(2, "MAIN", "Kontrollierte Belastung", 20 * 60, 2, z2Min, z2Max, p2, "Wohlfühltempo"),
                            WorkoutStep(3, "COOLDOWN", "Auslaufen", 7 * 60, 1, z1Min, z1Max, p1, "Entspannt auslaufen")
                        )
                    )
                }
            }
        }
        return rawWorkout.alignWithGarminHrZones(todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
    }

    private fun cyclingHrRange(zone: Int, floors: List<Int>, maxHr: Int): Pair<Int, Int> {
        val (rMin, rMax) = getGarminHrZoneRange(zone, floors, maxHr)
        val offset = 5 // Physiologischer Rad-HF-Offset ggü. Laufen (-5 bpm)
        return (rMin - offset).coerceAtLeast(85) to (rMax - offset).coerceAtLeast(95)
    }

    fun generateDailySuggestions(
        todayHealth: DailyHealthSummary,
        history: List<DailyHealthSummary>,
        recentActivities: List<GarminActivity>,
        customGoalNote: String = "",
        thresholdOverrideSecKm: Int = 0,
    ): List<StructuredWorkout> = generateDailySuggestionsForSport(
        sport = DailySuggestionSport.RUNNING,
        todayHealth = todayHealth,
        history = history,
        recentActivities = recentActivities,
        customGoalNote = customGoalNote,
        thresholdOverrideSecKm = thresholdOverrideSecKm,
    )

    fun generateDailySuggestionsForSport(
        sport: DailySuggestionSport,
        todayHealth: DailyHealthSummary,
        history: List<DailyHealthSummary>,
        recentActivities: List<GarminActivity>,
        customGoalNote: String = "",
        thresholdOverrideSecKm: Int = 0,
    ): List<StructuredWorkout> {
        val primary = generatePersonalizedWorkout(
            todayHealth = todayHealth,
            history = history,
            recentActivities = recentActivities,
            focus = TrainingFocus.AUTO_READINESS,
            customGoalNote = customGoalNote,
            thresholdOverrideSecKm = thresholdOverrideSecKm,
        )

        val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val todayStr = LocalDate.now().toString()

        val todayDate = runCatching { LocalDate.parse(todayHealth.date) }.getOrDefault(LocalDate.now())
        val last48hActivities = recentActivities.filter { act ->
            runCatching {
                val actDate = LocalDate.parse(act.date)
                ChronoUnit.DAYS.between(actDate, todayDate) in 0..2
            }.getOrDefault(false)
        }
        val recentMaxAeroTe = last48hActivities.maxOfOrNull { it.aerobicTrainingEffect } ?: 0f
        val recentMaxLoad = last48hActivities.maxOfOrNull { it.trainingLoad } ?: 0
        val recentZone5Mins = last48hActivities.maxOfOrNull { it.hrZoneMinutes.getOrElse(4) { 0 } } ?: 0
        val isPostSevereOverreaching = recentMaxAeroTe >= 4.4f || recentMaxLoad >= 200 || recentZone5Mins >= 15
        val isHrvCritical = todayHealth.hrvStatus.uppercase() in setOf("LOW", "POOR")
        val isHrvUnbalanced = todayHealth.hrvStatus.uppercase() == "UNBALANCED"
        val isRecoveryNeeded = isPostSevereOverreaching || todayHealth.trainingReadinessScore < 55 || todayHealth.estimatedRecoveryHours >= 24 || isHrvCritical || (isHrvUnbalanced && (todayHealth.trainingReadinessScore < 68 || todayHealth.estimatedRecoveryHours >= 12))

        val (z1Min, z1Max) = getGarminHrZoneRange(1, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z2Min, z2Max) = getGarminHrZoneRange(2, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z3Min, z3Max) = getGarminHrZoneRange(3, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        val (z4Min, z4Max) = getGarminHrZoneRange(4, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)

        if (sport == DailySuggestionSport.STRENGTH) {
            fun makeStrength(
                idx: Int,
                title: String,
                focusCategory: String,
                template: ManualWorkoutTemplate,
                rounds: Int,
                load: Int,
                reasoning: String,
            ): StructuredWorkout {
                val steps = buildDetailedStrengthSteps(
                    template = template,
                    rounds = rounds,
                    floors = todayHealth.hrZoneFloors,
                    maxHr = todayHealth.maxHrConfigured,
                )
                val actualMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                return StructuredWorkout(
                    id = "sug-str-$idx-${UUID.randomUUID().toString().take(6)}",
                    createdAt = nowStr,
                    targetDate = todayStr,
                    title = title,
                    sportType = "STRENGTH_TRAINING",
                    focusCategory = focusCategory,
                    readinessAssessment = primary.readinessAssessment,
                    coachReasoning = reasoning,
                    estimatedTrainingLoad = load,
                    estimatedDurationMinutes = actualMin,
                    steps = steps,
                )
            }

            return if (isRecoveryNeeded) {
                listOf(
                    makeStrength(
                        idx = 1,
                        title = "Mobility & Hüft-Stabilität",
                        focusCategory = "Kraft · Mobility",
                        template = ManualWorkoutTemplate.STRENGTH_MOBILITY,
                        rounds = 2,
                        load = 20,
                        reasoning = "Sanfte Mobilisation für Hüfte, Brustwirbelsäule und Fußkontrolle – ideal als aktive Regeneration ohne Ermüdung.",
                    ),
                    makeStrength(
                        idx = 2,
                        title = "Core & LWS-Stabilität (Leicht)",
                        focusCategory = "Kraft · Core",
                        template = ManualWorkoutTemplate.STRENGTH_CORE,
                        rounds = 2,
                        load = 22,
                        reasoning = "Zwei kontrollierte Runden für tiefe Rumpf- und LWS-Stabilität – gelenkschonend und ohne hohe Herz-Kreislauf-Last.",
                    ),
                    makeStrength(
                        idx = 3,
                        title = "Beinkraft & Stabilität (Leicht)",
                        focusCategory = "Kraft · Beine",
                        template = ManualWorkoutTemplate.STRENGTH_LEGS,
                        rounds = 2,
                        load = 28,
                        reasoning = "Dosierte einbeinige Kraft- und Sehnenarbeit (2 Runden) – nur wählen, wenn sich die Beine frisch anfühlen.",
                    ),
                )
            } else {
                listOf(
                    makeStrength(
                        idx = 1,
                        title = "Core & LWS-Stabilität",
                        focusCategory = "Kraft · Core",
                        template = ManualWorkoutTemplate.STRENGTH_CORE,
                        rounds = 3,
                        load = 30,
                        reasoning = "Kräftigt die tiefe Rumpfmuskulatur, stabilisiert Becken und Lendenwirbelsäule und unterstützt eine ökonomische Haltung.",
                    ),
                    makeStrength(
                        idx = 2,
                        title = "Beinkraft & Lauf-/Rad-Stabilität",
                        focusCategory = "Kraft · Beine",
                        template = ManualWorkoutTemplate.STRENGTH_LEGS,
                        rounds = 3,
                        load = 38,
                        reasoning = "Einbeinige Kraft- und Achillessehnen-Routine (Split Squats, Single-Leg RDL, Wadenheben & Clamshells) für mehr Vortrieb und Verletzungsprophylaxe.",
                    ),
                    makeStrength(
                        idx = 3,
                        title = "Mobility & Hüft-Stabilität",
                        focusCategory = "Kraft · Mobility",
                        template = ManualWorkoutTemplate.STRENGTH_MOBILITY,
                        rounds = 2,
                        load = 20,
                        reasoning = "Löst feste Hüftbeuger, verbessert die BWS-Rotation und aktiviert Adduktoren sowie Fußgewölbe.",
                    ),
                )
            }
        }

        if (sport == DailySuggestionSport.CYCLING) {
            val (c1Min, c1Max) = cyclingHrRange(1, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
            val (c2Min, c2Max) = cyclingHrRange(2, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
            val (c3Min, c3Max) = cyclingHrRange(3, todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)

            // Wichtig: KEIN alignWithGarminHrZones() auf Rad-Workouts anwenden, damit der -5 bpm Offset erhalten bleibt!
            return if (isRecoveryNeeded) {
                listOf(
                    StructuredWorkout(
                        id = "sug-bike-1-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rennrad Coffee Ride (Z1)",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Erholung (Zone 1)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "Schonende aktive Regeneration ohne Lauf-Impact: lockeres Pedalieren in Zone 1 ($c1Min–$c1Max bpm, inkl. −5 bpm Rad-Offset) fördert die Durchblutung.",
                        estimatedTrainingLoad = 28,
                        estimatedDurationMinutes = 40,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Einrollen (90+ rpm)", 8 * 60, 1, c1Min, c1Max, "90+ rpm sehr leicht", "Gelenkschonend anfahren"),
                            WorkoutStep(2, "MAIN", "Lockeres Kurbeln Z1", 24 * 60, 1, c1Min, c1Max, "85–90 rpm locker", "Puls strikt in Zone 1 ($c1Min–$c1Max bpm) halten"),
                            WorkoutStep(3, "COOLDOWN", "Ausrollen", 8 * 60, 1, c1Min, c1Max, "Locker rollen", "Beine sanft ausschütteln"),
                        ),
                    ),
                    StructuredWorkout(
                        id = "sug-bike-2-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rennrad Kadenz-Spin",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Kadenz (Zone 1-2)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "Hohe Trittfrequenz bei sehr geringem Widerstand lockert die Muskulatur nach Vorbelastung und schult den runden Tritt (Rad-HF −5 bpm).",
                        estimatedTrainingLoad = 40,
                        estimatedDurationMinutes = 45,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Einrollen", 8 * 60, 1, c1Min, c1Max, "88–92 rpm locker", "Locker starten"),
                            WorkoutStep(2, "INTERVAL", "Kadenz-Spin 1/4", 2 * 60, 2, c2Min, c2Max, "98–102 rpm rund", "Geringer Widerstand, ruhig sitzen"),
                            WorkoutStep(3, "RECOVERY", "Locker rollen", 3 * 60, 1, c1Min, c1Max, "85 rpm locker", "Erholen"),
                            WorkoutStep(4, "INTERVAL", "Kadenz-Spin 2/4", 2 * 60, 2, c2Min, c2Max, "98–102 rpm rund", "Gleichmäßig kreiseln"),
                            WorkoutStep(5, "RECOVERY", "Locker rollen", 3 * 60, 1, c1Min, c1Max, "85 rpm locker", "Erholen"),
                            WorkoutStep(6, "INTERVAL", "Kadenz-Spin 3/4", 2 * 60, 2, c2Min, c2Max, "98–102 rpm rund", "Kein Hüpfen im Sattel"),
                            WorkoutStep(7, "RECOVERY", "Locker rollen", 3 * 60, 1, c1Min, c1Max, "85 rpm locker", "Erholen"),
                            WorkoutStep(8, "INTERVAL", "Kadenz-Spin 4/4", 2 * 60, 2, c2Min, c2Max, "98–102 rpm rund", "Saubere Ansteuerung"),
                            WorkoutStep(9, "MAIN", "Lockeres Weiterrollen", 13 * 60, 1, c1Min, c1Max, "85–90 rpm locker", "Entspannt in Zone 1–2"),
                            WorkoutStep(10, "COOLDOWN", "Ausfahren", 7 * 60, 1, c1Min, c1Max, "Locker rollen", "Beine ausschütteln"),
                        ),
                    ),
                    StructuredWorkout(
                        id = "sug-bike-3-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rennrad GA1 Ausfahrt (Kurz)",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Grundlagen (Zone 2)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "Kompakte aerobe Grundlageneinheit auf dem Rad ($c2Min–$c2Max bpm, −5 bpm Offset) – nur wenn sich die Beine locker anfühlen.",
                        estimatedTrainingLoad = 52,
                        estimatedDurationMinutes = 60,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Locker einfahren", 10 * 60, 1, c1Min, c1Max, "90 rpm locker", "Puls sanft hochfahren"),
                            WorkoutStep(2, "MAIN", "GA1 Basis", 40 * 60, 2, c2Min, c2Max, "85–95 rpm GA1", "Konstant in Zone 2 ($c2Min–$c2Max bpm)"),
                            WorkoutStep(3, "COOLDOWN", "Ausfahren", 10 * 60, 1, c1Min, c1Max, "Locker rollen", "Entspannt ausrollen"),
                        ),
                    ),
                )
            } else {
                listOf(
                    StructuredWorkout(
                        id = "sug-bike-1-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rennrad GA1 Ausfahrt",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Grundlagen (Zone 2)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "Solides aerobes Grundlagenvolumen ohne Stoßbelastung auf Gelenke und Rücken. Die Ziel-HF ($c2Min–$c2Max bpm) enthält den physiologischen −5 bpm Rad-Offset.",
                        estimatedTrainingLoad = 64,
                        estimatedDurationMinutes = 75,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Locker einfahren", 10 * 60, 1, c1Min, c1Max, "90–95 rpm locker", "Runder Tritt, Rad-HF inkl. −5 bpm Offset"),
                            WorkoutStep(2, "MAIN", "Rennrad GA1 Basis", 55 * 60, 2, c2Min, c2Max, "85–95 rpm GA1", "Gleichmäßige aerobe Ausfahrt ($c2Min–$c2Max bpm)"),
                            WorkoutStep(3, "COOLDOWN", "Ausfahren", 10 * 60, 1, c1Min, c1Max, "Locker rollen", "Puls senken & Beine lockern"),
                        ),
                    ),
                    StructuredWorkout(
                        id = "sug-bike-2-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rennrad Kadenz-Spiel (4×3m)",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Kadenz (Zone 2)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "4×3 Min. hohe Trittfrequenz (100 rpm) verbessern die neuromuskuläre Ansteuerung und lockern die Laufmuskulatur (Rad-HF −5 bpm).",
                        estimatedTrainingLoad = 55,
                        estimatedDurationMinutes = 60,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Einfahren", 10 * 60, 1, c1Min, c1Max, "90 rpm locker", "Locker aufwärmen"),
                            WorkoutStep(2, "MAIN", "GA1 Einrollen", 25 * 60, 2, c2Min, c2Max, "85–90 rpm GA1", "Grundlagenausdauer ($c2Min–$c2Max bpm)"),
                            WorkoutStep(3, "INTERVAL", "Frequenz 1/4", 3 * 60, 2, c2Min, c2Max, "98–105 rpm rund", "Hohe Kadenz ohne Hüpfen"),
                            WorkoutStep(4, "RECOVERY", "Normal treten", 1 * 60, 1, c1Min, c1Max, "85 rpm locker", "Durchatmen"),
                            WorkoutStep(5, "INTERVAL", "Frequenz 2/4", 3 * 60, 2, c2Min, c2Max, "98–105 rpm rund", "Runder Tritt"),
                            WorkoutStep(6, "RECOVERY", "Normal treten", 1 * 60, 1, c1Min, c1Max, "85 rpm locker", "Durchatmen"),
                            WorkoutStep(7, "INTERVAL", "Frequenz 3/4", 3 * 60, 2, c2Min, c2Max, "98–105 rpm rund", "Lockere Schultern"),
                            WorkoutStep(8, "RECOVERY", "Normal treten", 1 * 60, 1, c1Min, c1Max, "85 rpm locker", "Durchatmen"),
                            WorkoutStep(9, "INTERVAL", "Frequenz 4/4", 3 * 60, 2, c2Min, c2Max, "98–105 rpm rund", "Letzte Frequenzspitze"),
                            WorkoutStep(10, "COOLDOWN", "Ausfahren", 10 * 60, 1, c1Min, c1Max, "Locker rollen", "Entspannt ausrollen"),
                        ),
                    ),
                    StructuredWorkout(
                        id = "sug-bike-3-${UUID.randomUUID().toString().take(6)}",
                        createdAt = nowStr,
                        targetDate = todayStr,
                        title = "Rad Sweet-Spot 2×10m",
                        sportType = "CYCLING",
                        focusCategory = "Rad · Sweet-Spot (Zone 3)",
                        readinessAssessment = primary.readinessAssessment,
                        coachReasoning = "Sehr effektiver aerober Druckreiz ohne die Stoßbelastung eines Tempolaufs. Ziel-HF in den Blöcken: $c3Min–$c3Max bpm (inkl. −5 bpm Rad-Offset).",
                        estimatedTrainingLoad = 76,
                        estimatedDurationMinutes = 70,
                        steps = listOf(
                            WorkoutStep(1, "WARMUP", "Einfahren", 10 * 60, 1, c1Min, c1Max, "90 rpm locker", "Ruhig aufwärmen"),
                            WorkoutStep(2, "MAIN", "GA1 Basis", 25 * 60, 2, c2Min, c2Max, "85–95 rpm GA1", "Aerob einrollen ($c2Min–$c2Max bpm)"),
                            WorkoutStep(3, "INTERVAL", "Sweet-Spot 1/2", 10 * 60, 3, c3Min, c3Max, "85–90 rpm zügig", "Oberes Z3/Tempo ($c3Min–$c3Max bpm)"),
                            WorkoutStep(4, "RECOVERY", "Locker rollen", 5 * 60, 1, c1Min, c1Max, "90 rpm locker", "Aktiv erholen"),
                            WorkoutStep(5, "INTERVAL", "Sweet-Spot 2/2", 10 * 60, 3, c3Min, c3Max, "85–90 rpm zügig", "Gleichmäßiger Druck"),
                            WorkoutStep(6, "COOLDOWN", "Ausfahren", 10 * 60, 1, c1Min, c1Max, "Locker rollen", "Puls senken"),
                        ),
                    ),
                )
            }
        }

        val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)
        val p1 = paceZones.rangeForZone(1)
        val p2 = paceZones.rangeForZone(2)
        val p3 = paceZones.rangeForZone(3)
        val p4 = paceZones.rangeForZone(4)

        val (second, third) = if (isRecoveryNeeded) {
            val recoveryWalk = StructuredWorkout(
                id = "sug-2-${UUID.randomUUID().toString().take(6)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "Regeneratives Gehen & Mobility",
                sportType = "RUNNING",
                focusCategory = "Gehen & Mobility (Zone 1)",
                readinessAssessment = primary.readinessAssessment,
                coachReasoning = "Sanfteste aktive Erholung bei niedriger Bereitschaft oder unausgewogener HRV: flottes Spazierengehen kombiniert mit Gelenkmobilisation senkt Stress, ohne neue Ermüdung aufzubauen.",
                estimatedTrainingLoad = 18,
                estimatedDurationMinutes = 30,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Mobilisation & Kreisen", 6 * 60, 1, z1Min, z1Max, "Mobility", "Sprunggelenke, Hüfte & Brustwirbelsäule lockern"),
                    WorkoutStep(2, "MAIN", "Lockeres Gehen Z1", 18 * 60, 1, z1Min, z1Max, "Flottes Gehen", "Ruhig atmen, idealerweise draußen an der frischen Luft"),
                    WorkoutStep(3, "COOLDOWN", "Sanftes Dehnen", 6 * 60, 1, z1Min, z1Max, "Stretching", "Waden, Oberschenkel & Hüftbeuger locker dehnen")
                )
            )
            val shortEasyRun = StructuredWorkout(
                id = "sug-3-${UUID.randomUUID().toString().take(6)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "Kurzer GA1 Wohlfühllauf",
                sportType = "RUNNING",
                focusCategory = "Aerobe Basis (Zone 2)",
                readinessAssessment = primary.readinessAssessment,
                coachReasoning = "Falls du dich trotz Vorsichtswarnung locker fühlst: maximal 32 Minuten sehr entspannt in Zone 2 ($z2Min–$z2Max bpm) ohne Tempoverschärfung.",
                estimatedTrainingLoad = 48,
                estimatedDurationMinutes = 32,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Ruhiges Einlaufen", 6 * 60, 1, z1Min, z1Max, p1, "Ganz sanft starten"),
                    WorkoutStep(2, "MAIN", "Lockerer GA1-Lauf", 20 * 60, 2, z2Min, z2Max, p2, "Strikt unter $z2Max bpm, Gesprächstempo"),
                    WorkoutStep(3, "COOLDOWN", "Auslaufen", 6 * 60, 1, z1Min, z1Max, p1, "Entspannt beenden")
                )
            )
            recoveryWalk to shortEasyRun
        } else {
            val altSecond = if (!primary.focusCategory.contains("Basis", ignoreCase = true)) {
                StructuredWorkout(
                    id = "sug-2-${UUID.randomUUID().toString().take(6)}",
                    createdAt = nowStr,
                    targetDate = todayStr,
                    title = "Zone 2 Dauerlauf & Strides",
                    sportType = "RUNNING",
                    focusCategory = "Aerobe Basis (Zone 2)",
                    readinessAssessment = primary.readinessAssessment,
                    coachReasoning = "Alternative für kontrollierte aerobe Belastung: Ein kontinuierlicher Dauerlauf in Garmin Zone 2 ($z2Min–$z2Max bpm) mit 4×20s lockeren Steigerungen am Ende.",
                    estimatedTrainingLoad = 68,
                    estimatedDurationMinutes = 42,
                    steps = listOf(
                        WorkoutStep(1, "WARMUP", "Einlaufen Z1", 7 * 60, 1, z1Min, z1Max, p1, "Ruhiges Anlaufen"),
                        WorkoutStep(2, "MAIN", "Zone 2 Grundlagentempo", 26 * 60, 2, z2Min, z2Max, p2, "Aerobe Basis ($z2Min–$z2Max bpm)"),
                        WorkoutStep(3, "INTERVAL", "4×20s Steigerungen", 4 * 60, 3, z3Min, z3Max, "Zügig & locker", "4×20s sauber beschleunigen, je 40s Trabpause"),
                        WorkoutStep(4, "COOLDOWN", "Auslaufen & Lockern", 5 * 60, 1, z1Min, z1Max, p1, "Entspannt beenden")
                    )
                )
            } else {
                StructuredWorkout(
                    id = "sug-2-${UUID.randomUUID().toString().take(6)}",
                    createdAt = nowStr,
                    targetDate = todayStr,
                    title = "Aktive Regeneration & Mobility",
                    sportType = "RUNNING",
                    focusCategory = "Regeneration (Zone 1)",
                    readinessAssessment = primary.readinessAssessment,
                    coachReasoning = "Schonende Alternative: 28 Minuten lockeres Traben & Gehen in Garmin Zone 1 ($z1Min–$z1Max bpm). Fördert die Durchblutung und beschleunigt die muskuläre Erholung.",
                    estimatedTrainingLoad = 26,
                    estimatedDurationMinutes = 28,
                    steps = listOf(
                        WorkoutStep(1, "WARMUP", "Gehen & Mobilisieren", 5 * 60, 1, z1Min, z1Max, "Gehen", "Sanfte Mobilisation"),
                        WorkoutStep(2, "MAIN", "Recovery Flush Jog Z1", 18 * 60, 1, z1Min, z1Max, p1, "Puls strikt unter $z1Max bpm halten"),
                        WorkoutStep(3, "COOLDOWN", "Ausgehen & Dehnen", 5 * 60, 1, z1Min, z1Max, "Locker", "Sanftes Ausgehen")
                    )
                )
            }
            val hillThird = StructuredWorkout(
                id = "sug-3-${UUID.randomUUID().toString().take(6)}",
                createdAt = nowStr,
                targetDate = todayStr,
                title = "Hügel- & Trail-Fahrtspiel",
                sportType = "RUNNING",
                focusCategory = "Hügel-Training (Zone 3-4)",
                readinessAssessment = primary.readinessAssessment,
                coachReasoning = "Ideal für hügeliges Gelände: Steuere die Intensität an Steigungen über deine Herzfrequenz (Zone 3 $z3Min–$z3Max bpm / Zone 4 $z4Min–$z4Max bpm), anstatt die Pace zu erzwingen. Bergab und in den Senken in Zone 1-2 erholen.",
                estimatedTrainingLoad = 92,
                estimatedDurationMinutes = 45,
                steps = listOf(
                    WorkoutStep(1, "WARMUP", "Flaches Einlaufen bis Hügel", 10 * 60, 1, z1Min, z1Max, p1, "Am Fuß des Anstiegs Back/Lap drücken", waitForLapPress = true),
                    WorkoutStep(2, "INTERVAL", "Hügel-Intervall 1 (Bergan)", 5 * 60, 3, z3Min, z3Max, p3, "Gleichmäßiger Krafteinsatz bergan (HF Z3: $z3Min–$z3Max bpm)"),
                    WorkoutStep(3, "RECOVERY", "Trabpause / Gefälle", 3 * 60, 1, z1Min, z1Max, p1, "Bergab erholen – am Fuß des Anstiegs Back/Lap drücken", waitForLapPress = true),
                    WorkoutStep(4, "INTERVAL", "Hügel-Intervall 2 (Bergan)", 5 * 60, 4, z4Min, z4Max, p4, "Druck am Hang halten (HF Z4: $z4Min–$z4Max bpm)"),
                    WorkoutStep(5, "RECOVERY", "Trabpause / Gefälle", 3 * 60, 1, z1Min, z1Max, p1, "Bergab erholen – am Fuß des Anstiegs Back/Lap drücken", waitForLapPress = true),
                    WorkoutStep(6, "INTERVAL", "Hügel-Intervall 3 (Bergan)", 5 * 60, 4, z4Min, z4Max, p4, "Letzter Hang, saubere Schrittfrequenz"),
                    WorkoutStep(7, "RECOVERY", "Trabpause / Gefälle", 4 * 60, 1, z1Min, z1Max, p1, "Ausrollen"),
                    WorkoutStep(8, "COOLDOWN", "Flaches Auslaufen", 10 * 60, 1, z1Min, z1Max, p1, "Locker auslaufen")
                )
            )
            altSecond to hillThird
        }

        return listOf(primary, second, third).map {
            it.alignWithGarminHrZones(todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        }
    }

    data class ManualWorkoutDefaults(
        val initialTemplate: ManualWorkoutTemplate,
        val recommendationHint: String,
        val isCautionDay: Boolean,
        val typicalRunMinutes: Int,
        val typicalBikeMinutes: Int,
        val durationByTemplate: Map<ManualWorkoutTemplate, Int>,
        val hillRepsByTemplate: Map<ManualWorkoutTemplate, Int>,
        val hillSprintSecByTemplate: Map<ManualWorkoutTemplate, Int>,
    )

    private fun roundTo5Min(minutes: Float, minVal: Int, maxVal: Int): Int =
        (((minutes + 2.5f) / 5f).toInt() * 5).coerceIn(minVal, maxVal)

    /**
     * Berechnet personalisierte Standardwerte (Start-Vorlage, Dauer & Berg-Wiederholungen)
     * für den manuellen „+“-Dialog anhand realer Trainingsdaten und akuter Biomarker.
     */
    fun recommendManualWorkoutDefaults(
        scheduledDate: String,
        todayHealth: DailyHealthSummary,
        recentActivities: List<GarminActivity>,
        thresholdOverrideSecKm: Int = 0,
    ): ManualWorkoutDefaults {
        val todayDate = runCatching { LocalDate.parse(todayHealth.date) }.getOrDefault(LocalDate.now())
        val targetDate = runCatching { LocalDate.parse(scheduledDate) }.getOrDefault(todayDate)
        val daysAhead = ChronoUnit.DAYS.between(todayDate, targetDate)

        val recentRuns = recentActivities.filter { act ->
            val s = act.sportType.uppercase()
            val isRun = s.contains("RUN") && !s.contains("WALK") && !s.contains("HIKE")
            if (!isRun || act.durationSeconds < 900) return@filter false
            val d = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            ChronoUnit.DAYS.between(d, todayDate) in 0..60
        }.sortedByDescending { it.date }.take(12)

        val typicalRunMin = if (recentRuns.isNotEmpty()) {
            val avgMin = recentRuns.map { (it.movingDurationSeconds.takeIf { s -> s > 60 } ?: it.durationSeconds) / 60f }.average().toFloat()
            roundTo5Min(avgMin, 25, 75)
        } else 45

        val longestRecentRunMin = if (recentRuns.isNotEmpty()) {
            val maxMin = recentRuns.maxOf { (it.movingDurationSeconds.takeIf { s -> s > 60 } ?: it.durationSeconds) / 60f }
            roundTo5Min(maxMin, 45, 135)
        } else 75

        val recentRides = recentActivities.filter { act ->
            val s = act.sportType.uppercase()
            val isBike = s.contains("CYCL") || s.contains("BIKE") || s.contains("RIDE")
            if (!isBike || act.durationSeconds < 1200) return@filter false
            val d = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            ChronoUnit.DAYS.between(d, todayDate) in 0..90
        }.sortedByDescending { it.date }.take(10)

        val typicalBikeMin = if (recentRides.isNotEmpty()) {
            val avgMin = recentRides.map { (it.movingDurationSeconds.takeIf { s -> s > 60 } ?: it.durationSeconds) / 60f }.average().toFloat()
            roundTo5Min(avgMin, 45, 150)
        } else 75

        val weeklyRunMin = TrainingPlanGenerator.estimateBaselineWeeklyMinutes(recentActivities, 3, todayDate)
        val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)

        val isHrvCritical = todayHealth.hrvStatus.uppercase() in setOf("LOW", "POOR")
        val isHrvUnbalanced = todayHealth.hrvStatus.uppercase() == "UNBALANCED"
        val isTodayRecovery = todayHealth.trainingReadinessScore < 55 || todayHealth.estimatedRecoveryHours >= 24 || isHrvCritical || (isHrvUnbalanced && (todayHealth.trainingReadinessScore < 68 || todayHealth.estimatedRecoveryHours >= 12))
        val isTomorrowCaution = todayHealth.trainingReadinessScore < 45 || todayHealth.estimatedRecoveryHours >= 30 || isHrvCritical || (isHrvUnbalanced && todayHealth.trainingReadinessScore < 60)
        val isCautionDay = (daysAhead == 0L && isTodayRecovery) || (daysAhead == 1L && isTomorrowCaution)
        val cautionMul = when {
            daysAhead == 0L && isCautionDay -> 0.80f
            isCautionDay -> 0.90f
            else -> 1.0f
        }

        val durationByTemplate = mapOf(
            ManualWorkoutTemplate.RUN_RECOVERY to roundTo5Min(typicalRunMin * 0.65f, 20, 40),
            ManualWorkoutTemplate.RUN_EASY to roundTo5Min(typicalRunMin * cautionMul, 25, 70),
            ManualWorkoutTemplate.RUN_TEMPO to roundTo5Min(typicalRunMin * 0.95f * cautionMul, 30, 65),
            ManualWorkoutTemplate.RUN_THRESHOLD to roundTo5Min(typicalRunMin * 1.05f * cautionMul, 35, 70),
            ManualWorkoutTemplate.RUN_VO2MAX to roundTo5Min(typicalRunMin * 0.95f * cautionMul, 35, 65),
            ManualWorkoutTemplate.RUN_LONG to roundTo5Min((longestRecentRunMin * 1.15f).coerceAtLeast(typicalRunMin * 1.4f) * cautionMul, 50, 140),
            ManualWorkoutTemplate.HILL_SPRINTS to 35,
            ManualWorkoutTemplate.HILL_INTERVALS to 42,
            ManualWorkoutTemplate.HILL_FARTLEK to 45,
            ManualWorkoutTemplate.BIKE_RECOVERY to roundTo5Min(typicalBikeMin * 0.60f, 30, 60),
            ManualWorkoutTemplate.BIKE_GA1 to roundTo5Min(typicalBikeMin * cautionMul, 45, 150),
            ManualWorkoutTemplate.BIKE_CADENCE to roundTo5Min(typicalBikeMin * 0.80f * cautionMul, 40, 90),
            ManualWorkoutTemplate.BIKE_SWEETSPOT to roundTo5Min(typicalBikeMin * 0.90f * cautionMul, 45, 120),
            ManualWorkoutTemplate.STRENGTH_CORE to if (isCautionDay) 25 else 30,
            ManualWorkoutTemplate.STRENGTH_LEGS to if (isCautionDay) 25 else 30,
            ManualWorkoutTemplate.STRENGTH_MOBILITY to 25,
        )

        val vo2 = todayHealth.vo2MaxRunning
        val (sprintsReps, intervalReps, fartlekReps) = when {
            isCautionDay || (weeklyRunMin < 115 && vo2 < 44f) -> Triple(5, 4, 3)
            weeklyRunMin < 180 && vo2 < 52f -> Triple(6, 6, 4)
            else -> Triple(8, 7, 5)
        }
        val hillRepsByTemplate = mapOf(
            ManualWorkoutTemplate.HILL_SPRINTS to sprintsReps,
            ManualWorkoutTemplate.HILL_INTERVALS to intervalReps,
            ManualWorkoutTemplate.HILL_FARTLEK to fartlekReps,
        )
        val hillSprintSecByTemplate = mapOf(
            ManualWorkoutTemplate.HILL_SPRINTS to 20,
            ManualWorkoutTemplate.HILL_INTERVALS to 60,
            ManualWorkoutTemplate.HILL_FARTLEK to 180,
        )

        val initialTemplate = if (daysAhead == 0L && isCautionDay) {
            ManualWorkoutTemplate.RUN_RECOVERY
        } else {
            ManualWorkoutTemplate.RUN_EASY
        }

        val hrvReadable = when (todayHealth.hrvStatus.uppercase()) {
            "UNBALANCED" -> "unausgewogen"
            "LOW", "POOR" -> "niedrig"
            "BALANCED" -> "ausgewogen"
            else -> todayHealth.hrvStatus.lowercase()
        }
        val recommendationHint = if (isCautionDay) {
            if (daysAhead == 0L) {
                "Schonend vorausgewählt · Readiness ${todayHealth.trainingReadinessScore}/100 · HRV $hrvReadable"
            } else {
                "Leicht reduziert · Readiness ${todayHealth.trainingReadinessScore}/100 · HRV $hrvReadable"
            }
        } else {
            "Startwerte aus deiner Fitness · Ø Lauf ~$typicalRunMin Min. · Schwelle ${paceZones.thresholdPaceFormatted()}"
        }

        return ManualWorkoutDefaults(
            initialTemplate = initialTemplate,
            recommendationHint = recommendationHint,
            isCautionDay = isCautionDay,
            typicalRunMinutes = typicalRunMin,
            typicalBikeMinutes = typicalBikeMin,
            durationByTemplate = durationByTemplate,
            hillRepsByTemplate = hillRepsByTemplate,
            hillSprintSecByTemplate = hillSprintSecByTemplate,
        )
    }

    /**
     * Erzeugt ein manuelles Workout aus einer Vorlage für einen beliebigen Tag (Day-to-Day).
     * Rad-Workouts behalten zwingend ihren physiologischen −5 bpm Offset (kein alignWithGarminHrZones!).
     */
    fun buildManualWorkout(
        template: ManualWorkoutTemplate,
        scheduledDate: String,
        durationMinutes: Int,
        customTitle: String = "",
        customNotes: String = "",
        todayHealth: DailyHealthSummary,
        recentActivities: List<GarminActivity>,
        thresholdOverrideSecKm: Int = 0,
        hillReps: Int = 6,
        hillSprintSeconds: Int = 60,
        hillWaitForLapPress: Boolean = true,
    ): StructuredWorkout {
        val totalMin = durationMinutes.coerceIn(15, 240)
        val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val title = customTitle.trim().ifBlank { template.label }
        val noteSuffix = if (customNotes.isNotBlank()) " Hinweis: ${customNotes.trim()}" else ""
        val floors = todayHealth.hrZoneFloors
        val maxHr = todayHealth.maxHrConfigured

        val steps = mutableListOf<WorkoutStep>()
        var order = 1

        val rawWorkout = when (template.sportGroup) {
            "CYCLING" -> {
                val (c1Min, c1Max) = cyclingHrRange(1, floors, maxHr)
                val (c2Min, c2Max) = cyclingHrRange(2, floors, maxHr)
                val (c3Min, c3Max) = cyclingHrRange(3, floors, maxHr)
                val warmMin = (totalMin * 0.14f).roundToInt().coerceIn(5, 12)
                val coolMin = (totalMin * 0.14f).roundToInt().coerceIn(5, 12)
                val bodyMin = (totalMin - warmMin - coolMin).coerceAtLeast(10)

                steps.add(WorkoutStep(order++, "WARMUP", "Locker einfahren", warmMin * 60, 1, c1Min, c1Max, "90–95 rpm locker", "Runder Tritt, Rad-HF inkl. −5 bpm Offset"))
                val loadMul = when (template) {
                    ManualWorkoutTemplate.BIKE_RECOVERY -> {
                        steps.add(WorkoutStep(order++, "MAIN", "Lockeres Kurbeln (Z1)", bodyMin * 60, 1, c1Min, c1Max, "85–90 rpm leicht", "Durchblutung fördern ($c1Min–$c1Max bpm)"))
                        0.72f
                    }
                    ManualWorkoutTemplate.BIKE_CADENCE -> {
                        val cadenceBlockMin = 16 // 4x(3m + 1m)
                        val baseMin = (bodyMin - cadenceBlockMin).coerceAtLeast(5)
                        if (baseMin >= 8) {
                            steps.add(WorkoutStep(order++, "MAIN", "GA1 Einrollen", baseMin * 60, 2, c2Min, c2Max, "85–90 rpm GA1", "Aerobe Basis ($c2Min–$c2Max bpm)"))
                        }
                        repeat(4) { r ->
                            steps.add(WorkoutStep(order++, "INTERVAL", "Frequenz ${r + 1}/4", 3 * 60, 2, c2Min, c2Max, "98–105 rpm rund", "Hohe Trittfrequenz ohne Hüpfen"))
                            if (r < 3) steps.add(WorkoutStep(order++, "RECOVERY", "Normal treten", 60, 1, c1Min, c1Max, "85 rpm locker", "Durchatmen"))
                        }
                        0.90f
                    }
                    ManualWorkoutTemplate.BIKE_SWEETSPOT -> {
                        val ssBlockMin = 24 // 2x10m + 4m
                        val baseMin = (bodyMin - ssBlockMin).coerceAtLeast(5)
                        if (baseMin >= 8) {
                            steps.add(WorkoutStep(order++, "MAIN", "GA1 Basis", baseMin * 60, 2, c2Min, c2Max, "85–95 rpm GA1", "Aerob einrollen ($c2Min–$c2Max bpm)"))
                        }
                        repeat(2) { r ->
                            steps.add(WorkoutStep(order++, "INTERVAL", "Sweet-Spot ${r + 1}/2", 10 * 60, 3, c3Min, c3Max, "85–90 rpm zügig", "Kontrollierter Druck ($c3Min–$c3Max bpm)"))
                            if (r == 0) steps.add(WorkoutStep(order++, "RECOVERY", "Locker rollen", 4 * 60, 1, c1Min, c1Max, "90 rpm locker", "Aktiv erholen"))
                        }
                        1.08f
                    }
                    else -> {
                        steps.add(WorkoutStep(order++, "MAIN", "Rennrad GA1 Basis", bodyMin * 60, 2, c2Min, c2Max, "85–95 rpm GA1", "Gleichmäßig in Zone 2 ($c2Min–$c2Max bpm)"))
                        0.85f
                    }
                }
                steps.add(WorkoutStep(order, "COOLDOWN", "Ausfahren", coolMin * 60, 1, c1Min, c1Max, "Locker rollen", "Puls senken & Beine lockern"))
                val actualMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                StructuredWorkout(
                    id = "manual-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = scheduledDate,
                    title = title,
                    sportType = "CYCLING",
                    focusCategory = template.focusCategory,
                    readinessAssessment = "Manuell geplant",
                    coachReasoning = "Manuell eingetragene Rad-Einheit (HF-Zonen inkl. physiologischem −5 bpm Offset).$noteSuffix",
                    estimatedTrainingLoad = (actualMin * loadMul).roundToInt(),
                    estimatedDurationMinutes = actualMin,
                    steps = steps,
                )
            }

            "STRENGTH_TRAINING" -> {
                val rounds = if (totalMin <= 22) 2 else 3
                val strengthSteps = buildDetailedStrengthSteps(template, rounds, floors, maxHr)
                val actualMin = (strengthSteps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                val mainZone = if (template == ManualWorkoutTemplate.STRENGTH_MOBILITY) 1 else 2
                StructuredWorkout(
                    id = "manual-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = scheduledDate,
                    title = title,
                    sportType = "STRENGTH_TRAINING",
                    focusCategory = template.focusCategory,
                    readinessAssessment = "Manuell geplant",
                    coachReasoning = "Manuell eingetragene Kraft-/Stabilitätseinheit ($rounds Runden mit klaren Übungs- & Technikvorgaben).$noteSuffix",
                    estimatedTrainingLoad = if (mainZone == 1) (actualMin * 0.75f).roundToInt() else actualMin,
                    estimatedDurationMinutes = actualMin,
                    steps = strengthSteps,
                )
            }

            "HILLS" -> {
                val (z1Min, z1Max) = getGarminHrZoneRange(1, floors, maxHr)
                val (z3Min, z3Max) = getGarminHrZoneRange(3, floors, maxHr)
                val (z4Min, z4Max) = getGarminHrZoneRange(4, floors, maxHr)
                val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)
                val p1 = paceZones.rangeForZone(1)
                val p3 = paceZones.rangeForZone(3)
                val p4 = paceZones.rangeForZone(4)

                val reps = hillReps.coerceIn(2, 16)
                val sprintSec = hillSprintSeconds.coerceIn(15, 600)
                val recSec = when {
                    sprintSec <= 30 -> 50
                    sprintSec <= 90 -> (sprintSec * 1.5f).roundToInt().coerceIn(60, 120)
                    else -> 150
                }
                val durLabel = if (sprintSec >= 60 && sprintSec % 60 == 0) "${sprintSec / 60}m" else "${sprintSec}s"
                val hillTitle = customTitle.trim().ifBlank { "${template.label} ${reps}×$durLabel" }
                val stepPrefix = if (template == ManualWorkoutTemplate.HILL_SPRINTS) "Bergaufsprint" else "Bergintervall"

                steps.add(
                    WorkoutStep(
                        stepOrder = order++,
                        phase = "WARMUP",
                        title = "Einlaufen bis zum Hügel",
                        durationSeconds = 10 * 60,
                        targetHrZone = 1,
                        targetHrBpmMin = z1Min,
                        targetHrBpmMax = z1Max,
                        targetPaceOrPower = p1,
                        notes = if (hillWaitForLapPress) "Am Fuß des Hügels Back/Lap drücken" else "Locker bis zum Start des Anstiegs einlaufen",
                        waitForLapPress = hillWaitForLapPress,
                    )
                )
                repeat(reps) { r ->
                    val useZ3 = template == ManualWorkoutTemplate.HILL_FARTLEK && r == 0
                    val zone = if (useZ3) 3 else 4
                    val (zMin, zMax) = if (useZ3) z3Min to z3Max else z4Min to z4Max
                    val paceTxt = if (useZ3) p3 else p4
                    steps.add(
                        WorkoutStep(
                            stepOrder = order++,
                            phase = "INTERVAL",
                            title = "$stepPrefix ${r + 1}/$reps",
                            durationSeconds = sprintSec,
                            targetHrZone = zone,
                            targetHrBpmMin = zMin,
                            targetHrBpmMax = zMax,
                            targetPaceOrPower = paceTxt,
                            notes = "Kraftvoll bergauf, aufrechte Hüfte",
                        )
                    )
                    if (r < reps - 1) {
                        steps.add(
                            WorkoutStep(
                                stepOrder = order++,
                                phase = "RECOVERY",
                                title = "Zurück zum Fuß des Hügels",
                                durationSeconds = recSec,
                                targetHrZone = 1,
                                targetHrBpmMin = z1Min,
                                targetHrBpmMax = z1Max,
                                targetPaceOrPower = p1,
                                notes = if (hillWaitForLapPress) "Locker zurücktraben – unten Back/Lap drücken" else "Locker zurücktraben und Puls senken",
                                waitForLapPress = hillWaitForLapPress,
                            )
                        )
                    }
                }
                steps.add(WorkoutStep(order, "COOLDOWN", "Auslaufen", 8 * 60, 1, z1Min, z1Max, p1, "Locker ausrollen"))
                val actualMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                val lapHint = if (hillWaitForLapPress) " Vor jedem Anstieg wartet die Uhr am Fuß des Hügels auf die Back/Lap-Taste." else ""
                StructuredWorkout(
                    id = "manual-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = scheduledDate,
                    title = hillTitle,
                    sportType = "RUNNING",
                    focusCategory = template.focusCategory,
                    readinessAssessment = "Manuell geplant",
                    coachReasoning = "Individuelle Bergintervalle (${reps}×$durLabel) für Kraftausdauer und Abdruck am Berg.$lapHint$noteSuffix",
                    estimatedTrainingLoad = (actualMin * 1.72f).roundToInt(),
                    estimatedDurationMinutes = actualMin,
                    steps = steps,
                ).alignWithGarminHrZones(floors, maxHr)
            }

            else -> {
                val (z1Min, z1Max) = getGarminHrZoneRange(1, floors, maxHr)
                val (z2Min, z2Max) = getGarminHrZoneRange(2, floors, maxHr)
                val (z3Min, z3Max) = getGarminHrZoneRange(3, floors, maxHr)
                val (z4Min, z4Max) = getGarminHrZoneRange(4, floors, maxHr)
                val (z5Min, z5Max) = getGarminHrZoneRange(5, floors, maxHr)
                val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)
                val p1 = paceZones.rangeForZone(1)
                val p2 = paceZones.rangeForZone(2)
                val p3 = paceZones.rangeForZone(3)
                val p4 = paceZones.rangeForZone(4)
                val p5 = paceZones.rangeForZone(5)

                val warmMin = (totalMin * 0.16f).roundToInt().coerceIn(5, 12)
                val coolMin = (totalMin * 0.14f).roundToInt().coerceIn(5, 10)
                val bodyMin = (totalMin - warmMin - coolMin).coerceAtLeast(8)

                steps.add(WorkoutStep(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, z1Min, z1Max, p1, "Locker anlaufen"))
                val loadMul = when (template) {
                    ManualWorkoutTemplate.RUN_RECOVERY -> {
                        steps.add(WorkoutStep(order++, "MAIN", "Lockerer Flush-Jog (Z1)", bodyMin * 60, 1, z1Min, z1Max, p1, "Strikt unter $z1Max bpm bleiben"))
                        0.95f
                    }
                    ManualWorkoutTemplate.RUN_TEMPO -> {
                        steps.add(WorkoutStep(order++, "MAIN", "GA2 Tempolauf (Z3)", bodyMin * 60, 3, z3Min, z3Max, p3, "Gleichmäßig zügig ($p3 / $z3Min–$z3Max bpm)"))
                        1.65f
                    }
                    ManualWorkoutTemplate.RUN_THRESHOLD -> {
                        val reps = if (bodyMin >= 34) 4 else 3
                        val repMin = if (bodyMin >= 32) 8 else ((bodyMin - (reps - 1) * 2) / reps).coerceIn(4, 8)
                        repeat(reps) { r ->
                            steps.add(WorkoutStep(order++, "INTERVAL", "Schwelle ${r + 1}/$reps", repMin * 60, 4, z4Min, z4Max, p4, "Kontrolliert hart ($p4)"))
                            if (r < reps - 1) steps.add(WorkoutStep(order++, "RECOVERY", "Trabpause ${r + 1}", 2 * 60, 1, z1Min, z1Max, p1, "Puls senken"))
                        }
                        2.10f
                    }
                    ManualWorkoutTemplate.RUN_VO2MAX -> {
                        val reps = if (bodyMin >= 29) 5 else 4
                        val repMin = if (bodyMin >= 24) 4 else 3
                        val recMin = if (bodyMin >= 26) 3 else 2
                        repeat(reps) { r ->
                            steps.add(WorkoutStep(order++, "INTERVAL", "VO2max ${r + 1}/$reps", repMin * 60, 5, z5Min, z5Max, p5, "Hohe Frequenz ($p5)"))
                            if (r < reps - 1) steps.add(WorkoutStep(order++, "RECOVERY", "Trabpause ${r + 1}", recMin * 60, 1, z1Min, z1Max, p1, "Tief durchatmen"))
                        }
                        2.30f
                    }
                    ManualWorkoutTemplate.RUN_LONG -> {
                        steps.add(WorkoutStep(order++, "MAIN", "Langer Dauerlauf (GA1)", bodyMin * 60, 2, z2Min, z2Max, p2, "Konstant aerob ($z2Min–$z2Max bpm)"))
                        1.35f
                    }
                    else -> {
                        steps.add(WorkoutStep(order++, "MAIN", "Aerobe Basis (GA1)", bodyMin * 60, 2, z2Min, z2Max, p2, "Entspanntes Gesprächstempo ($p2)"))
                        1.25f
                    }
                }
                steps.add(WorkoutStep(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, z1Min, z1Max, p1, "Locker ausrollen"))
                val actualMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                StructuredWorkout(
                    id = "manual-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = scheduledDate,
                    title = title,
                    sportType = "RUNNING",
                    focusCategory = template.focusCategory,
                    readinessAssessment = "Manuell geplant",
                    coachReasoning = "Manuell eingetragene Laufeinheit auf Basis deiner Garmin HF- & Pace-Zonen.$noteSuffix",
                    estimatedTrainingLoad = (actualMin * loadMul).roundToInt(),
                    estimatedDurationMinutes = actualMin,
                    steps = steps,
                ).alignWithGarminHrZones(floors, maxHr)
            }
        }

        return rawWorkout
    }

    /**
     * Generates exercise-by-exercise strength / mobility steps with concrete reps/hold times,
     * round pauses (omitted after the final round so the UI collapses them into a clean
     * 2×/3× Wiederholen loop block), and actionable, spine-friendly form cues.
     */
    fun buildDetailedStrengthSteps(
        template: ManualWorkoutTemplate,
        rounds: Int,
        floors: List<Int>,
        maxHr: Int,
    ): List<WorkoutStep> {
        val safeRounds = rounds.coerceIn(2, 3)
        val (z1Min, z1Max) = getGarminHrZoneRange(1, floors, maxHr)
        val (z2Min, z2Max) = getGarminHrZoneRange(2, floors, maxHr)
        val steps = mutableListOf<WorkoutStep>()
        var order = 1

        val (warmTitle, warmSec, warmPresc, warmNotes, exercises, pauseTitle, pauseSec, pausePresc, pauseNotes, coolTitle, coolSec, coolPresc, coolNotes, mainZone) = when (template) {
            ManualWorkoutTemplate.STRENGTH_LEGS -> StrengthRoutineSpec(
                warmTitle = "Gelenk-Warmup & Glutes",
                warmSec = 4 * 60,
                warmPresc = "Körpergewicht",
                warmNotes = "Fußgelenk-Kreisen (10×/Seite), Beinpendel (10×/Seite), 10 leichte Kniebeugen und 10× Beckenheben.",
                exercises = listOf(
                    ExerciseSpec(
                        "Split Squats",
                        100,
                        "10 Wdh./Bein",
                        "Aufrechter Oberkörper, Tempo 3s tief / 1s hoch. Vorderes Knie stabil über dem Mittelfuß führen, Druck über die vordere Ferse.",
                    ),
                    ExerciseSpec(
                        "Single-Leg RDL",
                        100,
                        "8–10 Wdh./Bein",
                        "Standbein leicht gebeugt, Hüfte wie ein Scharnier nach hinten kippen, Rücken lang & gerade (optional mit Wandkontakt für Balance).",
                    ),
                    ExerciseSpec(
                        "Einbeiniges Wadenheben",
                        80,
                        "12–15 Wdh./Bein",
                        "Vorfuß auf Stufe/Kante, Ferse kontrolliert 3 Sek. absenken (exzentrisch für Achillessehne), kraftvoll hochdrücken.",
                    ),
                    ExerciseSpec(
                        "Clamshells (Hüftabduktion)",
                        80,
                        "15 Wdh./Seite",
                        "Seitenlage, Knie 45° gebeugt, Fersen bleiben zusammen. Oberes Knie ohne Beckenrotation öffnen, 1 Sek. halten (optional mit Miniband).",
                    ),
                ),
                pauseTitle = "Rundenpause",
                pauseSec = 60,
                pausePresc = "60s Pause",
                pauseNotes = "Beine kurz ausschütteln, Puls beruhigen, Fokus auf saubere Technik.",
                coolTitle = "Waden- & Hüftdehnung",
                coolSec = 4 * 60,
                coolPresc = "30–45s / Seite",
                coolNotes = "Waden an der Wand (gestrecktes & gebeugtes Knie), Oberschenkelvorderseite und Gesäß sanft ohne Wippen dehnen.",
                mainZone = 2,
            )

            ManualWorkoutTemplate.STRENGTH_MOBILITY -> StrengthRoutineSpec(
                warmTitle = "Atem- & Wirbelsäulen-Reset",
                warmSec = 3 * 60,
                warmPresc = "Locker atmen",
                warmNotes = "6 ruhige Atemzüge in Rückenlage (4s ein, 6s aus), sanftes Kniependeln links/rechts und Schulterkreisen.",
                exercises = listOf(
                    ExerciseSpec(
                        "90/90 Hüft-Wechsel",
                        90,
                        "8 Wdh./Seite",
                        "Aufrecht sitzen, beide Knie im 90°-Winkel. Knie langsam von links nach rechts wechseln (Hände bei Bedarf hinten abstützen), Hüfte kontrolliert öffnen.",
                    ),
                    ExerciseSpec(
                        "Ausfallschritt-Rotation",
                        90,
                        "6 Wdh./Seite",
                        "Tiefer Ausfallschritt, innere Hand neben dem Fuß absetzen, Ellbogen Richtung Boden führen und Brustkorb weit zur Decke aufdrehen.",
                    ),
                    ExerciseSpec(
                        "Copenhagen Plank",
                        75,
                        "20–30s / Seite",
                        "Seitenlage am Unterarm, oberes Knie/Unterschenkel auf Bank/Sofa, Becken gerade heben. Kräftigt Adduktoren & Leiste (leichter am Knie).",
                    ),
                    ExerciseSpec(
                        "Einbeinstand & Fußkontrolle",
                        90,
                        "40s / Seite",
                        "Barfuß auf festem Boden, Großzehen-, Kleinzehenballen & Ferse verankern. Spielbein langsam heben (optional kurz Augen schließen).",
                    ),
                ),
                pauseTitle = "Lockerungspause",
                pauseSec = 45,
                pausePresc = "45s Pause",
                pauseNotes = "Hüfte und Schultern locker kreisen, ruhig durchatmen.",
                coolTitle = "Entspannung & Nachspüren",
                coolSec = 3 * 60,
                coolPresc = "45s / Position",
                coolNotes = "Sanfte Rückseiten-Dehnung im Liegen (mit Band/Handtuch) und 1 Min. ruhige Bauchatmung.",
                mainZone = 1,
            )

            else -> StrengthRoutineSpec(
                warmTitle = "Mobilisation & Rumpf-Aktivierung",
                warmSec = 4 * 60,
                warmPresc = "Körpergewicht",
                warmNotes = "Beckenkippung im Stand (10×), Katze-Kuh im Atemrhythmus (8×), BWS-Rotation in Seitenlage (6×/Seite).",
                exercises = listOf(
                    ExerciseSpec(
                        "Deadbug (langsam)",
                        90,
                        "10 Wdh./Seite",
                        "Rückenlage, Knie 90° über Hüfte. LWS sanft in die Matte drücken, gegengleich Arm & Bein strecken und ausatmen – kein Hohlkreuz zulassen.",
                    ),
                    ExerciseSpec(
                        "Bird-Dog (2s Halten)",
                        90,
                        "10 Wdh./Seite",
                        "Vierfüßlerstand, Blick zur Matte. Gegenarm und -bein waagerecht strecken, Becken parallel halten, 2 Sek. oben stabilisieren.",
                    ),
                    ExerciseSpec(
                        "Glute Bridge",
                        75,
                        "12–15 Wdh.",
                        "Fersen nah am Gesäß, Becken über Gesäßmuskulatur hochdrücken (2 Sek. halten), langsam abrollen. Kein Überstrecken im unteren Rücken.",
                    ),
                    ExerciseSpec(
                        "Seitstütz (Side Plank)",
                        90,
                        "30–40s / Seite",
                        "Ellbogen unter Schulter, Körper gerade (Knie angewinkelt als leichtere Option). Becken aktiv hochhalten und ruhig weiteratmen.",
                    ),
                ),
                pauseTitle = "Rundenpause",
                pauseSec = 60,
                pausePresc = "60s Pause",
                pauseNotes = "Kurz lockern, tief durch die Nase ein- und langsam ausatmen.",
                coolTitle = "Auslockern & Hüft-Stretch",
                coolSec = 4 * 60,
                coolPresc = "30–45s / Seite",
                coolNotes = "Kniender Hüftbeuger-Stretch, Gesäßdehnung in Rückenlage (Figure-4) und ruhiges Ausatmen in der Kindhaltung.",
                mainZone = 2,
            )
        }

        val (mainMin, mainMax) = if (mainZone == 1) z1Min to z1Max else z2Min to z2Max

        steps.add(WorkoutStep(order++, "WARMUP", warmTitle, warmSec, 1, z1Min, z1Max, warmPresc, warmNotes))
        for (round in 0 until safeRounds) {
            for (ex in exercises) {
                steps.add(WorkoutStep(order++, "MAIN", ex.title, ex.durationSec, mainZone, mainMin, mainMax, ex.prescription, ex.notes))
            }
            if (round < safeRounds - 1) {
                steps.add(WorkoutStep(order++, "RECOVERY", pauseTitle, pauseSec, 1, z1Min, z1Max, pausePresc, pauseNotes))
            }
        }
        steps.add(WorkoutStep(order, "COOLDOWN", coolTitle, coolSec, 1, z1Min, z1Max, coolPresc, coolNotes))
        return steps
    }

    private data class ExerciseSpec(
        val title: String,
        val durationSec: Int,
        val prescription: String,
        val notes: String,
    )

    private data class StrengthRoutineSpec(
        val warmTitle: String,
        val warmSec: Int,
        val warmPresc: String,
        val warmNotes: String,
        val exercises: List<ExerciseSpec>,
        val pauseTitle: String,
        val pauseSec: Int,
        val pausePresc: String,
        val pauseNotes: String,
        val coolTitle: String,
        val coolSec: Int,
        val coolPresc: String,
        val coolNotes: String,
        val mainZone: Int,
    )
}
