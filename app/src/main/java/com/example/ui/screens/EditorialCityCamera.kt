package com.example.ui.screens

/** Camera marks in one city scene. Dock selection remains owned by NavigationRoutes. */
internal enum class EditorialCityRoom { TODAY, DISCOVER, STUDIO, ARCHIVE, PROFILE, READING_ROOM, AUDIOBOOK_ROOM }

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
    }
}
