package com.styleuikit.liquidglass.kit

import androidx.annotation.DrawableRes
import com.styleuikit.liquidglass.R

/**
 * The kit's icon set: 24dp, 2dp round strokes, drawn white so a tint decides the colour.
 * Use them through [GlassIcon], an ImageView `app:tint`, or any drawable slot.
 */
object GlassIcons {

    class Icon(val name: String, @DrawableRes val res: Int)

    /** Every icon in the set, alphabetical, for pickers and catalogues. */
    @JvmStatic
    val all: List<Icon> = listOf(
        Icon("alert", R.drawable.lg_ic_alert),
        Icon("arrow_left", R.drawable.lg_ic_arrow_left),
        Icon("bell", R.drawable.lg_ic_bell),
        Icon("calendar", R.drawable.lg_ic_calendar),
        Icon("camera", R.drawable.lg_ic_camera),
        Icon("check", R.drawable.lg_ic_check),
        Icon("chevron_down", R.drawable.lg_ic_chevron_down),
        Icon("chevron_right", R.drawable.lg_ic_chevron_right),
        Icon("clock", R.drawable.lg_ic_clock),
        Icon("close", R.drawable.lg_ic_close),
        Icon("cloud", R.drawable.lg_ic_cloud),
        Icon("download", R.drawable.lg_ic_download),
        Icon("droplet", R.drawable.lg_ic_droplet),
        Icon("edit", R.drawable.lg_ic_edit),
        Icon("file", R.drawable.lg_ic_file),
        Icon("folder", R.drawable.lg_ic_folder),
        Icon("grid", R.drawable.lg_ic_grid),
        Icon("heart", R.drawable.lg_ic_heart),
        Icon("home", R.drawable.lg_ic_home),
        Icon("image", R.drawable.lg_ic_image),
        Icon("inbox", R.drawable.lg_ic_inbox),
        Icon("info", R.drawable.lg_ic_info),
        Icon("layers", R.drawable.lg_ic_layers),
        Icon("lock", R.drawable.lg_ic_lock),
        Icon("mail", R.drawable.lg_ic_mail),
        Icon("moon", R.drawable.lg_ic_moon),
        Icon("more", R.drawable.lg_ic_more),
        Icon("navigation", R.drawable.lg_ic_navigation),
        Icon("palette", R.drawable.lg_ic_palette),
        Icon("pause", R.drawable.lg_ic_pause),
        Icon("play", R.drawable.lg_ic_play),
        Icon("plus", R.drawable.lg_ic_plus),
        Icon("record", R.drawable.lg_ic_record),
        Icon("refresh", R.drawable.lg_ic_refresh),
        Icon("search", R.drawable.lg_ic_search),
        Icon("share", R.drawable.lg_ic_share),
        Icon("skip_back", R.drawable.lg_ic_skip_back),
        Icon("skip_forward", R.drawable.lg_ic_skip_forward),
        Icon("sliders", R.drawable.lg_ic_sliders),
        Icon("star", R.drawable.lg_ic_star),
        Icon("stop", R.drawable.lg_ic_stop),
        Icon("sun", R.drawable.lg_ic_sun),
        Icon("trash", R.drawable.lg_ic_trash),
        Icon("user", R.drawable.lg_ic_user),
        Icon("zap", R.drawable.lg_ic_zap),
    )
}
