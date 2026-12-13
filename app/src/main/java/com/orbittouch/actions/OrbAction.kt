package com.orbittouch.actions

/**
 * Every built-in action OrbitTouch can trigger (what they do lives in [ActionRunner]).
 * [pathData] is a 24x24 vector path (Material-style) drawn by GlyphDrawable / the settings UI,
 * so no drawable XML files are needed for the icons.
 */
enum class OrbAction(val label: String, val pathData: String, val kind: Kind = Kind.SYSTEM) {
    NOTIFICATIONS(
        "Notifications",
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    ),
    QUICK_SETTINGS(
        "Control\nCenter",
        "M17,7H7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5h10c2.76,0 5,-2.24 5,-5s-2.24,-5 -5,-5zM17,15c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z"
    ),
    SCREENSHOT(
        "Screenshot",
        "M3,3h6v2H5v4H3zM15,3h6v6h-2V5h-4zM3,15h2v4h4v2H3zM19,15h2v6h-6v-2h4z"
    ),
    BACK(
        "Back",
        "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"
    ),
    HOME(
        "Home",
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z"
    ),
    RECENTS(
        "Recents",
        "M3,5h13v14H3zM18,7h3v10h-3z"
    ),
    LOCK_SCREEN(
        "Lock",
        "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1 1.71,0 3.1,1.39 3.1,3.1v2z"
    ),
    VOLUME(
        "Volume",
        "M3,9v6h4l5,5V4L7,9H3zM16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z"
    ),
    POWER_MENU(
        "Power",
        "M13,3h-2v10h2V3zM17.83,5.17l-1.42,1.42C17.99,7.86 19,9.81 19,12c0,3.87 -3.13,7 -7,7s-7,-3.13 -7,-7c0,-2.19 1.01,-4.14 2.58,-5.42L6.17,5.17C4.23,6.82 3,9.26 3,12c0,4.97 4.03,9 9,9s9,-4.03 9,-9c0,-2.74 -1.23,-5.18 -3.17,-6.83z"
    ),

    // ---- Device controls (also shown in the Device submenu) ----
    VOLUME_UP(
        "Volume +",
        "M3,9v6h4l5,5V4L7,9H3zM14,11h3V8h2v3h3v2h-3v3h-2v-3h-3z",
        Kind.DEVICE,
    ),
    VOLUME_DOWN(
        "Volume −",
        "M3,9v6h4l5,5V4L7,9H3zM14,11h8v2h-8z",
        Kind.DEVICE,
    ),
    MUTE(
        "Mute",
        "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v2.21l2.45,2.45c0.03,-0.2 0.05,-0.41 0.05,-0.63zM19,12c0,0.94 -0.2,1.82 -0.54,2.64l1.51,1.51C20.63,14.91 21,13.5 21,12c0,-4.28 -2.99,-7.86 -7,-8.77v2.06c2.89,0.86 5,3.54 5,6.71zM4.27,3L3,4.27 7.73,9H3v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52 -1.42,0.93 -2.25,1.18v2.06c1.38,-0.31 2.63,-0.95 3.69,-1.81L19.73,21 21,19.73l-9,-9L4.27,3zM12,4L9.91,6.09 12,8.18V4z",
        Kind.DEVICE,
    ),
    FLASHLIGHT(
        "Flashlight",
        "M6,2h12v5l-2,3v12H8V10L6,7zM11,13v4h2v-4z",
        Kind.DEVICE,
    ),
    ROTATION_LOCK(
        "Rotation",
        "M12,4V1L8,5l4,4V6c3.31,0 6,2.69 6,6 0,1.01 -0.25,1.97 -0.7,2.8l1.46,1.46C19.54,15.03 20,13.57 20,12c0,-4.42 -3.58,-8 -8,-8zM12,18c-3.31,0 -6,-2.69 -6,-6 0,-1.01 0.25,-1.97 0.7,-2.8L5.24,7.74C4.46,8.97 4,10.43 4,12c0,4.42 3.58,8 8,8v3l4,-4 -4,-4v3z",
        Kind.DEVICE,
    ),
    SPLIT_SCREEN(
        "Split\nscreen",
        "M4,3h16v8H4zM4,13h16v8H4z",
        Kind.DEVICE,
    ),
    WIFI(
        "Wi-Fi",
        "M1,9l2,2c4.97,-4.97 13.03,-4.97 18,0l2,-2C16.93,2.93 7.08,2.93 1,9zM9,17l3,3 3,-3c-1.65,-1.66 -4.34,-1.66 -6,0zM5,13l2,2c2.76,-2.76 7.24,-2.76 10,0l2,-2C15.14,9.14 8.87,9.14 5,13z",
        Kind.DEVICE,
    ),
    BLUETOOTH(
        "Bluetooth",
        "M17.71,7.71L12,2h-1v7.59L6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 11,14.41V22h1l5.71,-5.71 -4.3,-4.29 4.3,-4.29zM13,5.83l1.88,1.88L13,9.59V5.83zM14.88,16.29L13,18.17v-3.76l1.88,1.88z",
        Kind.DEVICE,
    ),
    MOBILE_DATA(
        "Mobile\ndata",
        "M17,4h3v16h-3zM5,14h3v6H5zM11,9h3v11h-3z",
        Kind.DEVICE,
    ),
    LOCATION(
        "Location",
        "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7zM12,11.5c-1.38,0 -2.5,-1.12 -2.5,-2.5s1.12,-2.5 2.5,-2.5 2.5,1.12 2.5,2.5 -1.12,2.5 -2.5,2.5z",
        Kind.DEVICE,
    ),

