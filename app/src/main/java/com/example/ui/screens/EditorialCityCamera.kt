package com.example.ui.screens

/** Camera marks in one city scene. Dock selection remains owned by NavigationRoutes. */
internal enum class EditorialCityRoom { TODAY, DISCOVER, STUDIO, ARCHIVE, PROFILE, READING_ROOM, AUDIOBOOK_ROOM, FIRST_DOOR, FIRST_LENS, COACH_ROOM, COACH_WORKBENCH, PROGRESS_ATLAS, PROGRESS_WORKBENCH, PROGRESS_GRAMMAR, STORY_STAGE, CHECK_IN_ROOM, EVERYDAY_STREET, EVERYDAY_DAY, TEMPO_HALL, VOCABULARY_ATLAS, CURRICULUM_PASSAGE, VIDEO_GALLERY, RETELL_STUDIO, SHADOW_STUDIO, LISTENING_WORKSHOP, WRITING_WORKSHOP }

internal data class EditorialCityMark(val x: Float, val y: Float, val scale: Float, val angle: Float, val walk: Float, val gaze: Float, val focal: Float)

internal object EditorialCityCamera {
    fun mark(room: EditorialCityRoom): EditorialCityMark = when (room) {
        EditorialCityRoom.TODAY -> EditorialCityMark(.075f, -.040f, 1.25f, -4f, -1.39f, -4f, .91f)
        EditorialCityRoom.DISCOVER -> EditorialCityMark(.000f, -.010f, 1.18f, 0f, -.64f, 2f, .94f)
        EditorialCityRoom.STUDIO -> EditorialCityMark(-.095f, -.045f, 1.39f, 4f, .26f, 4f, 1.03f)
        EditorialCityRoom.ARCHIVE -> EditorialCityMark(-.022f, .062f, 1.31f, 2f, 1.02f, -1f, .96f)
        EditorialCityRoom.PROFILE -> EditorialCityMark(-.125f, -.008f, 1.48f, 6f, 1.89f, 4f, .93f)
        EditorialCityRoom.READING_ROOM -> EditorialCityMark(.093f, .018f, 1.42f, -3f, 2.69f, -2f, .98f)
        EditorialCityRoom.AUDIOBOOK_ROOM -> EditorialCityMark(-.065f, .041f, 1.35f, 3f, 3.49f, 1f, 1.02f)
        EditorialCityRoom.FIRST_DOOR -> EditorialCityMark(.04f, .02f, 1.25f, -2f, -1.98f, -7f, .83f)
        EditorialCityRoom.PROGRESS_ATLAS -> EditorialCityMark(-.014f, .037f, 1.34f, -2f, 1.26f, -2f, .94f)
        EditorialCityRoom.LISTENING_WORKSHOP -> EditorialCityMark(.060f, -.008f, 1.48f, -3f, .15f, -1f, 1.05f)
        EditorialCityRoom.WRITING_WORKSHOP -> EditorialCityMark(-.061f, .027f, 1.47f, 4f, .87f, 2f, 1.07f)
        EditorialCityRoom.SHADOW_STUDIO -> EditorialCityMark(-.068f, -.027f, 1.53f, 3f, .43f, -1f, 1.11f)
        EditorialCityRoom.RETELL_STUDIO -> EditorialCityMark(-.087f, -.012f, 1.46f, 5f, .48f, -2f, 1.08f)
        EditorialCityRoom.VIDEO_GALLERY -> EditorialCityMark(.055f, .005f, 1.42f, -3f, -.37f, 1f, 1.02f)
        EditorialCityRoom.CURRICULUM_PASSAGE -> EditorialCityMark(-.040f, .022f, 1.48f, 4f, 1.57f, 3f, .98f)
        EditorialCityRoom.PROGRESS_WORKBENCH -> EditorialCityMark(-.038f, -.008f, 1.45f, 3f, 1.51f, 3f, 1.04f)
        EditorialCityRoom.PROGRESS_GRAMMAR -> EditorialCityMark(-.074f, -.021f, 1.52f, 5f, 1.69f, 5f, 1.10f)
        EditorialCityRoom.COACH_ROOM -> EditorialCityMark(-.060f, .018f, 1.36f, 2f, .62f, -2f, .96f)
        EditorialCityRoom.COACH_WORKBENCH -> EditorialCityMark(-.089f, -.028f, 1.46f, 4f, .83f, 2f, 1.08f)
        EditorialCityRoom.CHECK_IN_ROOM -> EditorialCityMark(-.051f, -.012f, 1.36f, 4f, 1.13f, 3f, 1.02f)
        EditorialCityRoom.STORY_STAGE -> EditorialCityMark(.035f, .044f, 1.36f, -5f, 3.08f, -5f, 1.02f)
        EditorialCityRoom.EVERYDAY_STREET -> EditorialCityMark(.075f, .041f, 1.45f, -2f, 2.18f, -2f, .98f)
        EditorialCityRoom.EVERYDAY_DAY -> EditorialCityMark(.037f, .030f, 1.47f, -5f, 2.42f, -4f, 1.07f)
        EditorialCityRoom.VOCABULARY_ATLAS -> EditorialCityMark(-.062f,.052f,1.36f,1f,1.23f,-2f,.94f)
        EditorialCityRoom.TEMPO_HALL -> EditorialCityMark(.034f, .024f, 1.36f, -4f, -.25f, -3f, .97f)
        EditorialCityRoom.FIRST_LENS -> EditorialCityMark(.07f, -.01f, 1.29f, 2f, -1.72f, 1f, 1.03f)
    }
}
