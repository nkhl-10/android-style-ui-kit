package com.styleuikit.sample

import android.animation.ValueAnimator
import android.view.Gravity
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import com.styleuikit.liquidglass.GlassCard
import com.styleuikit.liquidglass.kit.GlassBottomSheet
import com.styleuikit.liquidglass.kit.GlassButton
import com.styleuikit.liquidglass.kit.GlassDialog
import com.styleuikit.liquidglass.kit.GlassListItem
import com.styleuikit.liquidglass.kit.GlassLoadingDialog
import com.styleuikit.liquidglass.kit.GlassSnackbar
import com.styleuikit.liquidglass.kit.GlassTextView
import com.styleuikit.sample.databinding.SectionFeedbackBinding
import com.styleuikit.sample.databinding.SectionLayoutBinding
import com.styleuikit.liquidglass.R as LgR

/** 03 Layout views: toolbar actions, the card's follow button, the stack and the grid. */
internal class LayoutSection(private val host: ShowcaseActivity, private val b: SectionLayoutBinding) {

    private var following = false

    fun bind() {
        val bar = b.toolbar
        bar.setNavigationIcon(LgR.drawable.lg_ic_arrow_left, host.getString(R.string.cd_back))
        bar.setNavigationOnClickListener { tapped(host.getString(R.string.cd_back)) }
        bar.addAction(LgR.drawable.lg_ic_search, host.getString(R.string.cd_search)) {
            tapped(host.getString(R.string.cd_search))
        }
        bar.addAction(LgR.drawable.lg_ic_more, host.getString(R.string.cd_more)) {
            tapped(host.getString(R.string.cd_more))
        }

        b.cardAvatar.setImageBitmap(host.sceneBitmap(night = false, widthDp = 112, heightDp = 112))
        b.cardFollow.setOnClickListener {
            following = !following
            b.cardFollow.text = host.getString(if (following) R.string.card_following else R.string.card_follow)
            b.cardFollow.variant = if (following) GlassButton.Variant.GLASS else GlassButton.Variant.PRIMARY
        }

        for (i in 0 until b.root.childCount) {
            val row = b.root.getChildAt(i)
            if (row is LinearLayout) {
                for (j in 0 until row.childCount) {
                    (row.getChildAt(j) as? GlassListItem)?.let { item ->
                        item.isClickable = true
                        item.setOnClickListener { tapped(item.title) }
                    }
                }
            }
        }

        // Six cells; the fifth is taller, so its whole row grows to match.
        for (n in 1..6) {
            val cell = GlassCard(host).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = host.dp(72)
                val pad = host.dp(12)
                setPadding(pad, pad, pad, pad)
                addView(GlassTextView(host).apply {
                    role = GlassTextView.Role.HEADLINE
                    text = host.getString(R.string.grid_cell, n)
                })
                if (n == 5) {
                    addView(GlassTextView(host).apply {
                        role = GlassTextView.Role.CAPTION
                        gravity = Gravity.CENTER
                        text = host.getString(R.string.grid_taller)
                    })
                }
            }
            b.layoutGrid.addView(cell)
        }
    }

    private fun tapped(what: CharSequence?) = host.toast(host.getString(R.string.tapped, what))
}

/** 04 Dialogs and feedback: every button opens the component it names. */
internal class FeedbackSection(private val host: ShowcaseActivity, private val b: SectionFeedbackBinding) {

    private var upload: ValueAnimator? = null

    fun bind() {
        b.btnAlert.setOnClickListener {
            GlassDialog.Builder(host)
                .setIcon(LgR.drawable.lg_ic_cloud)
                .setTitle(host.getString(R.string.dialog_info_title))
                .setMessage(host.getString(R.string.dialog_info_message))
                .setNegativeButton(host.getString(R.string.dialog_not_now))
                .setPositiveButton(host.getString(R.string.dialog_turn_on)) {
                    host.toast(host.getString(R.string.backup_on), LgR.drawable.lg_ic_check)
                }
                .show()
        }
        b.btnAlertDelete.setOnClickListener {
            GlassDialog.Builder(host)
                .setIcon(LgR.drawable.lg_ic_trash)
                .setTitle(host.getString(R.string.dialog_delete_title))
                .setMessage(host.getString(R.string.dialog_delete_message))
                .setDestructive(true)
                .setNegativeButton(host.getString(R.string.dialog_cancel))
                .setPositiveButton(host.getString(R.string.btn_delete)) {
                    host.toast(host.getString(R.string.deleted), LgR.drawable.lg_ic_trash)
                }
                .show()
        }
        b.btnSheet.setOnClickListener { openSheet() }
        b.btnToast.setOnClickListener {
            host.toast(host.getString(R.string.toast_text), LgR.drawable.lg_ic_check)
        }
        b.btnSnackbar.setOnClickListener {
            GlassSnackbar.make(host.snackbarHost, host.getString(R.string.archived), anchor = host.bottomBar)
                .setAction(R.string.undo) { host.toast(host.getString(R.string.restored)) }
                .show()
        }

        b.progressLabel.text = host.getString(R.string.progress_idle)
        b.btnProgress.setOnClickListener { runUpload() }

        b.btnLoading.setOnClickListener {
            val dialog = GlassLoadingDialog.show(host, host.getString(R.string.loading_text))
            b.btnLoading.postDelayed({
                if (!host.isFinishing && !host.isDestroyed) {
                    dialog.dismiss()
                    host.toast(host.getString(R.string.synced), LgR.drawable.lg_ic_check)
                }
            }, LOADING_MS)
        }
    }

    fun release() {
        upload?.cancel()
    }

    private fun runUpload() {
        upload?.cancel()
        upload = ValueAnimator.ofInt(0, 100).apply {
            duration = UPLOAD_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val v = it.animatedValue as Int
                b.progressUpload.progress = v
                b.progressRing.progress = v
                b.progressLabel.text = if (v < 100) {
                    host.getString(R.string.progress_running, v)
                } else {
                    host.getString(R.string.progress_done)
                }
            }
            start()
        }
    }

    private fun openSheet() {
        val sheet = GlassBottomSheet(host)
        val content = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, host.dp(8))
        }
        content.addView(GlassTextView(host).apply {
            role = GlassTextView.Role.TITLE
            text = host.getString(R.string.sheet_title)
            setPadding(host.dp(20), host.dp(8), host.dp(20), host.dp(8))
        })
        listOf(
            Triple(LgR.drawable.lg_ic_share, R.string.sheet_copy, R.string.sheet_copy_sub),
            Triple(LgR.drawable.lg_ic_mail, R.string.sheet_email, R.string.sheet_email_sub),
            Triple(LgR.drawable.lg_ic_download, R.string.sheet_files, R.string.sheet_files_sub),
        ).forEach { (icon, title, sub) ->
            content.addView(GlassListItem(host).apply {
                setIcon(icon)
                this.title = host.getString(title)
                subtitle = host.getString(sub)
                isClickable = true
                setOnClickListener {
                    sheet.dismiss()
                    host.toast(host.getString(R.string.tapped, host.getString(title)))
                }
            })
        }
        sheet.setContentView(content)
        sheet.show()
    }

    private companion object {
        const val LOADING_MS = 1_800L
        const val UPLOAD_MS = 2_400L
    }
}