    EYE_COMFORT(
        "Eye\ncomfort",
        "M12,4.5C7,4.5 2.73,7.61 1,12c1.73,4.39 6,7.5 11,7.5s9.27,-3.11 11,-7.5c-1.73,-4.39 -6,-7.5 -11,-7.5zM12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 5,2.24 5,5 -2.24,5 -5,5zM12,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3 3,-1.34 3,-3 -1.34,-3 -3,-3z",
        Kind.DEVICE,
    ),

    // ---- Menu navigation ----
    DEVICE_MENU(
        "Device",
        "M7,1h10c1.1,0 2,0.9 2,2v18c0,1.1 -0.9,2 -2,2H7c-1.1,0 -2,-0.9 -2,-2V3c0,-1.1 0.9,-2 2,-2zM7,5v14h10V5z",
        Kind.NAVIGATION,
    ),

    // ---- Only for the orb's tap / double tap / long press ----
    OPEN_MENU(
        "Open menu",
        "M12,2a10,10 0 1,1 0,20a10,10 0 1,1 0,-20zM12,5a7,7 0 1,0 0,14a7,7 0 1,0 0,-14zM12,8.5a3.5,3.5 0 1,1 0,7a3.5,3.5 0 1,1 0,-7z",
        Kind.ORB_ONLY,
    ),
    NONE(
        "Nothing",
        "M4.27,3L3,4.27 19.73,21 21,19.73z",
        Kind.ORB_ONLY,
    );

    enum class Kind { SYSTEM, DEVICE, NAVIGATION, ORB_ONLY }

    /** Volume steps keep the menu open so you can tap them several times. */
    val keepsMenuOpen: Boolean get() = this == VOLUME_UP || this == VOLUME_DOWN

    /** Can be placed in the main menu grid. */
    val allowedInMenu: Boolean get() = kind != Kind.ORB_ONLY

    companion object {
        /** Default 3x3 grid, read left-to-right, top-to-bottom. Home sits in the centre. */
        val MENU_LAYOUT = listOf(
            NOTIFICATIONS, QUICK_SETTINGS, SCREENSHOT,
            BACK, HOME, RECENTS,
            LOCK_SCREEN, VOLUME, POWER_MENU,
        )

        /** The Device submenu. */
        val DEVICE_LAYOUT = listOf(
            VOLUME_UP, VOLUME_DOWN, MUTE,
            FLASHLIGHT, ROTATION_LOCK, SPLIT_SCREEN,
            WIFI, BLUETOOTH, MOBILE_DATA, LOCATION, EYE_COMFORT,
        )
    }
}
